# NzbCast for Jellyfin

Stream movies and TV from Usenet in your Jellyfin apps, without downloading anything first. Today that means
[Swiftfin](https://github.com/jellyfin/Swiftfin) and [Findroid](https://github.com/jarnedemeulemeester/findroid);
other apps get added as people ask for them (see what works, below).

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

One thing to know up front: it isn't a Jellyfin server. It answers the part of Jellyfin's API that supported apps use,
at `http://<server>/jellyfin`, and nothing more. Nothing is stored for Jellyfin, either; item ids encode the TMDB id.

## What works

- **Swiftfin on Apple TV.** It's the one I test with.
- **Swiftfin on iPhone and iPad.** Should work, since it's the same app, but I test on Apple TV.
- **Findroid on Android.** Tested on phone.

## What doesn't work (yet)

These are works in progress. None of them is there today.

| App | Where it stands |
|---|---|
| Streamyfin, Jellyfin Media Player | Untested. Their players handle most files, like Swiftfin's, so it should come down to the API calls each one makes. |
| Jellyfin's web app, the official Android and Android TV apps, Roku and smart TV apps | These need the server to convert files their players can't handle, and the web app needs its own files served. |
| Infuse | Fails to add the server and to open a series. |

And some things a real Jellyfin server does that this doesn't, at least not yet:

- **Transcoding.** Releases play as they are, usually MKV with HEVC video and surround audio, so the player has to
  handle them. Swiftfin's and Findroid's do. Browsers don't, which is why the web app is out for now.
- **Accounts.** Any name signs in, with the server's password, and everyone shares one watch history and one list.
- **Local media.** Everything comes from Usenet, browsed through TMDB. Your own files, music, photos and live TV
  aren't part of it, and probably never will be; a real Jellyfin server already does that well.

Want another app supported? Open an issue. Requests the server doesn't answer show up in its log as
`Jellyfin API not answered: ...`; download the log from `/logs.txt` and paste those lines in, it helps a lot.

## Keep it at home

The first time you open the settings page, it asks you to set a password, and until you do, it's the only thing the
server answers: no browsing, no playing, no logs. After that, Jellyfin apps ask for the password when they sign in,
and the settings page and logs ask for it too, with any user name. It lives in server.env as `NZBCAST_PASSWORD`.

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
3. Open http://nzbcast.local/settings, set a password, then fill in the settings.
4. In Swiftfin, connect to the server `http://nzbcast.local/jellyfin`. Sign in with any user name and the password
   from step 3.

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
NZBCAST_PASSWORD=...       # apps, the settings page and the logs ask for it; the settings page sets it first
NZBCAST_LANGUAGE=en        # optional, audio language; leave it out for each title's original language
NZBCAST_SUBTITLE_LANGUAGE=en  # optional, subtitle language, shown when the audio is in another language
NZBCAST_SUBTITLES=always   # optional, show those subtitles even when the audio is in your language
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

`./deploy.sh user@host` copies a build to a box over SSH and restarts it there as user unit `nzbcast-server`.

## AI disclosure

Anthropic's Claude was used for various tasks on this project, including writing and reviewing code, tests and
documentation. All changes were directed and reviewed by the author.
