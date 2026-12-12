#!/usr/bin/env bash
# Prints the numbers every session compares against (handoff.md, "Numbers to compare against"), read from the
# outputs of the last scripts/verify.sh: tests per module (and where each failing test failed), Android Lint issues per
# category, release classes.dex.
# Reads files only; run it after scripts/verify.sh. CI runs it after the gate so the numbers are in the log.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

python3 - <<'PY'
import glob, re, collections

tests = collections.Counter()
failed = skipped = 0
for f in glob.glob('**/build/test-results/**/TEST-*.xml', recursive=True):
    head = open(f, encoding='utf-8', errors='replace').read(4096)
    m = re.search(r'<testsuite\b[^>]*', head)
    if not m:
        continue
    attrs = dict(re.findall(r'(\w+)="([^"]*)"', m.group(0)))
    module = f.split('/build/')[0] or '.'
    tests[module] += int(attrs.get('tests', 0))
    failed += int(attrs.get('failures', 0)) + int(attrs.get('errors', 0))
    skipped += int(attrs.get('skipped', 0))
print(f"Tests: {sum(tests.values())}, {failed} failing, {skipped} skipped")
for module, n in sorted(tests.items()):
    print(f"  {module}: {n}")

# Each failure's stack, cut to its first lines, the project's own frames, the causes and the suppressed exceptions:
# Gradle's console shows only "TimeoutCancellationException at CoroutineDebugging.kt:42", and CI's report files can't
# always be downloaded.
import xml.etree.ElementTree as ET
for f in sorted(glob.glob('**/build/test-results/**/TEST-*.xml', recursive=True)):
    try:
        cases = ET.parse(f).getroot().iter('testcase')
    except ET.ParseError:
        continue
    for case in cases:
        for problem in list(case.findall('failure')) + list(case.findall('error')):
            print(f"FAILED {case.get('classname')}.{case.get('name')}")
            lines = (problem.text or problem.get('message') or '').splitlines()
            causes = ('Caused by', 'Suppressed:')
            keep = [l for i, l in enumerate(lines) if i < 3 or 'org.rafee_m' in l or l.strip().startswith(causes)]
            for line in keep[:60]:
                print('    ' + line.strip())

lint = 'app/build/reports/lint-results-debug.xml'
try:
    categories = collections.Counter(re.findall(r'<issue\b[^>]*\bcategory="([^"]*)"', open(lint, encoding='utf-8').read()))
    print(f"Android Lint: {sum(categories.values())} issues" + ''.join(f", {c}: {n}" for c, n in sorted(categories.items())))
except FileNotFoundError:
    print(f"Android Lint: no report ({lint})")
PY

shopt -s nullglob
apks=(app/build/outputs/apk/release/*.apk)
if ((${#apks[@]})); then
  for apk in "${apks[@]}"; do
    echo "Release APK $(basename "$apk"): $(stat -c %s "$apk") bytes (padded)"
    unzip -lv "$apk" | awk '$NF ~ /^classes[0-9]*\.dex$/ || $NF ~ /baseline\.prof$/ { print "  " $NF ": " $1 " bytes" }'
  done
else
  echo "Release APK: none (app/build/outputs/apk/release/)"
fi
