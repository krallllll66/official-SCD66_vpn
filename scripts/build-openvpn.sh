#!/usr/bin/env bash
# Builds libmlmopenvpn.so (arm64) from the sources pinned in third_party/openvpn3/source-lock.json.
set -euo pipefail
root=$(pwd)
deps="$root/third_party/openvpn3"
ndk=${ANDROID_NDK_LATEST_HOME:-$ANDROID_NDK_HOME}
python3 - "$deps" <<'PY'
import hashlib, io, json, sys, urllib.request, zipfile
deps = sys.argv[1]
for src in json.load(open(deps + "/source-lock.json"))["sources"]:
    data = urllib.request.urlopen(src["url"]).read()
    got = hashlib.sha256(data).hexdigest()
    if got != src["sha256"]:
        sys.exit(f"{src['name']}: digest {got} does not match the lock file")
    zipfile.ZipFile(io.BytesIO(data)).extractall(deps)
PY
cp -r "$deps"/mbedtls-framework-*/. "$deps/mbedtls-mbedtls-3.6.7/framework/"
cmake -S app/src/main/cpp/openvpn -B build/openvpn -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24 -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -DCMAKE_CXX_FLAGS="-include stdlib.h"
cmake --build build/openvpn --parallel
"$ndk"/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip build/openvpn/libmlmopenvpn.so
cp build/openvpn/libmlmopenvpn.so app/src/main/jniLibs/arm64-v8a/
