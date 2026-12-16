#!/usr/bin/env bash
# Runs the backend unit tests and prints a per-class table of the results —
# the same table the CI job writes to its GitHub summary, but in your terminal.
#
#   ./scripts/test-summary.sh              runs the tests, then the table
#   ./scripts/test-summary.sh --report     table only, from the last run
#
# Maven already prints a total at the end of a run; this is for seeing which
# class the failures are in without scrolling back through the output.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REPORTS="$ROOT/backend/target/surefire-reports"

if [[ "${1-}" != "--report" ]]; then
  # Not with -e: a failing test must still reach the table below.
  set +e
  "$ROOT/mvnw" -B -ntp -pl backend -am test
  MVN_STATUS=$?
  set -e
else
  MVN_STATUS=0
fi

python3 - "$REPORTS" <<'PY'
import glob, os, sys, xml.etree.ElementTree as ET

reports = sys.argv[1]
files = sorted(glob.glob(os.path.join(reports, "*.xml")))
if not files:
    print(f"\nNo test reports in {reports} — compilation probably failed.")
    raise SystemExit(0)

rows, totals = [], [0, 0, 0, 0]
for path in files:
    suite = ET.parse(path).getroot()
    counts = [int(suite.get(k, 0)) for k in ("tests", "failures", "errors", "skipped")]
    totals = [a + b for a, b in zip(totals, counts)]
    rows.append((suite.get("name", "").split(".")[-1], counts))

width = max(len(name) for name, _ in rows)
head = f"{'Test class':<{width}}  Tests  Fail  Error  Skip"
print("\n" + head)
print("-" * len(head))
for name, (tests, failures, errors, skipped) in rows:
    mark = "" if failures + errors == 0 else "   <--"
    print(f"{name:<{width}}  {tests:>5}  {failures:>4}  {errors:>5}  {skipped:>4}{mark}")
print("-" * len(head))
print(f"{'Total':<{width}}  {totals[0]:>5}  {totals[1]:>4}  {totals[2]:>5}  {totals[3]:>4}\n")
PY

exit $MVN_STATUS
