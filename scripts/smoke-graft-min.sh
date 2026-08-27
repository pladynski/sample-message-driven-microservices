#!/usr/bin/env bash
# From a SEPARATE JVM, call AccountClient / ProductClient over WS to localhost account/product nodes.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ORDER="$ROOT/order-service"
LOG="${1:-/workspace/conversions/piomin-msg-test.log}"
export ACCOUNT_GRAFT_HOST="${ACCOUNT_GRAFT_HOST:-ws://localhost:19280/ws}"
export PRODUCT_GRAFT_HOST="${PRODUCT_GRAFT_HOST:-ws://localhost:19290/ws}"

if [ ! -d "$ORDER/target/classes" ]; then
  mvn -f "$ROOT/pom.xml" -pl order-service -am package -DskipTests -q
fi

CP_FILE="$(mktemp)"
mvn -f "$ORDER/pom.xml" -q -DincludeScope=compile dependency:build-classpath -Dmdep.outputFile="$CP_FILE"
CP="$ORDER/target/classes:$(cat "$CP_FILE")"
rm -f "$CP_FILE"

mkdir -p /tmp/smoke-msg-classes
javac -cp "$CP" -d /tmp/smoke-msg-classes "$ROOT/scripts/SmokeRemote.java"

{
  echo "==== graftcode-min smoke $(date -Is) PT / $(TZ=Europe/Warsaw date -Is) ===="
  echo "caller will be a separate JVM; account gg and product gg must already be up"
  ss -tlnp 2>/dev/null | awk '/19280|19290/' || true
  echo "--- gg processes ---"
  ps -eo pid,cmd | awk '/gg --runtime/ && !/awk/'
  echo "--- invoke ---"
  java -cp "/tmp/smoke-msg-classes:$CP" SmokeRemote
  echo "--- account node log (pid lines) ---"
  grep -a "account pid=\|bootstrapping original AccountConfig\|findByCustomer\|process(" /tmp/gg-logs/account.gg.log | tail -20 || true
  echo "--- product node log (pid lines) ---"
  grep -a "product pid=\|bootstrapping original ProductConfig\|findById\|process(" /tmp/gg-logs/product.gg.log | tail -20 || true
} 2>&1 | tee "$LOG"
