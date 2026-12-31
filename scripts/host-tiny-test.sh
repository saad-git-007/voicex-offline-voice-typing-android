#!/usr/bin/env bash
# TinyASR smoke test on the build machine: builds app/src/main/rust/voicex-tiny for the host and transcribes the bundled
# English and Urdu clips through the real JNI layer.
#   scripts/host-tiny-test.sh [folder with en-ru-uk.tzf.gz and hi-mr-ur.tzf.gz]     (default: .models)
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
models="$(readlink -f "${1:-$root/.models}")"
cargo build --release --locked --manifest-path "$root/app/src/main/rust/voicex-tiny/Cargo.toml" --target-dir "$root/app/build/cargo-host"
cd "$root"
./gradlew :app:testDebugUnitTest --tests 'com.voicex.app.TinyAsrJniTest' -i --console=plain --no-configuration-cache \
  -Dvoicex.tinyLib="$root/app/build/cargo-host/release/libvoicex_tiny.so" \
  -Dvoicex.tinyEn="$models/en-ru-uk.tzf.gz" -Dvoicex.tinyUr="$models/hi-mr-ur.tzf.gz" \
  | grep -E "TinyASR (English|Urdu):|TinyAsrJniTest|BUILD|FAILED|SKIPPED"
