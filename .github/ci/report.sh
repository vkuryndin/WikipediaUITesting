#!/usr/bin/env bash
set -eo pipefail

case "${1:-}" in
  history)
    mkdir -p ci-history
    prior=$(gh api --paginate --slurp "repos/$GITHUB_REPOSITORY/actions/artifacts?name=allure-history&per_page=100" \
      | jq -r --arg branch "$GITHUB_REF_NAME" --arg run "$GITHUB_RUN_ID" \
        '[.[].artifacts[] | select(.expired == false and .workflow_run != null and .workflow_run.head_branch == $branch and (.workflow_run.id|tostring) != $run)] | sort_by(.created_at) | last | .workflow_run.id // empty')
    if [[ -n "$prior" ]]; then
      gh run download "$prior" --name allure-history --dir ci-history
      test -s ci-history/history.jsonl
    else
      echo 'First run or no unexpired history artifact.'
    fi
    ;;
  generate)
    npm install --global allure@3.34.1
    allure generate --config .github/allure/allurerc.mjs ci-results/*
    test -s ci-history/history.jsonl
    if [[ -f allure-report/index.html ]]; then
      echo 'path=allure-report' >> "$GITHUB_OUTPUT"
    elif [[ -f allure-report/awesome/index.html ]]; then
      echo 'path=allure-report/awesome' >> "$GITHUB_OUTPUT"
    else
      echo 'Allure did not produce an index.html' >&2
      exit 1
    fi
    ;;
  verify)
    echo 'One or more matrix jobs failed or did not produce the expected results.' >&2
    exit 1
    ;;
  status)
    mkdir -p build/ci-diagnostics && printf '%s\n' "$STATUS" > build/ci-diagnostics/status.txt
    ;;
  ready)
    echo 'ready=true' >> "$GITHUB_OUTPUT"
    ;;
  *) echo "Unknown command: ${1:-}" >&2; exit 2 ;;
esac
