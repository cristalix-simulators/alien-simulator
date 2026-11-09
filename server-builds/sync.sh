#!/bin/sh
# Mirrors server-builds/<branch>/<realm>/ into the matching server-builds repository on git.c7x.dev,
# injects the freshly built jars, and pushes to <branch> if anything changed.
#
# Usage: server-builds/sync.sh <REALM> <BRANCH>
# Every variable below must be provided by GitLab CI/CD; there are no defaults.
set -eu

realm=${1:?realm required}
branch=${2:?branch required}

: "${SERVER_BUILDS_TOKEN:?SERVER_BUILDS_TOKEN required (CI/CD variable)}"
: "${SERVER_BUILDS_URL:?SERVER_BUILDS_URL required (CI/CD variable)}"
: "${GITLAB_USER_NAME:?GITLAB_USER_NAME required (predefined CI variable)}"
: "${GITLAB_USER_EMAIL:?GITLAB_USER_EMAIL required (predefined CI variable)}"
: "${CI_COMMIT_SHORT_SHA:?CI_COMMIT_SHORT_SHA required (predefined CI variable)}"
: "${CI_COMMIT_TITLE:?CI_COMMIT_TITLE required (predefined CI variable)}"

case $SERVER_BUILDS_URL in
    */groups/*)
        echo "SERVER_BUILDS_URL must be the group path (https://<host>/<group>/...), not a /groups/ web URL" >&2
        exit 1
        ;;
    https://*) ;;
    *) echo "SERVER_BUILDS_URL must start with https://" >&2; exit 1 ;;
esac

root=$(cd "$(dirname "$0")/.." && pwd)
src="$root/server-builds/$branch/$realm"
[ -d "$src" ] || { echo "No server build at $src" >&2; exit 1; }

base_url=${SERVER_BUILDS_URL%/}
remote="https://oauth2:${SERVER_BUILDS_TOKEN}@${base_url#https://}/$realm.git"

# Copies the single jar matching $2 in directory $1 to $3, ignoring thin/sources/javadoc jars.
inject() {
    found=$(find "$root/$1" -maxdepth 1 -name "$2" \
        ! -name '*-thin.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' 2>/dev/null)
    count=$(printf '%s' "$found" | grep -c . || true)
    if [ "$count" -ne 1 ]; then
        echo "Expected exactly 1 jar matching $1/$2, found $count" >&2
        [ -n "$found" ] && echo "$found" >&2
        exit 1
    fi
    mkdir -p "$(dirname "$3")"
    cp "$found" "$3"
    echo "Injected $found -> $3"
}

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
repo="$work/repo"

git init -q "$repo"
cd "$repo"
git remote add origin "$remote"

set +e
git ls-remote --exit-code --heads origin "$branch" >/dev/null
rc=$?
set -e
case $rc in
    0)
        git fetch -q --depth 1 origin "$branch"
        git checkout -q -b "$branch" FETCH_HEAD
        ;;
    2)
        echo "Branch $branch does not exist in $realm yet, creating it"
        git checkout -q --orphan "$branch"
        ;;
    *)
        echo "Cannot reach $base_url/$realm.git (git exit code $rc)" >&2
        exit 1
        ;;
esac

rsync -a --delete --exclude=/.git "$src/" "$repo/"

case $realm in
    YAS)
        inject plugin/build/libs 'plugin-*.jar' plugins/app-plugin.jar
        inject mod/build/libs 'mod-bundle-*.jar' mods/Simulator-mod.jar
        ;;
    YASE)
        inject event-plugin/build/libs 'event-plugin-*.jar' plugins/app-plugin.jar
        inject event-mod/build/libs 'event-mod-bundle-*.jar' mods/Simulator-mod.jar
        ;;
    YASQ)
        inject core-artifacts/queue 'app-plugin.jar' plugins/app-plugin.jar
        ;;
    YASS)
        inject core-artifacts/simulator-service 'app.jar' app.jar
        ;;
    *)
        echo "Unknown realm $realm: add its jars to server-builds/sync.sh" >&2
        exit 1
        ;;
esac

git add -A
if git diff --cached --quiet 2>/dev/null && git rev-parse -q --verify HEAD >/dev/null; then
    echo "$realm@$branch is up to date"
    exit 0
fi

git -c user.name="$GITLAB_USER_NAME" \
    -c user.email="$GITLAB_USER_EMAIL" \
    commit -q \
    -m "Sync from alien-simulator@$CI_COMMIT_SHORT_SHA" \
    -m "$CI_COMMIT_TITLE"
git push -q origin "HEAD:refs/heads/$branch"
echo "Pushed $realm@$branch"
