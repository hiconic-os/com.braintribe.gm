#!/usr/bin/env bash
set -euo pipefail

demo_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
state_dir=${1:-$(mktemp -d)}
classpath="$demo_dir/build:$demo_dir/dist/testReports/manifest_classpath_helper.jar"
if [[ ! -f "$demo_dir/dist/testReports/manifest_classpath_helper.jar" ]]; then
  echo "Run 'hc compile' and 'hc test' in platescript-test first." >&2
  exit 1
fi
step() { java -cp "$classpath" dev.hiconic.platescript.PlateScriptStepper "$state_dir" build-demo "$@"; }

echo "Stored state: $state_dir/build-demo.json"
step init
step until build.compiled
step until build.published  # wait interrupts the selected checkpoint
step input build.approval "Dirk"
step until build.published
step resume                # yield is a separate outbound value
step resume                # complete
