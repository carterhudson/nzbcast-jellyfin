#!/bin/bash
# Build the wrapper's jar, copy it to the server's wrappers folder on the box and restart the server.
# Usage: ./deploy.sh [user@host]
set -euo pipefail
HOST=${1:-kiosk@192.168.4.141}
WRAPPERS=.local/share/nzbcast/wrappers
cd "$(dirname "$0")"
# `./gradlew deploy` builds first and sets SKIP_BUILD, so Gradle is not started again from inside itself.
[ -n "${SKIP_BUILD:-}" ] || ./gradlew -q jar
# Any older jar of this wrapper, under another name, would load beside the new one.
ssh "$HOST" "mkdir -p $WRAPPERS && find $WRAPPERS -name '*jellyfin*.jar' ! -name nzbcast-jellyfin.jar -delete"
rsync -a build/libs/nzbcast-jellyfin.jar "$HOST:$WRAPPERS/nzbcast-jellyfin.jar"
ssh "$HOST" 'systemctl --user restart nzbcast-server'
