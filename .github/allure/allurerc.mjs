import { resolve } from 'node:path';

const names = {
  chrome: 'Chrome',
  firefox: 'Firefox',
  edge: 'Edge',
  'chrome-mobile': 'Chrome Mobile Emulation',
  'android-36': 'Android 16 (API 36)',
  'android-37': 'Android 17 (API 37)',
  api: 'REST Assured API',
};

export default {
  name: 'Wikipedia UI Testing',
  output: resolve('allure-report'),
  historyPath: resolve('ci-history/history.jsonl'),
  appendHistory: true,
  environments: Object.fromEntries(Object.entries(names).map(([id, name]) => [id, {
    name,
    matcher: ({ labels }) => labels.some(label => label.name === 'ciEnvironment' && label.value === id),
  }])),
  variables: {
    'Git branch': process.env.GITHUB_REF_NAME ?? 'local',
    'Commit': process.env.GITHUB_SHA ?? 'local',
    'Workflow run': process.env.GITHUB_RUN_NUMBER ?? 'local',
  },
};
