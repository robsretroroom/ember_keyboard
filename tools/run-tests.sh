#!/usr/bin/env bash
# Runs the named test classes, for GitHub's build: run-tests.sh EmberTouchTest EmberImeHeldTest
# Afterwards it says how many tests ran and repeats the first lines of each failure. It fails when a test failed or none was found.
set -u
args=(); for c in "$@"; do args+=(--tests "*.$c"); done
gradle -Pfirelight=true testDebugUnitTest "${args[@]}" --stacktrace; code=$?
shopt -s nullglob
files=(app/build/test-results/testDebugUnitTest/*.xml)
if [ ${#files[@]} -gt 0 ]; then
  grep -ho '<testsuite [^>]*' "${files[@]}" | sed -E 's/.* name="([^"]*)" tests="([0-9]+)" skipped="([0-9]+)" failures="([0-9]+)" errors="([0-9]+)".*/FIRETESTS \1: \2 tests, \3 skipped, \4 failed, \5 errors/'
  grep -h -A3 '<failure' "${files[@]}" | head -60 || true
fi
exit $code
