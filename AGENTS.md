# NzbCast Jellyfin

Jellyfin's API on top of an NzbCast server, so Swiftfin can browse and play NzbCast. Swiftfin is the target client;
other Jellyfin apps (Infuse, Jellyfin's own) are not a goal, though they may work. It is a wrapper: a jar the server
loads at startup and mounts at `/jellyfin`.

## How it plugs in

- `JellyfinWrapper` implements `nzbcast.api.NzbWrapper` and is listed in
  `src/main/resources/META-INF/services/nzbcast.api.NzbWrapper`, so the server finds it with `ServiceLoader`.
- It compiles against the server repo's `api` module (`nzbcast:api`): `NzbCore` for search, playback, progress and
  My List, and the `nzbcast.shared` models. Nothing else from the server is visible.
- The server provides `api`, Ktor (with WebSockets) and kotlinx.serialization at runtime, so they are `compileOnly`
  and the jar holds only `nzbcast/jellyfin` classes. Tests get them through `testImplementation`.
- The server loads wrapper jars from a `wrappers` folder beside its library database. On the box that is
  `~/.local/share/nzbcast/wrappers`, and the server is the systemd user unit `nzbcast-server`. It logs
  `Mounting wrapper Jellyfin` when it finds this one; a missing jar is simply not mounted.

## Code (`src/main/kotlin/nzbcast/jellyfin`)

- `JellyfinApiRoutes.kt`: mounts every route group under `/jellyfin`. A request no route answers is logged as
  `Jellyfin API not answered: ...`, which is how the next piece to build is chosen.
- `SystemRoutes`, `ClientRoutes`: server info, sign-in (any sign-in is accepted; NzbCast has no accounts), and the
  calls a client makes that need only a fixed or empty answer.
- `BrowseRoutes`: trending shows and movies as two libraries, search, seasons, episodes, similar titles, images.
- `ContinueRoutes`: Resume and Next Up from the viewer's progress.
- `UserDataRoutes`: favorites as My List, and played marks.
- `PlaybackRoutes`, `PickedStreams`: PlaybackInfo picks a release, probes it and redirects playback to its stream.
  One release is held per title, so the probe, playback and seeks all hit the same one.
- `SocketRoutes`: Jellyfin's live connection, answering keep-alives only.
- `ItemRef`: the item id scheme (below). The DTO files (`BaseItemDto`, `UserDto`, ...) mirror Jellyfin's JSON.

## Item ids

Ids are 32 hex digits, like Jellyfin's GUIDs, and encode the item itself, so nothing is stored: kind (2 digits),
TMDB id (8), season (4), episode (4), then zeros. Kinds: `10` shows library, `11` movies library, `31` movie,
`21` series, `22` season, `23` episode. Clients may send an id with a GUID's dashes; `itemRef` accepts both.
The server and user ids are fixed (`JellyfinServer`), since there is one server and one user.

## Commands

```bash
./gradlew test jar                      # tests, then build/libs/nzbcast-jellyfin.jar
./gradlew deploy [-Phost=user@host]     # build, then deploy.sh: copy the jar to the box (default kiosk@192.168.4.141)
./deploy.sh [user@host]                 # the same without Gradle in front; restarts nzbcast-server
```

The build needs the server checked out beside this repo as `../nzbcast-server`: `settings.gradle.kts` includes it
as a composite build and takes `nzbcast:api` from its `:api` project. `api` is Kotlin multiplatform; Gradle picks
its JVM variant for this JVM build.

## Gotchas

- Swiftfin will not start playback without the user's `Configuration` (`UserConfiguration` in `UserDto`).
- Swiftfin asks for PlaybackInfo, then opens the stream, then reopens it on every seek. `PickedStreams` keeps
  them on one release; a fresh pick for each would race releases every time.
- A release ffprobe cannot read is marked failed and the next one tried, a few times at most.
- Never bundle Ktor, kotlinx.serialization or `api` into the jar: the server's copies must be the only ones, or
  classes load twice and the wrapper's routes and the server's types stop matching.
- Secrets (TMDB, indexer and Usenet credentials) live in the server's `server.env` on the box. This repo needs none.

## Conventions

- Commit messages are one plain sentence describing the user-visible effect. One topic per commit.
- One top-level type per file.
- Kotlin 2.5, JVM toolchain 17, like the server. Versions live in `gradle/libs.versions.toml` and match the
  server's catalog.
