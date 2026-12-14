# NzbCast Jellyfin

Jellyfin's API on top of an [NzbCast](https://github.com/carterhudson/nzbcast) server, so
[Swiftfin](https://github.com/jellyfin/Swiftfin) can browse trending shows and movies, search, resume, keep a list,
and play straight from Usenet. Swiftfin is the target client; other Jellyfin apps are not a goal.

It is not a Jellyfin server. It is a wrapper: a jar the NzbCast server loads, which answers the part of Jellyfin's
API that Swiftfin uses at `http://<server>:8700/jellyfin`. Nothing is stored; item ids encode the TMDB id.

## Build

Check out the server beside this repo as `../nzbcast-server` (a symlink to a checkout works), then:

```bash
./gradlew test jar
```

The jar is `build/libs/nzbcast-jellyfin.jar`. It holds only this wrapper's classes; the server provides the rest.

## Install

Copy the jar into the server's `wrappers` folder, beside its library database, and restart the server. On a box set
up by NzbCast's `install.sh --kiosk` that is:

```bash
mkdir -p ~/.local/share/nzbcast/wrappers
cp nzbcast-jellyfin.jar ~/.local/share/nzbcast/wrappers/
systemctl --user restart nzbcast-server
```

`./deploy.sh [user@host]` does this over SSH (default `kiosk@192.168.4.141`). The server's log says
`Mounting wrapper Jellyfin` when it loads the jar.

In Swiftfin, add a server at `http://<server>:8700/jellyfin` and sign in with any name and password.
