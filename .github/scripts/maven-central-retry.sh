#!/usr/bin/env bash

set -uo pipefail

max_attempts=3
maven_wrapper="${MVNW_BIN:-./mvnw}"
log_file="$(mktemp)"
trap 'rm -f "$log_file"' EXIT

for ((attempt = 1; attempt <= max_attempts; attempt++)); do
  printf 'Maven attempt %s/%s\n' "$attempt" "$max_attempts"
  "$maven_wrapper" "$@" 2>&1 | tee "$log_file"
  status=${PIPESTATUS[0]}

  if ((status == 0)); then
    exit 0
  fi

  if ! grep -Eqi 'status code: 429|too many requests' "$log_file"; then
    exit "$status"
  fi

  if ((attempt == max_attempts)); then
    printf 'Maven Central continued returning HTTP 429 after %s attempts.\n' "$max_attempts" >&2
    exit "$status"
  fi

  delay=$((5 * (1 << (attempt - 1))))
  printf 'Maven Central rate limited dependency resolution; retrying in %s seconds.\n' "$delay" >&2
  sleep "$delay"
done
