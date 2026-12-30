#!/usr/bin/env bash
# Downloads the prebuilt cores that are not kept in git. Run from the repository root.
set -euo pipefail
work=$(mktemp -d)
get() { curl -fsSL --retry 8 --retry-delay 15 --retry-all-errors -o "$2" "$1"; }
pin() { echo "$1  $2" | sha256sum -c -; }

# Libraries and data files from the public GPL-3.0 release of the original project.
get https://github.com/mlmvpn/mlmvpn_android/releases/download/v1.2.49/mlmvpn-1.2.49-arm64-v8a-release.apk "$work/mlm.apk"
pin fc4e76ee716b97e319858b84a6a38ea13dabb69ed27211d17b91ed46b8584071 "$work/mlm.apk"
# Only psiphon's tun2socks still comes from that APK; no other binary of the original project is shipped.
for lib in libtun2socks; do
  unzip -p "$work/mlm.apk" "lib/arm64-v8a/$lib.so" > "app/src/main/jniLibs/arm64-v8a/$lib.so"
done
unzip -qn "$work/mlm.apk" 'assets/geoip*' 'assets/geosite.dat' 'assets/smart_iran/*' 'assets/direct/*' \
  'assets/argo/*' 'assets/mami/*' -d app/src/main

# tun2proxy, from its developer's own release.
get https://github.com/tun2proxy/tun2proxy/releases/download/v0.8.10/tun2proxy-android-libs.zip "$work/t2p.zip"
pin 01d2e269e8dabae475129c8a6e90c8efbf5a9405699868fc44edfe89990b20ae "$work/t2p.zip"
unzip -p "$work/t2p.zip" '*arm64-v8a/libtun2proxy.so' > app/src/main/jniLibs/arm64-v8a/libtun2proxy.so

# Google Script core, from its developer's own release.
get https://github.com/therealaleph/MasterHttpRelayVPN-RUST/releases/download/v1.9.38/mhrv-rs-android-arm64-v8a-v1.9.38.apk "$work/mhrv.apk"
pin 8f5764e27bc3c590bfaf037f6050c03fc8a0dc6203ee0e1e7e277efbba0a1437 "$work/mhrv.apk"
unzip -p "$work/mhrv.apk" lib/arm64-v8a/libmhrv_rs.so > app/src/main/jniLibs/arm64-v8a/libmhrv_rs.so

# Aether (MASQUE, WireGuard, WARP): the developer's own Android executable, checked against its digest.
aether=https://github.com/CluvexStudio/Aether/releases/download/v2.5.0/aether-android-arm64.tar.gz
get "$aether" "$work/aether.tar.gz"
get "$aether.sha256" "$work/aether.sha256"
pin "$(awk '{print $1; exit}' "$work/aether.sha256")" "$work/aether.tar.gz"
mkdir "$work/aether" && tar -xzf "$work/aether.tar.gz" -C "$work/aether"
cp "$(find "$work/aether" -type f -name aether | head -1)" app/src/main/jniLibs/arm64-v8a/libaether.so
# It is started as a program, so a plain shared library would not do.
readelf -h app/src/main/jniLibs/arm64-v8a/libaether.so | grep -Eq 'Entry point address: +0x0*[1-9a-f]'
# The settings the app passes to it must still exist in this version.
for v in AETHER_SOCKS AETHER_PROTOCOL AETHER_CONFIG AETHER_NOIZE AETHER_IP AETHER_PEER AETHER_WG_PEER AETHER_SCAN 'socks5 server listening'; do
  grep -aq -- "$v" app/src/main/jniLibs/arm64-v8a/libaether.so || { echo "Aether no longer knows: $v"; exit 1; }
done

# Windscribe's Stealth/WStunnel proxy, from their official release (third_party/windscribe/PROXY.md).
get https://github.com/Windscribe/Android-App/releases/download/v4.3/mobile.apk "$work/windscribe.apk"
pin 2f763a5f9af3cbdcd551a72bf34d373ce7f71a99a796856b863f95ad39ed76cc "$work/windscribe.apk"
unzip -p "$work/windscribe.apk" lib/arm64-v8a/libwg-go.so > app/src/main/jniLibs/arm64-v8a/libwsproxy.so
pin 2f483432104d15cde09069e93785ca0d786bd2edf651ca083c867264aa750934 app/src/main/jniLibs/arm64-v8a/libwsproxy.so

mkdir -p app/libs
# Xray core: patterniha's build (the Iran configs from v68 on require it).
get https://github.com/patterniha/AndroidLibXrayLite/releases/download/v26.12.27/libv2ray.aar app/libs/libv2ray.aar
pin b3de4fd0ba66d2d4a0cff38cb9cf3e2e4a4bafd372106be0cc04d4bf1b7826b8 app/libs/libv2ray.aar

get https://github.com/Psiphon-Labs/psiphon-tunnel-core-Android-library/raw/master/ca/psiphon/psiphontunnel/2.0.39/psiphontunnel-2.0.39.aar app/libs/psiphontunnel-2.0.39.aar
unzip -tq app/libs/psiphontunnel-2.0.39.aar
python3 scripts/repackage-psiphon-aar.py app/libs/psiphontunnel-2.0.39.aar
rm app/libs/psiphontunnel-2.0.39.aar
get https://github.com/Windscribe/Android-App/raw/2c585dd5979ba93655853d56d849ed8ad2c964cb/base/src/main/libs/wsnet.aar app/libs/wsnet.aar
pin 5b0145d526aa10f6b7ec094639bfc8dc2f187d76d1b70915cf4da4802b822f11 app/libs/wsnet.aar
ls -l app/libs app/src/main/jniLibs/arm64-v8a
rm -rf "$work"
