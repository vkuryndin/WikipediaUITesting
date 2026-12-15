"""Low-volume, identified Wikimedia access diagnostics; no retries on limits."""
import json
import os
from pathlib import Path
import re
import shutil
import socket
import subprocess
import time
import traceback
from urllib.parse import urlsplit

URL = 'https://en.wikipedia.org/wiki/Selenium_(software)'
IDENTITY = 'WikipediaUITestingBot/1.0 (educational testing; https://github.com/vkuryndin/WikipediaUITesting)'
OUT = Path('build/wikipedia-diagnostics')
LIMITS = {429, 503}


def save_json(name, value):
    (OUT / name).write_text(json.dumps(value, indent=2, ensure_ascii=False), encoding='utf-8')


def version(command):
    path = shutil.which(command)
    if not path:
        return 'not found on PATH'
    result = subprocess.run([path, '--version'], capture_output=True, text=True, timeout=15)
    return (result.stdout + result.stderr).strip()


def curl_probe():
    result = subprocess.run([
        'curl', '--silent', '--show-error', '--max-time', '30',
        '--user-agent', IDENTITY, '--dump-header', str(OUT / 'curl-headers.txt'),
        '--output', str(OUT / 'curl.html'), '--write-out', '%{http_code}', URL
    ], capture_output=True, text=True, timeout=40)
    (OUT / 'curl-stderr.txt').write_text(result.stderr, encoding='utf-8')
    status = int(result.stdout) if result.stdout.isdigit() and result.stdout != '000' else None
    headers = (OUT / 'curl-headers.txt').read_text(errors='replace') if (OUT / 'curl-headers.txt').exists() else ''
    return {'probe': 'curl', 'status': status, 'returncode': result.returncode,
            'retry_after': re.findall(r'^Retry-After:\s*([^\r\n]+)', headers, re.I | re.M),
            'user_agent': IDENTITY, 'limited': status in LIMITS,
            'ok': result.returncode == 0 and status == 200}


def driver_for(browser, user_agent=None):
    from selenium import webdriver
    if browser == 'chrome':
        options = webdriver.ChromeOptions()
        options.add_argument('--headless=new')
        if user_agent:
            options.add_argument('--user-agent=' + user_agent)
        create = webdriver.Chrome
    else:
        options = webdriver.FirefoxOptions()
        options.add_argument('-headless')
        if user_agent:
            options.set_preference('general.useragent.override', user_agent)
        create = webdriver.Firefox
    options.set_capability('webSocketUrl', True)
    options.page_load_strategy = 'eager'
    return create(options=options)


def relevant(url):
    host = urlsplit(url).hostname or ''
    return any(host == domain or host.endswith('.' + domain)
               for domain in ('wikipedia.org', 'wikimedia.org', 'wikimediafoundation.org', 'mediawiki.org'))


def header_value(header):
    value = header.get('value', {})
    return value.get('value') if isinstance(value, dict) else value


def response_record(message):
    if message.get('method') != 'network.responseStarted':
        return None
    params = message.get('params', {})
    response = params.get('response', {})
    url = response.get('url', '')
    if not relevant(url):
        return None
    # Keep useful diagnostic headers; do not save cookies or authorization data.
    allowed = {'retry-after', 'date', 'server', 'content-type', 'x-cache', 'x-cache-status',
               'x-request-id', 'via', 'location', 'x-served-by', 'x-analytics'}
    headers = [{'name': h['name'], 'value': header_value(h)} for h in response.get('headers', [])
               if h.get('name', '').lower() in allowed]
    request_headers = params.get('request', {}).get('headers', [])
    return {'url': url, 'status': response.get('status'), 'headers': headers,
            'navigation': params.get('navigation'),
            'request_user_agent': next((header_value(h) for h in request_headers
                                        if h.get('name', '').lower() == 'user-agent'), None)}


def browser_probe(browser):
    import websocket
    from selenium.common.exceptions import WebDriverException
    driver = None
    ws = None
    events = []
    result = {'probe': browser, 'status': None, 'limited': False, 'ok': False}
    try:
        # Read the real browser's UA on a blank page, with no Wikimedia navigation.
        driver = driver_for(browser)
        native = driver.execute_script('return navigator.userAgent')
        driver.quit()
        driver = None
        user_agent = native + ' ' + IDENTITY
        result['native_user_agent'] = native
        result['configured_user_agent'] = user_agent
        driver = driver_for(browser, user_agent)
        driver.set_window_size(1920, 1080)
        driver.set_page_load_timeout(30)
        result['browser_version'] = driver.capabilities.get('browserVersion')
        result['effective_user_agent'] = driver.execute_script('return navigator.userAgent')
        if IDENTITY not in result['effective_user_agent']:
            raise RuntimeError('Browser did not apply identifying User-Agent; navigation cancelled')
        ws = websocket.create_connection(driver.capabilities['webSocketUrl'], timeout=10,
                                         suppress_origin=True)
        ws.send(json.dumps({'id': 1, 'method': 'session.subscribe',
                            'params': {'events': ['network.responseStarted']}}))
        while True:
            reply = json.loads(ws.recv())
            if reply.get('id') == 1:
                if reply.get('type') == 'error' or 'error' in reply:
                    raise RuntimeError('BiDi subscription failed: ' + str(reply))
                break
        try:
            driver.get(URL)
        except WebDriverException as error:
            result['navigation_error'] = str(error)
        # Response events were queued while WebDriver navigated. Drain briefly.
        deadline = time.monotonic() + 5
        ws.settimeout(1)
        while time.monotonic() < deadline:
            try:
                message = json.loads(ws.recv())
            except websocket.WebSocketTimeoutException:
                continue
            record = response_record(message)
            if record:
                events.append(record)
                if record['status'] in LIMITS:
                    result['limited'] = True
                    break
        main = next((r for r in reversed(events) if r['url'] == URL), None)
        if main:
            result['status'] = main['status']
        result['limited'] = result['limited'] or result['status'] in LIMITS
        # These read the current document, not a new network navigation.
        try:
            result['title'] = driver.title
            result['current_url'] = driver.current_url
            result['heading'] = driver.execute_script(
                "return document.querySelector('#firstHeading')?.textContent?.trim() || null")
            (OUT / (browser + '.html')).write_text(driver.page_source, encoding='utf-8')
            driver.save_screenshot(str(OUT / (browser + '.png')))
        except WebDriverException as error:
            result['document_error'] = str(error)
        result['ok'] = (result['status'] == 200 and bool(result.get('heading'))
                        and not result['limited'] and 'navigation_error' not in result)
    except Exception:
        result['error'] = traceback.format_exc()
    finally:
        save_json(browser + '-responses.json', events)
        if ws:
            ws.close()
        if driver:
            try:
                driver.quit()
            except Exception:
                result['quit_error'] = traceback.format_exc()
    return result


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    save_json('environment.json', {'hostname': socket.gethostname(),
              'runner_os': os.getenv('RUNNER_OS'), 'run_id': os.getenv('GITHUB_RUN_ID'),
              'url': URL, 'versions': {c: version(c) for c in
              ('curl', 'google-chrome', 'chromedriver', 'firefox', 'geckodriver')}})
    results = []
    for name, probe in [('curl', curl_probe), ('firefox', lambda: browser_probe('firefox')),
                        ('chrome', lambda: browser_probe('chrome'))]:
        if results and (results[-1].get('limited') or not results[-1].get('ok')):
            results.append({'probe': name, 'skipped': 'Previous probe failed or was limited; no further requests'})
            save_json('summary.json', results)
            continue
        if results:
            time.sleep(5)
        try:
            result = probe()
        except Exception:
            result = {'probe': name, 'ok': False, 'error': traceback.format_exc()}
        results.append(result)
        save_json('summary.json', results)
        print(json.dumps(result, ensure_ascii=False), flush=True)
    print(json.dumps(results, indent=2, ensure_ascii=False), flush=True)
    return 0 if all(r.get('ok') for r in results) else 1


if __name__ == '__main__':
    raise SystemExit(main())
