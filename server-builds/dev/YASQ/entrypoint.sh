#!/bin/bash
set -e

TYPE=$(echo "${REALM_TYPE:?REALM_TYPE required}" | tr '[:lower:]' '[:upper:]')
ID=${REALM_ID:?REALM_ID required}
PORT=${SERVER_PORT:?SERVER_PORT required}
: "${JVM_OPTS:?JVM_OPTS required (CI/CD variable)}"
if [ "$ID" -ge 0 ] 2>/dev/null; then REALM="$TYPE-$ID"; else REALM="$TYPE-TEST-${ID#-}"; fi

# The map cache is written to /home/<user>, which does not exist in the image.
mkdir -p /home/root /server/dumps /server/crash_logs
export HOME=/home/root
cd /server

if [ -f server.properties ]; then
    sed -i -E "s/^server-port=.*/server-port=$PORT/" server.properties
fi

echo "Starting $REALM on port $PORT"

# -Xmx is provided by the infrastructure through _JAVA_OPTIONS (memoryMb - 768 MB).
set -f
# shellcheck disable=SC2086
set -- ${JVM_OPTS}

exec java \
    @jvm.options \
    -XX:HeapDumpPath=/server/dumps \
    "$@" \
    -jar diamondpaper.jar --port "$PORT" --server-name "$REALM" nogui
