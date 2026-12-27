#!/usr/bin/env bash
# Downloads the prebuilt cores that are not kept in git. Run from the repository root.
set -euo pipefail
work=$(mktemp -d)
get() { curl -fsSL --retry 3 -o "$2" "$1"; }
pin() { echo "$1  $2" | sha256sum -c -; }

# Libraries and data files from the public GPL-3.0 release of the original project.
get https://github.com/mlmvpn/mlmvpn_android/releases/download/v1.2.49/mlmvpn-1.2.49-arm64-v8a-release.apk "$work/mlm.apk"
pin fc4e76ee716b97e319858b84a6a38ea13dabb69ed27211d17b91ed46b8584071 "$work/mlm.apk"
for lib in libtun2proxy libtun2socks libhev-socks5-tunnel librstaspoof libmlmdirect; do
  unzip -p "$work/mlm.apk" "lib/arm64-v8a/$lib.so" > "app/src/main/jniLibs/arm64-v8a/$lib.so"
done
unzip -qn "$work/mlm.apk" 'assets/geoip*' 'assets/geosite.dat' 'assets/smart_iran/*' 'assets/direct/*' \
  'assets/argo/*' 'assets/mami/*' -d app/src/main

mkdir -p app/libs
get https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.22/libv2ray.aar app/libs/libv2ray.aar
pin 6dd2e2a0d7a07713790b96109020667594db920153c5a0e924a7dbfa166330e0 app/libs/libv2ray.aar

get https://github.com/Psiphon-Labs/psiphon-tunnel-core-Android-library/raw/master/ca/psiphon/psiphontunnel/2.0.39/psiphontunnel-2.0.39.aar app/libs/psiphontunnel-2.0.39.aar
unzip -tq app/libs/psiphontunnel-2.0.39.aar
python3 scripts/repackage-psiphon-aar.py app/libs/psiphontunnel-2.0.39.aar
rm app/libs/psiphontunnel-2.0.39.aar
ls -l app/libs app/src/main/jniLibs/arm64-v8a
rm -rf "$work"
