import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location('prepare_results', Path(__file__).with_name('prepare-results.py'))
validator = importlib.util.module_from_spec(spec)
spec.loader.exec_module(validator)


class RegressionValidationTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.artifacts = self.root / 'ci-artifacts'
        self.results = self.root / 'ci-results'
        self.expected = validator.expected_identities()
        for environment, cases in self.expected.items():
            artifact = self.artifacts / ('results-' + environment)
            source = artifact / 'allure-results'
            source.mkdir(parents=True)
            status = artifact / 'ci-diagnostics/status.txt'
            status.parent.mkdir()
            status.write_text('success', encoding='utf-8')
            for index, (full_name, parameters) in enumerate(cases):
                result = {'fullName': full_name, 'status': 'passed',
                          'parameters': [{'name': name, 'value': value} for name, value in parameters]}
                (source / f'{index}-result.json').write_text(json.dumps(result), encoding='utf-8')

    def files(self, environment):
        return sorted((self.artifacts / ('results-' + environment) / 'allure-results').glob('*-result.json'))

    def update(self, path, **fields):
        result = json.loads(path.read_text(encoding='utf-8'))
        result.update(fields)
        path.write_text(json.dumps(result), encoding='utf-8')

    def category(self, environment):
        return next(path for path in self.files(environment)
                    if json.loads(path.read_text(encoding='utf-8'))['fullName'] == validator.CATEGORY_TEST)

    def evaluate(self):
        return validator.prepare(self.artifacts, self.results)[0]

    def test_all_pass_and_labels(self):
        result = self.evaluate()
        self.assertEqual(result, {'complete': 'true', 'passed': result['expected'],
                                  'expected': sum(map(len, self.expected.values())), 'skipped': 0})
        for path in (self.results / 'chrome').glob('*-result.json'):
            self.assertIn({'name': 'ciEnvironment', 'value': 'chrome'}, json.loads(path.read_text())['labels'])

    def test_duplicate_replaces_missing_test(self):
        first, second, *_ = self.files('chrome')
        second.write_bytes(first.read_bytes())
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_wrong_parameter(self):
        path = next(path for path in self.files('chrome') if json.loads(path.read_text())['parameters'])
        params = json.loads(path.read_text())['parameters']
        params[0]['value'] = 'unexpected'
        self.update(path, parameters=params)
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_parameter_order_independent(self):
        path = next(path for path in self.files('chrome') if json.loads(path.read_text())['parameters'])
        params = json.loads(path.read_text())['parameters']
        self.update(path, parameters=list(reversed(params)))
        self.assertEqual(self.evaluate()['complete'], 'true')

    def test_duplicate_parameter_name(self):
        path = next(path for path in self.files('chrome') if json.loads(path.read_text())['parameters'])
        params = json.loads(path.read_text())['parameters']
        self.update(path, parameters=params + [params[0]])
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_missing_full_name(self):
        path = self.files('api')[0]
        result = json.loads(path.read_text())
        del result['fullName']
        path.write_text(json.dumps(result), encoding='utf-8')
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_missing_result(self):
        self.files('android-36')[0].unlink()
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_failed_job(self):
        (self.artifacts / 'results-api/ci-diagnostics/status.txt').write_text('failure')
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_failed_test(self):
        self.update(self.files('api')[0], status='failed')
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_expected_mobile_category_skip(self):
        self.update(self.category('chrome-mobile'), status='skipped',
                    statusDetails={'message': validator.CATEGORY_SKIP_REASON})
        result = self.evaluate()
        self.assertEqual(result['complete'], 'true')
        self.assertEqual(result['skipped'], 1)
        self.assertEqual(result['passed'], result['expected'] - 1)

    def test_wrong_category_skip_reason(self):
        self.update(self.category('chrome-mobile'), status='skipped', statusDetails={'message': '429'})
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_category_skip_on_desktop_rejected(self):
        self.update(self.category('chrome'), status='skipped', statusDetails={'message': validator.CATEGORY_SKIP_REASON})
        self.assertEqual(self.evaluate()['complete'], 'false')

    def test_empty_results(self):
        for environment in self.expected:
            for path in self.files(environment):
                path.unlink()
        result, _, total = validator.prepare(self.artifacts, self.results)
        self.assertEqual(total, 0)
        self.assertEqual(result['complete'], 'false')

    def test_stale_result_is_not_counted(self):
        self.evaluate()
        self.files('api')[0].unlink()
        self.assertEqual(self.evaluate()['complete'], 'false')


if __name__ == '__main__':
    unittest.main()
