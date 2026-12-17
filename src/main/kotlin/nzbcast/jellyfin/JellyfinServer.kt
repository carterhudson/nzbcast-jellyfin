package nzbcast.jellyfin

/** This server as Jellyfin clients know it: fixed ids, since there is one server and one user. */
internal object JellyfinServer {
    const val ID = "6e7a62636173740000000000000000a1"
    const val NAME = "NzbCast"
    const val PRODUCT_NAME = "Jellyfin Server"

    /** A current Jellyfin 10.10 release whose API this follows. */
    const val VERSION = "10.10.7"
    const val USER_ID = "6e7a62636173740000000000000000b2"
    const val USER_NAME = "NzbCast"
}
