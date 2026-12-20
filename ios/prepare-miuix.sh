#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
../android/gradlew -p Miuix --no-daemon --console=plain \
  linkReleaseFrameworkIosArm64 linkDebugFrameworkIosSimulatorArm64
for platform in iphoneos iphonesimulator; do
  source=iosArm64/releaseFramework
  if [[ "$platform" == iphonesimulator ]]; then source=iosSimulatorArm64/debugFramework; fi
  dest="build/miuix/$platform"
  mkdir -p "$dest"
  ditto "Miuix/build/bin/$source/TimetableControls.framework" "$dest/TimetableControls.framework"
  test -s "$dest/TimetableControls.framework/TimetableControls"
done
