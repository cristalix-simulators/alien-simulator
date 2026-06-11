#!/bin/sh

set -a
. /run/secrets/app_secrets
set +a

echo "Running server on port ${SERVER_PORT}. Realm type: ${REALM_TYPE}, id: ${REALM_ID}"
: "${JVM_OPTS:=-Xms1G -Xmx1G}"
echo "JVM opts: ${JVM_OPTS}"

# Intentionally split JVM_OPTS into separate arguments for the Java process.
set -f
# shellcheck disable=SC2086
set -- ${JVM_OPTS}

exec java @jvm.options "$@" -jar paper.jar --port "${SERVER_PORT}"
