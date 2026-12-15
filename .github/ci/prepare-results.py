import json
import os
import shutil
from collections import Counter
from pathlib import Path

MANIFEST = Path(__file__).with_name('expected-results.json')
ENVIRONMENTS = {'chrome': 'web', 'firefox': 'web', 'edge': 'web', 'chrome-mobile': 'web',
                'android-36': 'mobile', 'android-37': 'mobile', 'api': 'api'}
CATEGORY_TEST = 'org.wikipedia.testing.tests.web.ArticleNavigationTest.shouldNavigateToArticleCategory'
CATEGORY_SKIP_REASON = 'Category navigation is unavailable in standard mobile view'


def identity(full_name, parameters):
    return full_name, tuple(sorted(parameters.items()))


def result_identity(result):
    parameters = result.get('parameters', [])
    values = {parameter['name']: parameter['value'] for parameter in parameters}
    if len(values) != len(parameters):
        raise ValueError('Duplicate parameter names in Allure result')
    return identity(result['fullName'], values)


def expected_identities():
    manifest = json.loads(MANIFEST.read_text(encoding='utf-8'))
    suites = {suite: Counter(identity(item['fullName'], item['parameters']) for item in items)
              for suite, items in manifest.items()}
    for suite, cases in suites.items():
        if not cases or any(count != 1 for count in cases.values()):
            raise ValueError(f'Empty or duplicate expected cases in {suite}')
    return {environment: suites[suite] for environment, suite in ENVIRONMENTS.items()}


def prepare(artifact_root, result_root):
    expected = expected_identities()
    complete = True
    total = passed_total = skipped_total = allowed_total = 0
    expected_total = sum(cases.total() for cases in expected.values())
    rows = ['## Regression results', '',
            '| Environment | Actual / expected | Passed | Expected skips | Job status | Composition |',
            '|---|---:|---:|---:|---|---|']
    issues = []
    for environment, cases in expected.items():
        artifact = artifact_root / ('results-' + environment)
        source = artifact / 'allure-results'
        status_file = artifact / 'ci-diagnostics/status.txt'
        status = status_file.read_text(encoding='utf-8').strip() if status_file.exists() else 'missing'
        target = result_root / environment
        if target.exists():
            shutil.rmtree(target)
        target.mkdir(parents=True, exist_ok=True)
        actual = passed = skipped = allowed_skips = 0
        observed = Counter()
        if source.is_dir():
            shutil.copytree(source, target, dirs_exist_ok=True)
            for path in sorted(target.glob('*-result.json')):
                result = json.loads(path.read_text(encoding='utf-8'))
                labels = result.setdefault('labels', [])
                labels[:] = [label for label in labels if label.get('name') != 'ciEnvironment']
                labels.append({'name': 'ciEnvironment', 'value': environment})
                path.write_text(json.dumps(result, ensure_ascii=False), encoding='utf-8')
                actual += 1
                try:
                    observed[result_identity(result)] += 1
                except (KeyError, TypeError, ValueError) as error:
                    issues.append(f'{environment}: invalid test identity in {path.name}: {error}')
                if result.get('status') == 'passed':
                    passed += 1
                elif result.get('status') == 'skipped':
                    skipped += 1
                    if (environment == 'chrome-mobile'
                            and result.get('fullName') == CATEGORY_TEST
                            and (result.get('statusDetails') or {}).get('message') == CATEGORY_SKIP_REASON):
                        allowed_skips += 1
        matches = observed == cases
        count = cases.total()
        if not matches:
            for case, amount in (cases - observed).items():
                issues.append(f'{environment}: missing {case!r} (x{amount})')
            for case, amount in (observed - cases).items():
                issues.append(f'{environment}: unexpected or duplicate {case!r} (x{amount})')
        if (not matches or actual != count or passed + allowed_skips != count
                or allowed_skips > 1 or status != 'success'):
            complete = False
        total += actual
        passed_total += passed
        skipped_total += skipped
        allowed_total += allowed_skips
        rows.append(f'| {environment} | {actual} / {count} | {passed} | {allowed_skips} | {status} | '
                    f'{"OK" if matches else "Mismatch"} |')
    rows.append(f'| **Total** | **{total} / {expected_total}** | **{passed_total}** | **{allowed_total}** | | |')
    if not complete:
        rows.append('\nSome jobs failed or did not return all expected results with acceptable statuses. '
                    'See the original job logs and artifacts.')
    if issues:
        rows.extend(['\n### Test composition differences', '', '```text', *issues, '```'])
    outputs = {'complete': str(complete).lower(), 'passed': passed_total,
               'expected': expected_total, 'skipped': skipped_total}
    return outputs, rows, total


def main():
    outputs, rows, total = prepare(Path('ci-artifacts'), Path('ci-results'))
    with open(os.environ['GITHUB_STEP_SUMMARY'], 'a', encoding='utf-8') as summary:
        summary.write('\n'.join(rows) + '\n')
    with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as output:
        for key, value in outputs.items():
            output.write(f'{key}={value}\n')
    if not total:
        raise SystemExit('No test results were produced; keeping the previous published Allure report.')


if __name__ == '__main__':
    main()
