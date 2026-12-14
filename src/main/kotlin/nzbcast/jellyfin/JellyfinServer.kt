package nzbcast.jellyfin

/** This server as Jellyfin clients know it: fixed ids, since there is one server and one user. */
internal object JellyfinServer {
    const val ID = "6e7a62636173740000000000000000a1"
    const val NAME = "NzbCast"

    /** The Jellyfin release whose API this follows; the one Swiftfin was seen working with. */
    const val VERSION = "12.4.0"
    const val USER_ID = "6e7a62636173740000000000000000b2"
    const val USER_NAME = "NzbCast"

    /** Nothing checks it: NzbCast has no accounts, so any sign-in is accepted. */
    const val ACCESS_TOKEN = "6e7a62636173740000000000000000c3"
}
