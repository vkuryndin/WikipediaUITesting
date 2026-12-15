"""Publish a CI badge to the badges branch, using only the job's GitHub token."""
import base64
import html
import json
import os
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET


def badge(kind):
    if kind == 'vulnerabilities':
        label = 'Vulnerabilities'
        findings = os.environ.get('FINDINGS', '')
        if findings.isdecimal():
            return label, findings, '#4c1' if int(findings) == 0 else '#e05d44'
        return label, 'unavailable', '#9f9f9f'
    label = 'Tests'
    values = [os.environ.get(key, '') for key in ('PASSED', 'EXPECTED', 'SKIPPED')]
    if not all(value.isdecimal() for value in values) or int(values[1]) == 0:
        return label, 'unavailable', '#9f9f9f'
    passed, expected, skipped = map(int, values)
    message = f'{passed}/{expected} passed'
    if skipped:
        message += f', {skipped} skipped'
    complete = os.environ.get('COMPLETE') == 'true'
    if not complete:
        message += ' (incomplete)'
    return label, message, '#4c1' if complete else '#e05d44'


def render(label, value, color, order):
    left = 14 + 7 * len(label)
    right = 14 + 7 * len(value)
    width = left + right
    label, value = html.escape(label), html.escape(value)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="20" '
            f'role="img" aria-label="{label}: {value}" data-run="{order[0]}" data-attempt="{order[1]}">'
            f'<title>{label}: {value}</title><clipPath id="r"><rect width="{width}" height="20" rx="3"/></clipPath>'
            f'<g clip-path="url(#r)"><rect width="{left}" height="20" fill="#555"/>'
            f'<rect x="{left}" width="{right}" height="20" fill="{color}"/></g>'
            f'<g fill="#fff" font-family="Verdana,Arial,sans-serif" font-size="11" text-anchor="middle">'
            f'<text x="{left / 2}" y="14">{label}</text>'
            f'<text x="{left + right / 2}" y="14">{value}</text></g></svg>\n').encode()


def api(path, method='GET', payload=None):
    request = urllib.request.Request(
        f"{os.environ['GITHUB_API_URL']}/repos/{os.environ['GITHUB_REPOSITORY']}/{path}",
        data=json.dumps(payload).encode() if payload is not None else None,
        headers={'Authorization': 'Bearer ' + os.environ['GH_TOKEN'],
                 'Accept': 'application/vnd.github+json',
                 'Content-Type': 'application/json', 'X-GitHub-Api-Version': '2022-11-28'},
        method=method,
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def publish(kind):
    order = (int(os.environ['GITHUB_RUN_NUMBER']), int(os.environ['GITHUB_RUN_ATTEMPT']))
    branch = 'badges'
    ref_path = 'git/ref/heads/' + branch
    try:
        api(ref_path)
    except urllib.error.HTTPError as error:
        if error.code != 404:
            raise
        try:
            api('git/refs', 'POST', {'ref': 'refs/heads/' + branch, 'sha': os.environ['GITHUB_SHA']})
        except urllib.error.HTTPError as create_error:
            if create_error.code not in (409, 422):
                raise
            api(ref_path)  # Another publisher may have created the branch.
    path = 'contents/ci-badges/' + kind + '.svg'
    content = base64.b64encode(render(*badge(kind), order)).decode()
    for attempt in range(5):
        payload = {'message': f'Update {kind} badge (run {order[0]}.{order[1]})',
                   'branch': branch, 'content': content}
        try:
            previous = api(path + '?ref=' + branch)
        except urllib.error.HTTPError as error:
            if error.code != 404:
                raise
        else:
            root = ET.fromstring(base64.b64decode(previous['content']))
            previous_order = (int(root.get('data-run', '0')), int(root.get('data-attempt', '0')))
            if previous_order >= order:
                print(f'{kind}: current badge is already as recent as this run.')
                return
            payload['sha'] = previous['sha']
        try:
            api(path, 'PUT', payload)
            print(f'{kind}: badge published on {branch}.')
            return
        except urllib.error.HTTPError as error:
            if error.code not in (409, 422) or attempt == 4:
                raise
            time.sleep(1 + attempt)


if __name__ == '__main__':
    if len(sys.argv) != 2 or sys.argv[1] not in ('tests', 'vulnerabilities'):
        raise SystemExit('Usage: publish-badge.py tests|vulnerabilities')
    publish(sys.argv[1])
