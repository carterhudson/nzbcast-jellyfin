package nzbcast.jellyfin

import io.ktor.http.ContentType
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy

/** Jellyfin's JSON: PascalCase names, unknown fields ignored, nulls left out. */
@OptIn(ExperimentalSerializationApi::class)
internal val JellyfinJson = Json {
    namingStrategy = JsonNamingStrategy { _, _, name -> name.replaceFirstChar(Char::uppercaseChar) }
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

internal suspend inline fun <reified T> ApplicationCall.respondJellyfin(value: T) = respondText(
    text = JellyfinJson.encodeToString(value),
    contentType = ContentType.Application.Json,
)

internal suspend inline fun <reified T> ApplicationCall.receiveJellyfin(): T =
    JellyfinJson.decodeFromString(receiveText())

/** A query parameter by name, ignoring case: clients send `parentId` where the API documents `ParentId`. */
internal fun ApplicationCall.query(name: String): String? =
    request.queryParameters.entries().firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

/** Every value of a list parameter, sent repeated (`a=1&a=2`) or comma separated (`a=1,2`). */
internal fun ApplicationCall.queryValues(name: String): List<String> = request.queryParameters.entries()
    .filter { it.key.equals(name, ignoreCase = true) }
    .flatMap { it.value }
    .flatMap { it.split(',') }
    .filter { it.isNotBlank() }
