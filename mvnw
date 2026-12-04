#!/bin/sh
# Script-only Maven launcher. Nothing is downloaded until this script is invoked.
set -eu
if command -v mvn >/dev/null 2>&1; then
    exec mvn "$@"
fi
if ! command -v javac >/dev/null 2>&1 && [ ! -x "${JAVA_HOME:-/nonexistent}/bin/javac" ]; then
    echo 'A JDK is required. Prepare Java 21+ first, then run this command again.' >&2
    exit 1
fi
task_dir=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
distribution_url=$(sed -n 's/^distributionUrl=//p' "$task_dir/.mvn/wrapper/maven-wrapper.properties")
maven_cache="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists/apache-maven-3.9.9"
maven_bin="$maven_cache/apache-maven-3.9.9/bin/mvn"
if [ ! -x "$maven_bin" ]; then
    command -v curl >/dev/null 2>&1 || { echo 'curl or an existing Maven installation is required.' >&2; exit 1; }
    mkdir -p "$maven_cache"
    download_dir=$(mktemp -d "$maven_cache/.download.XXXXXX")
    trap 'rm -rf "$download_dir"' EXIT HUP INT TERM
    curl --fail --location --proto '=https' --tlsv1.2 "$distribution_url" -o "$download_dir/maven.tar.gz"
    curl --fail --location --proto '=https' --tlsv1.2 "$distribution_url.sha512" -o "$download_dir/checksum"
    expected=$(awk '{print $1}' "$download_dir/checksum")
    if command -v sha512sum >/dev/null 2>&1; then
        actual=$(sha512sum "$download_dir/maven.tar.gz" | awk '{print $1}')
    else
        actual=$(shasum -a 512 "$download_dir/maven.tar.gz" | awk '{print $1}')
    fi
    [ "$expected" = "$actual" ] || { echo 'Maven checksum verification failed.' >&2; exit 1; }
    tar -xzf "$download_dir/maven.tar.gz" -C "$download_dir"
    mv "$download_dir/apache-maven-3.9.9" "$maven_cache/"
    rm -rf "$download_dir"
    trap - EXIT HUP INT TERM
fi
exec "$maven_bin" "$@"
