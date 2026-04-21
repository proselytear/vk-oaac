#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIAGRAMS_DIR="${ROOT_DIR}/diagrams"
OUTPUT_DIR="${DIAGRAMS_DIR}/rendered"

mkdir -p "${OUTPUT_DIR}"

for format in svg png; do
  docker run --rm \
    -v "${DIAGRAMS_DIR}:/workspace" \
    plantuml/plantuml:latest \
    "-t${format}" \
    /workspace/*.puml \
    -o /workspace/rendered
done

echo "Generated diagrams into ${OUTPUT_DIR}"

