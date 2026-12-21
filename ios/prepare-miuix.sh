#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [[ $# -eq 0 ]]; then set -- iphoneos iphonesimulator; fi
for platform in "$@"; do
  case "$platform" in
    iphoneos) source=iosArm64/releaseFramework; task=linkReleaseFrameworkIosArm64 ;;
    iphonesimulator) source=iosSimulatorArm64/debugFramework; task=linkDebugFrameworkIosSimulatorArm64 ;;
    *) echo "Unknown platform: $platform" >&2; exit 2 ;;
  esac
  ../android/gradlew -p Miuix --no-daemon --console=plain "$task"
  dest="build/miuix/$platform"
  mkdir -p "$dest"
  ditto "Miuix/build/bin/$source/TimetableControls.framework" "$dest/TimetableControls.framework"
  test -s "$dest/TimetableControls.framework/TimetableControls"
done
