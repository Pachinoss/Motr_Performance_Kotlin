package com.example.taller.data

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking
import com.example.taller.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Url
import java.io.IOException

const val SITE = "https://tallermotor.loveslife.biz/"

interface TallerRepository {
    suspend fun get(route: String): Any
    suspend fun change(route: String, body: JSONObject, method: String = "POST"): JSONObject
}

private interface TallerApi {
    @GET suspend fun get(@Url url: String): Response<ResponseBody>
    @POST suspend fun post(@Url url: String, @Header("X-CSRF-Token") token: String, @Body body: RequestBody): Response<ResponseBody>
    @PUT suspend fun put(@Url url: String, @Header("X-CSRF-Token") token: String, @Body body: RequestBody): Response<ResponseBody>
    @HTTP(method = "DELETE", hasBody = true)
    suspend fun delete(@Url url: String, @Header("X-CSRF-Token") token: String, @Body body: RequestBody): Response<ResponseBody>
}

class HttpTallerRepository(context: Context) : TallerRepository {
    private val mutex = Mutex()
    private val hosting = HostingSession(context.applicationContext)
    private var csrfToken: String? = null
    private val client = OkHttpClient.Builder()
        .followSslRedirects(false)
        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder().header("User-Agent", hosting.userAgent).build()
            val response = chain.proceed(request)
            val browserCheck = response.peekBody(2048).string().let {
                it.contains("/aes.js") && it.contains("slowAES")
            }
            if (browserCheck) {
                response.close()
                // Este interceptor se ejecuta en el hilo de red, nunca en el de la pantalla.
                runBlocking { hosting.verify(BuildConfig.API_BASE_URL) }
                chain.proceed(request)
            } else response
        }
        .addInterceptor { chain ->
            val request = chain.request()
            val connection = if (request.url.encodedPath.endsWith("/api/assistant")) {
                chain.withReadTimeout(95, java.util.concurrent.TimeUnit.SECONDS)
            } else chain
            connection.proceed(request)
        }
        .cookieJar(hosting).build()
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL).client(client).build().create(TallerApi::class.java)

    override suspend fun get(route: String): Any = withContext(Dispatchers.IO) {
        mutex.withLock {
            when (route) {
                "session" -> readSession()
                "adminDashboard" -> {
                    val response = api.get("api/adminDashboard")
                    if (response.code() == 404) {
                        close(response)
                        decode(api.get("mobile.php?route=adminDashboard"))
                    } else decode(response)
                }
                else -> decode(api.get("api/$route"))
            }
        }
    }

    override suspend fun change(route: String, body: JSONObject, method: String): JSONObject = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (csrfToken == null) readSession()
            val token = checkNotNull(csrfToken)
            val payload = body.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val path = "api/$route"
            val response = when (method) {
                "POST" -> api.post(path, token, payload)
                "PUT" -> api.put(path, token, payload)
                "DELETE" -> api.delete(path, token, payload)
                else -> error("Método HTTP no admitido")
            }
            try {
                decode(response) as? JSONObject ?: throw IOException("Respuesta inesperada del servidor.")
            } finally {
                // La siguiente petición abrirá una sesión nueva después de cerrar sesión.
                if (route == "logout" || response.code() == 403) csrfToken = null
            }
        }
    }

    private suspend fun readSession(): JSONObject {
        var response = api.get("api/session")
        if (response.code() == 404) {
            close(response)
            response = api.get("mobile.php?route=session")
        }
        val session = if (response.code() == 404) {
            close(response)
            readWebsiteSession()
        } else decode(response) as? JSONObject
            ?: throw IOException("El servidor no ha proporcionado una sesión válida.")
        csrfToken = session.getString("csrf")
        return session
    }

    private suspend fun readWebsiteSession(): JSONObject {
        val response = api.get("")
        val html = response.body()?.use { it.string() }.orEmpty()
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw IOException("No se pudo iniciar una sesión segura con el taller.")
        }
        fun meta(name: String): String = Regex(
            """<meta\s+name=["']$name["']\s+content=["']([^"']*)["']""", RegexOption.IGNORE_CASE
        ).find(html)?.groupValues?.get(1).orEmpty()
        val csrf = meta("csrf-token")
        if (!csrf.matches(Regex("[a-fA-F0-9]{64}"))) {
            throw IOException("No se pudo verificar la sesión del taller. Inténtalo de nuevo.")
        }
        val authenticated = (meta("session-expires").toLongOrNull() ?: 0L) > System.currentTimeMillis() / 1000L
        val role = if (authenticated) meta("session-role").takeIf { it == "admin" || it == "client" } ?: "guest" else "guest"
        return json("csrf" to csrf, "role" to role)
    }

    private fun close(response: Response<ResponseBody>) {
        response.body()?.close()
        response.errorBody()?.close()
    }

    private fun decode(response: Response<ResponseBody>): Any {
        val text = (response.body() ?: response.errorBody())?.use { it.string() }.orEmpty()
        val value = runCatching { JSONTokener(text).nextValue() }.getOrNull()
        val objectValue = value as? JSONObject
        if (!response.isSuccessful || objectValue?.optString("status") == "error") {
            val detail = objectValue?.optString("message").orEmpty()
            throw ApiException(response.code(), detail.ifBlank { "El servidor devolvió el código HTTP ${response.code()}." })
        }
        if (value !is JSONObject && value !is JSONArray) throw IOException("El servidor no devolvió los datos esperados.")
        return value
    }
}

class ApiException(val code: Int, message: String) : IOException(message)

fun json(vararg fields: Pair<String, Any>): JSONObject = JSONObject(mapOf(*fields))

fun Any.items(): List<JSONObject> = (this as? JSONArray)?.let { array ->
    (0 until array.length()).mapNotNull(array::optJSONObject)
}.orEmpty()


