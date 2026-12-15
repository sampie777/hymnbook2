package dev.bellville.hymnbook.core.network

import dev.bellville.hymnbook.core.model.ApiEnvelope
import dev.bellville.hymnbook.core.model.BundleSummary
import dev.bellville.hymnbook.core.model.BundleUpdate
import dev.bellville.hymnbook.core.model.SongBundle
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/** The hymn server, behind an interface so every session test runs without a network. */
interface HymnTransport {
    suspend fun listBundles(): List<BundleSummary>
    suspend fun fetchBundle(uuid: String): SongBundle
    suspend fun fetchBundleUpdates(): List<BundleUpdate>
}

class HymnTransportException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * The live server: jschedule.sajansen.nl, the same public database the React Native app reads.
 * No authentication is needed for songs and bundles (documents do need a server-approved JWT, which
 * this rewrite does not port).
 */
class HymnApi(
    private val http: HttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : HymnTransport {

    override suspend fun listBundles(): List<BundleSummary> =
        get("/songs/bundles?loadSongs=false&loadVerses=false&loadAbcMelodies=false")

    override suspend fun fetchBundle(uuid: String): SongBundle =
        get("/songs/bundles/$uuid?loadSongs=true&loadVerses=true&loadAbcMelodies=true")

    override suspend fun fetchBundleUpdates(): List<BundleUpdate> =
        get("/songs/bundles/updates")

    private suspend inline fun <reified T> get(path: String): T {
        val response = try {
            http.get(baseUrl + path) {
                header(HttpHeaders.Accept, "application/json")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw HymnTransportException("Could not reach the hymn server. Check your connection and try again.", e)
        }
        if (!response.status.isSuccess()) {
            throw HymnTransportException("The hymn server replied ${response.status.value}.")
        }
        val envelope = try {
            response.body<ApiEnvelope<T>>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw HymnTransportException("The server's answer could not be read.", e)
        }
        if (!envelope.type.equals("SUCCESS", ignoreCase = true)) {
            throw HymnTransportException(envelope.error ?: "The server reported an error.")
        }
        return envelope.content ?: throw HymnTransportException("The server returned no content.")
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://jschedule.sajansen.nl/api/v1"
    }
}
