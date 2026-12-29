#!/bin/sh
set -e;cd "$(dirname "$0")"
: "${ANDROID_HOME:=$HOME/workspace/tools/android/sdk}"
NDK=$(ls -d "$ANDROID_HOME"/ndk/*|sort -V|tail -1)
export JAVA_HOME=${JAVA_HOME:-$(ls -d "$HOME"/workspace/tools/android/jdk-21*|head -1)}
export PATH="$JAVA_HOME/bin:$HOME/workspace/.cargo/bin:$PATH"
export RUSTUP_HOME=${RUSTUP_HOME:-$HOME/workspace/.rustup} CARGO_HOME=${CARGO_HOME:-$HOME/workspace/.cargo}
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang"
rustup run stable cargo build --manifest-path rust-core/Cargo.toml --release --target aarch64-linux-android
mkdir -p app/src/main/jniLibs/arm64-v8a
cp rust-core/target/aarch64-linux-android/release/libnetspeed_core.so app/src/main/jniLibs/arm64-v8a/
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleRelease
