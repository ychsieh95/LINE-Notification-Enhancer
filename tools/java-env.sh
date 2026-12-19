#!/usr/bin/env bash
# Source this file from a build or test script to select one complete JDK.

line_enhancer_use_jdk() {
    local candidate="$1" version major tool
    for tool in java javac jar keytool; do
        [[ -x "$candidate/bin/$tool" ]] || return 1
    done
    version=$("$candidate/bin/javac" -version 2>&1) || return 1
    [[ "$version" =~ javac[[:space:]]+([0-9]+) ]] || return 1
    major="${BASH_REMATCH[1]}"
    (( major >= 17 )) || return 1
    export JAVA_HOME="$candidate"
    export PATH="$JAVA_HOME/bin:$PATH"
    JAVA_BIN="$JAVA_HOME/bin/"
}

line_enhancer_find_jdk() {
    local compiler candidate
    if [[ -n "${JAVA_HOME:-}" ]]; then
        if line_enhancer_use_jdk "$JAVA_HOME"; then return 0; fi
        echo "Invalid JAVA_HOME: $JAVA_HOME. Select a complete JDK 17 or later (java, javac, jar, keytool)." >&2
        return 1
    fi

    compiler=$(command -v javac || true)
    if [[ -n "$compiler" ]]; then
        # Linux installations commonly expose javac through /usr/bin symlinks.
        if command -v readlink >/dev/null 2>&1; then
            compiler=$(readlink -f "$compiler" 2>/dev/null || printf '%s' "$compiler")
        fi
        candidate="${compiler%/*}"
        if line_enhancer_use_jdk "${candidate%/*}"; then return 0; fi
    fi

    for candidate in \
        /opt/android-studio/jbr \
        /usr/local/android-studio/jbr \
        "$HOME/android-studio/jbr" \
        "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
        /usr/lib/jvm/*; do
        if line_enhancer_use_jdk "$candidate"; then return 0; fi
    done

    echo "No complete JDK 17 or later found. Set JAVA_HOME to a JDK directory, such as /opt/android-studio/jbr." >&2
    return 1
}

line_enhancer_find_jdk
