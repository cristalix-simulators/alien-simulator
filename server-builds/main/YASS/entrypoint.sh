#!/bin/bash
set -e

: "${REALM_TYPE:?REALM_TYPE required}"
: "${REALM_ID:?REALM_ID required}"
: "${JVM_OPTS:?JVM_OPTS required (CI/CD variable)}"

echo "Realm type: ${REALM_TYPE}, id: ${REALM_ID}"
echo "JVM opts: ${JVM_OPTS}"

mkdir -p /app/dumps
cd /app

set -f
# shellcheck disable=SC2086
set -- ${JVM_OPTS}

exec java \
    @jvm.options \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/app/dumps \
    "$@" \
    -jar app.jar
