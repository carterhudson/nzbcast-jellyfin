# NzbCast for Jellyfin

Stream movies and TV from Usenet in your Jellyfin apps, without downloading anything first. Today that means
[Swiftfin](https://github.com/jellyfin/Swiftfin); other apps get added as people ask for them (see what works,
below).

Here's the idea: you pick something, press play, and it plays. No download queue, no waiting on a whole file, no
folder of media to manage. When you press play, NzbCast searches your indexers, ranks what it finds, and streams the
best release straight from your Usenet provider. If a release turns out to be dead, it quietly moves on to the next
one.

This repo is the [NzbCast server](https://github.com/carterhudson/nzbcast-server) with Jellyfin's API in front of
it, so a Jellyfin app works as the player. What you get:

- Trending shows and movies, as two libraries
- Search
- Continue Watching and Next Up, from your watch progress
- Favorites, which double as your list
- Played marks, per episode or for a whole show
- Your preferred audio language, when a release says which it has

One thing to know up front: it isn't a Jellyfin server. It answers the part of Jellyfin's API that Swiftfin uses,
at `http://<server>/jellyfin`, and nothing more. Nothing is stored for Jellyfin, either; item ids encode the TMDB id.

## What works

- **Swiftfin on Apple TV.** It's the one I test with.
- **Swiftfin on iPhone and iPad.** Should work, since it's the same app, but I test on Apple TV.

## What doesn't work (yet)

These are works in progress. None of them is there today.

| App | Where it stands |
|---|---|
| Findroid, Streamyfin, Jellyfin Media Player | Untested. Their players handle most files, like Swiftfin's, so it should come down to the API calls each one makes. |
| Jellyfin's web app, the official Android and Android TV apps, Roku and smart TV apps | These need the server to convert files their players can't handle, and the web app needs its own files served. |
| Infuse | Fails to add the server and to open a series. |

And some things a real Jellyfin server does that this doesn't, at least not yet:

- **Transcoding.** Releases play as they are, usually MKV with HEVC video and surround audio, so the player has to
  handle them. Swiftfin's does. Browsers don't, which is why the web app is out for now.
- **Accounts.** Any name signs in, with the server's password if you set one, and everyone shares one watch history
  and one list.
- **Local media.** Everything comes from Usenet, browsed through TMDB. Your own files, music, photos and live TV
  aren't part of it, and probably never will be; a real Jellyfin server already does that well.

Want another app supported? Open an issue. Requests the server doesn't answer show up in its log at `/logs` as
`Jellyfin API not answered: ...`; pasting those in helps a lot.

## Keep it at home

Out of the box, NzbCast has no password. Anyone who can reach it can browse, play, change your settings, read the
logs, and stream on your Usenet account. Set a password on the settings page (`NZBCAST_PASSWORD` in server.env) and
Jellyfin apps will ask for it when they sign in. The settings page and logs ask for it too, with any user name.

Even with a password, keep it on your home network and don't forward its port to the internet. It speaks plain HTTP,
so that password crosses the network unencrypted. If you want it away from home, put it behind a VPN like Tailscale
or WireGuard. `tailscale serve`, or a reverse proxy like Caddy, gets you HTTPS as well.

## Disclaimer

NzbCast doesn't host, index, or provide any content. It searches the indexers you set up and streams from the Usenet
provider you pay for. What you stream is on you, so follow the laws where you live.

## Requirements

- A Usenet provider and a Newznab indexer (an API URL and key). More indexers, and block accounts on other
  providers, are optional.
- A TMDB API read access token. An OMDb (Open Movie Database) key is optional and adds Rotten Tomatoes scores.
- A PC running Ubuntu, anywhere on your network. The installer installs everything else.
- To build it yourself: JDK 17 or newer.

## Install

1. Install Ubuntu.
2. Run:

   ```bash
   curl -fsSL https://github.com/carterhudson/nzbcast-jellyfin/releases/latest/download/install.sh | sudo bash
   ```

   It installs NzbCast as a system service and names the machine `nzbcast` on your network (set
   `NZBCAST_HOSTNAME` for another name), so the server is at http://nzbcast.local.

   Run it again to update. Settings, watch progress and My List are kept. To remove NzbCast, run `uninstall.sh`
   from the same release; `--purge` also deletes settings and the library.
3. Fill in the settings at http://nzbcast.local/settings.
4. In Swiftfin, add the server `http://nzbcast.local/jellyfin` and sign in with any name, and the password if you
   set one.

The settings form writes `/etc/nzbcast/server.env` (`~/.config/nzbcast/server.env` when the server runs as a user,
as on a TV box or a computer). You can also edit it by hand:

```bash
TMDB_READ_TOKEN=...
NEWZNAB_URL=https://indexer.example/api
NEWZNAB_API_KEY=...
NEWZNAB_2_URL=...          # optional, more indexers searched together with the first; also _API_KEY.
                           # Number more of them _3, _4 and so on.
USENET_HOST=news.example.com
USENET_PORT=563            # optional, default 563
USENET_USER=...
USENET_PASS=...
USENET_CONNECTIONS=20      # optional, default 20
USENET_BLOCK_1_HOST=...    # optional block account, asked for articles the provider is missing; also _PORT,
                           # _USER, _PASS and _CONNECTIONS. Number more of them _2, _3 and so on.
OMDB_API_KEY=...           # optional
NZBCAST_PASSWORD=...       # optional; apps, the settings page and the logs ask for it
NZBCAST_LANGUAGE=en        # optional, audio language; leave it out for each title's original language
```

Watch progress, My List and failed releases are stored in `/var/lib/nzbcast/library.db`
(`~/.local/share/nzbcast/library.db` when the server runs as a user).

## Build

Check out [nzbcast-server](https://github.com/carterhudson/nzbcast-server) beside this repo as `../nzbcast-server`,
then:

```bash
./gradlew test installDist   # the app is build/install/server, started with bin/server
./gradlew run                # run on this computer; set the variables above in the environment first
```

`./deploy.sh [user@host]` copies a build to a box over SSH and restarts it there as user unit `nzbcast-server`
(default `kiosk@192.168.4.141`).

## AI disclosure

Anthropic's Claude was used for various tasks on this project, including writing and reviewing code, tests and
documentation. All changes were directed and reviewed by the author.
