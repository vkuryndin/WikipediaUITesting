#!/usr/bin/env bash
set -eo pipefail

case "${1:-}" in
  compile)
    mkdir -p build/ci-quality
    bash gradlew --no-daemon --init-script .github/ci/dependencies.init.gradle compileTestJava ciResolvedDependencies
    ;;
  install-pmd)
    curl --fail --silent --show-error --location --retry 3 \
      "https://github.com/pmd/pmd/releases/download/pmd_releases%2F${PMD_VERSION}/pmd-dist-${PMD_VERSION}-bin.zip" \
      -o "$RUNNER_TEMP/pmd.zip"
    unzip -q "$RUNNER_TEMP/pmd.zip" -d "$RUNNER_TEMP"
    echo "$RUNNER_TEMP/pmd-bin-${PMD_VERSION}/bin" >> "$GITHUB_PATH"
    ;;
  pmd)
    pmd check --dir src --rulesets rulesets/java/quickstart.xml \
      --aux-classpath "$(cat build/ci-quality/classpath.txt)" --format text \
      | tee build/ci-quality/pmd.txt
    ;;
  cpd)
    pmd cpd --dir src --language java --minimum-tokens 100 --format text \
      | tee build/ci-quality/cpd.txt
    ;;
  *) echo "Unknown command: ${1:-}" >&2; exit 2 ;;
esac
