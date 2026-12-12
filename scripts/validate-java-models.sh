#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD_DIR="$ROOT_DIR/build/java-models"
SOURCE_DIR="$ROOT_DIR/src/model"
TEST_FILE="$ROOT_DIR/tests/java/ModelValidationTest.java"

command -v javac >/dev/null 2>&1 || { echo "ERROR: javac is required."; exit 1; }
command -v java >/dev/null 2>&1 || { echo "ERROR: java is required."; exit 1; }

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"

mapfile -t SOURCES < <(find "$SOURCE_DIR" -type f -name '*.java' | sort)
if [[ ${#SOURCES[@]} -eq 0 ]]; then
  echo "ERROR: no Java model sources found."
  exit 1
fi

javac -encoding UTF-8 -d "$BUILD_DIR" "${SOURCES[@]}" "$TEST_FILE"
java -ea -cp "$BUILD_DIR" ModelValidationTest
