package nzbcast.jellyfin

/** Sort directions clients pass in `/Items?SortOrder=...`. */
internal enum class SortOrder(val apiName: String) {
    ASCENDING("Ascending"),
    DESCENDING("Descending"),
    ;

    companion object {
        fun parse(value: String): SortOrder? =
            entries.firstOrNull { it.apiName.equals(value, ignoreCase = true) }
    }
}
