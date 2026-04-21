#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RESULTS_DIR="${ROOT_DIR}/jmeter/results"
SCENARIO="${1:-smoke}"

case "${SCENARIO}" in
  smoke)
    PLAN="smoke.jmx"
    ;;
  mix)
    PLAN="mix-traffic.jmx"
    ;;
  partner-slow)
    PLAN="partner-slow.jmx"
    ;;
  *)
    echo "Unknown scenario: ${SCENARIO}" >&2
    exit 1
    ;;
esac

mkdir -p "${RESULTS_DIR}"

docker run --rm \
  -v "${ROOT_DIR}/jmeter:/tests" \
  justb4/jmeter:5.6.3 \
  -n \
  -t "/tests/${PLAN}" \
  -l "/tests/results/${SCENARIO}.jtl" \
  -Jhost="${JMETER_HOST:-host.docker.internal}" \
  -Jport="${JMETER_PORT:-8080}"

