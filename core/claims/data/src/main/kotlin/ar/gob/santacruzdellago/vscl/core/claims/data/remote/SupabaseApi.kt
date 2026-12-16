package ar.gob.santacruzdellago.vscl.core.claims.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Llamadas a PostgREST y Storage con la sesión del vecino. Sin SDK: tres endpoints alcanzan y así no
 * se suma una dependencia más. Un 401 renueva la sesión y reintenta una vez.
 */
class SupabaseApi(private val client: HttpClient, private val config: SupabaseConfig, private val auth: SupabaseAuth) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun <T> rpc(function: String, body: JsonObject, deserializer: KSerializer<T>): T {
        val text = send(HttpMethod.Post, "rest/v1/rpc/$function") {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        return json.decodeFromString(deserializer, text)
    }

    /** RPC que no devuelve nada (`returns void`): PostgREST responde 204 sin cuerpo. */
    suspend fun rpcUnit(function: String, body: JsonObject) {
        send(HttpMethod.Post, "rest/v1/rpc/$function") {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
    }

    /** `select` de PostgREST: [query] lleva los filtros (`claim_id=in.(…)`, `order=…`). */
    suspend fun <T> select(table: String, query: Map<String, String>, deserializer: KSerializer<List<T>>): List<T> {
        val text = send(HttpMethod.Get, "rest/v1/$table") {
            url { query.forEach { (key, value) -> parameters.append(key, value) } }
        }
        return json.decodeFromString(deserializer, text)
    }

    /** Sube una foto al bucket privado. Si ya estaba (reintento tras un corte), se da por subida. */
    suspend fun upload(bucket: String, path: String, bytes: ByteArray) {
        try {
            send(HttpMethod.Post, "storage/v1/object/$bucket/$path") {
                contentType(ContentType.Image.JPEG)
                setBody(bytes)
            }
        } catch (e: SupabaseException) {
            if (!e.isDuplicate) throw e
        }
    }

    /**
     * URLs firmadas de corta duración para fotos del bucket privado. Devuelve ruta → URL absoluta; las
     * que el usuario no puede ver no aparecen.
     */
    suspend fun signedUrls(bucket: String, paths: List<String>, seconds: Int): Map<String, String> {
        if (paths.isEmpty()) return emptyMap()
        val body = buildJsonObject {
            put("expiresIn", seconds)
            put("paths", JsonArray(paths.map(::JsonPrimitive)))
        }
        val text = send(HttpMethod.Post, "storage/v1/object/sign/$bucket") {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        return json.decodeFromString(ListSerializer(SignedUrlDto.serializer()), text)
            .filter { it.error == null && it.path != null && it.signedUrl != null }
            .associate { it.path!! to "${config.baseUrl}/storage/v1${it.signedUrl}" }
    }

    /** Lectura de tablas públicas (configuración) sin sesión: alcanza con la clave pública. */
    suspend fun <T> selectPublic(
        table: String,
        query: Map<String, String>,
        deserializer: KSerializer<List<T>>,
    ): List<T> {
        val response = client.request("${config.baseUrl}/rest/v1/$table") {
            method = HttpMethod.Get
            expectSuccess = false
            header("apikey", config.anonKey)
            url { query.forEach { (key, value) -> parameters.append(key, value) } }
        }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) throw SupabaseException.parse(response.status.value, text)
        return json.decodeFromString(deserializer, text)
    }

    /** Id del usuario; si no hay sesión, crea el usuario anónimo. */
    suspend fun userId(): String = auth.session().userId

    suspend fun hasSession(): Boolean = auth.currentUserId() != null

    private suspend fun send(method: HttpMethod, path: String, block: HttpRequestBuilder.() -> Unit): String {
        repeat(MAX_ATTEMPTS) { attempt ->
            val session = auth.session()
            val response = client.request("${config.baseUrl}/$path") {
                this.method = method
                expectSuccess = false
                header("apikey", config.anonKey)
                bearerAuth(session.accessToken)
                block()
            }
            val text = response.bodyAsText()
            when {
                response.status.isSuccess() -> return text
                response.status == HttpStatusCode.Unauthorized && attempt < MAX_ATTEMPTS - 1 -> auth.invalidate()
                else -> throw SupabaseException.parse(response.status.value, text)
            }
        }
        error("inalcanzable")
    }

    @Serializable
    private data class SignedUrlDto(
        val path: String? = null,
        @SerialName("signedURL") val signedUrl: String? = null,
        val error: String? = null,
    )

    private companion object {
        const val MAX_ATTEMPTS = 2
    }
}
