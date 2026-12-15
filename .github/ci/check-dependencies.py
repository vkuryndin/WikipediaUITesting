"""Query OSV for the actual direct and transitive Gradle module versions."""
import json
import os
import time
import urllib.error
import urllib.request
from pathlib import Path

REPORT = Path('build/ci-quality')
modules = json.loads((REPORT / 'dependencies.json').read_text())
if not modules:
    raise SystemExit('No resolved dependencies; refusing an empty vulnerability scan.')


def query_batch(queries):
    request = urllib.request.Request(
        'https://api.osv.dev/v1/querybatch',
        data=json.dumps({'queries': queries}).encode(),
        headers={'Content-Type': 'application/json'},
        method='POST',
    )
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                results = json.load(response)['results']
            if len(results) != len(queries):
                raise RuntimeError('Unexpected OSV response size')
            return results
        except (OSError, urllib.error.URLError) as error:
            if attempt == 2:
                raise
            print(f'OSV request failed, retrying: {error}', flush=True)
            time.sleep(2 ** attempt)


findings = []
for offset in range(0, len(modules), 100):
    chunk = modules[offset:offset + 100]
    pending = [(module, {'package': {'ecosystem': 'Maven', 'name': module['name']},
                         'version': module['version']}) for module in chunk]
    while pending:
        results = query_batch([query for _, query in pending])
        next_page = []
        for (module, query), result in zip(pending, results):
            for vulnerability in result.get('vulns', []):
                findings.append({**module, 'id': vulnerability['id'],
                                 'url': 'https://osv.dev/vulnerability/' + vulnerability['id']})
            if result.get('next_page_token'):
                next_page.append((module, {**query, 'page_token': result['next_page_token']}))
        pending = next_page

(REPORT / 'osv-report.json').write_text(json.dumps({
    'scannedModules': len(modules), 'findings': findings,
}, indent=2) + '\n')
lines = [f'OSV: {len(modules)} resolved Maven modules; {len(findings)} vulnerability findings.']
lines.extend(f"- {f['name']}:{f['version']} — {f['id']} ({f['url']})" for f in findings)
print('\n'.join(lines))
if os.environ.get('GITHUB_STEP_SUMMARY'):
    with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as summary:
        summary.write('\n## Dependency vulnerabilities\n\n' + '\n'.join(lines) + '\n')
if os.environ.get('GITHUB_OUTPUT'):
    with open(os.environ['GITHUB_OUTPUT'], 'a') as output:
        output.write(f'findings={len(findings)}\n')
raise SystemExit(1 if findings else 0)
