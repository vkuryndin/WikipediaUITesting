import json
import os
import shutil
from pathlib import Path

expected = {'chrome': 17, 'firefox': 17, 'edge': 17, 'chrome-mobile': 17,
            'android-36': 11, 'android-37': 11, 'api': 5}
counts = {}
passed_counts = {}
complete = True
rows = ['## Regression results', '', '| Environment | Actual / expected | Passed | Job status |',
        '|---|---:|---:|---|']
for environment, count in expected.items():
    artifact = Path('ci-artifacts') / ('results-' + environment)
    source = artifact / 'allure-results'
    status_file = artifact / 'ci-diagnostics/status.txt'
    status = status_file.read_text().strip() if status_file.exists() else 'missing'
    target = Path('ci-results') / environment
    target.mkdir(parents=True, exist_ok=True)
    actual = 0
    passed = 0
    if source.is_dir():
        shutil.copytree(source, target, dirs_exist_ok=True)
        for path in target.glob('*-result.json'):
            result = json.loads(path.read_text(encoding='utf-8'))
            labels = result.setdefault('labels', [])
            labels[:] = [label for label in labels if label.get('name') != 'ciEnvironment']
            labels.append({'name': 'ciEnvironment', 'value': environment})
            path.write_text(json.dumps(result, ensure_ascii=False), encoding='utf-8')
            actual += 1
            if result.get('status') == 'passed':
                passed += 1
    counts[environment] = actual
    passed_counts[environment] = passed
    rows.append(f'| {environment} | {actual} / {count} | {passed} | {status} |')
    if actual != count or passed != count or status != 'success':
        complete = False
rows.append(f'| **Total** | **{sum(counts.values())} / {sum(expected.values())}** | **{sum(passed_counts.values())}** | |')
if not complete:
    rows.append('\nSome jobs failed, returned incomplete results, or did not pass all expected tests. See the original job logs and artifacts.')
with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as summary:
    summary.write('\n'.join(rows) + '\n')
with open(os.environ['GITHUB_OUTPUT'], 'a') as output:
    output.write(f'complete={str(complete).lower()}\n')
if not sum(counts.values()):
    raise SystemExit('No test results were produced; keeping the previous published Allure report.')
