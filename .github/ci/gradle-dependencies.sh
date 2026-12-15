#!/usr/bin/env bash
set -euo pipefail

# Resolve artifacts separately from live tests. Retry only transient download failures.
case "${1:-test}" in
  test)
    log_dir=build/ci-diagnostics
    tasks=(ciResolveTestClasspath)
    ;;
  build)
    log_dir=build/ci-quality
    tasks=(ciResolveTestClasspath compileTestJava ciResolvedDependencies)
    ;;
  *) echo "Unknown dependency preparation mode: $1" >&2; exit 2 ;;
esac
mkdir -p "$log_dir"
args=(--no-daemon --console=plain --no-configuration-cache --max-workers=2
      --init-script .github/ci/dependencies.init.gradle "${tasks[@]}")

for attempt in 1 2 3; do
  log="$log_dir/gradle-dependencies-$attempt.log"
  echo "Gradle dependency preparation: attempt $attempt/3"
  if bash gradlew "${args[@]}" 2>&1 | tee "$log"; then
    exit 0
  else
    # Preserve the actual Gradle or tee failure from the pipeline.
    rc=$?
  fi
  if (( attempt == 3 )) || ! grep -Eiq 'Received status code (429|500|502|503|504)|HTTP(/[0-9.]+)?[[:space:]]+(429|500|502|503|504)|Too Many Requests|Read timed out|Connect timed out|Connection reset|Temporary failure in name resolution|Remote host terminated the handshake' "$log"; then
    exit "$rc"
  fi
  delay=$((attempt * 30))
  echo "Transient dependency download failure; waiting ${delay}s before retry."
  sleep "$delay"
done
