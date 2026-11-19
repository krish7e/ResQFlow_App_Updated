package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Serializable
data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAt: Long = 0L,
)

@Serializable
data class ConnectedReportRow(
    val id: String,
    @SerialName("tracking_code") val trackingCode: String = "",
    val details: String = "",
    val status: String = "",
    val verification: String = "",
    @SerialName("reported_severity") val reportedSeverity: String = "",
    @SerialName("people_affected") val peopleAffected: Int = 1,
    val landmark: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ConnectedReportUpdate(
    val id: String,
    val message: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

data class SignUpOutcome(
    val session: SupabaseSession?,
    val message: String,
)

data class MissingPersonPayload(
    val description: String,
    val age: Int?,
    val identifyingFeatures: String,
    val lastSeenAtIso: String,
    val latitude: Double,
    val longitude: Double,
    val landmark: String,
)

data class SosRequestPayload(
    val details: String,
    val backendCategory: String,
    val severity: String,
    val people: Int,
    val lifeThreatening: Boolean,
    val latitude: Double,
    val longitude: Double,
    val landmark: String,
    val anonymous: Boolean,
    val name: String?,
    val phone: String?,
    val missing: MissingPersonPayload?,
) {
    fun canonicalHashInput(): String {
        val m = missing?.let {
            "${it.description}|${it.age ?: ""}|${it.identifyingFeatures}|${it.lastSeenAtIso}|${it.latitude}|${it.longitude}|${it.landmark}"
        } ?: ""
        return "$details|$backendCategory|$severity|$people|$lifeThreatening|$latitude|$longitude|$landmark|$anonymous|${name ?: ""}|${phone ?: ""}|$m"
    }
}

class SupabaseClient {
    companion object {
        const val BASE_URL = "https://xcuwpvwpbwbtablrwcdp.supabase.co"
        const val PUBLISHABLE_KEY = "sb_publishable_SLwaZ8Ic4o2WC-mBZjd1pQ_HoR26CC9"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = true
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun signInWithPassword(email: String, password: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            val body = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }.toString().toRequestBody(JSON_MEDIA)

            val req = Request.Builder()
                .url("$BASE_URL/auth/v1/token?grant_type=password")
                .addHeader("apikey", PUBLISHABLE_KEY)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Unable to sign in. Please retry."))
                parseSession(raw) ?: throw IllegalStateException("Invalid authentication response.")
            }
        }

    suspend fun signUp(email: String, password: String): SignUpOutcome =
        withContext(Dispatchers.IO) {
            val body = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }.toString().toRequestBody(JSON_MEDIA)

            val req = Request.Builder()
                .url("$BASE_URL/auth/v1/signup")
                .addHeader("apikey", PUBLISHABLE_KEY)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Unable to create account. Please retry."))
                val session = parseSession(raw)
                if (session == null) {
                    SignUpOutcome(
                        session = null,
                        message = "Check your email to confirm your account, then return here and sign in. If no email arrives, ask the project owner to check email delivery.",
                    )
                } else {
                    SignUpOutcome(session = session, message = "")
                }
            }
        }

    suspend fun signOut(accessToken: String) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$BASE_URL/auth/v1/logout?scope=local")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .post("".toRequestBody(null))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 401 && resp.code != 403) {
                throw IllegalStateException("Sign-out failed. Please retry.")
            }
        }
    }

    suspend fun submitRequest(
        accessToken: String,
        payload: SosRequestPayload,
        submissionId: String,
    ): String = withContext(Dispatchers.IO) {
        val rpcBody = buildJsonObject {
            put("p_details", payload.details)
            put("p_categories", buildJsonArray { add(JsonPrimitive(payload.backendCategory)) })
            put("p_severity", payload.severity)
            put("p_people", payload.people)
            put("p_life_threatening", payload.lifeThreatening)
            put("p_latitude", payload.latitude)
            put("p_longitude", payload.longitude)
            put("p_landmark", payload.landmark)
            put("p_anonymous", payload.anonymous)
            put("p_name", payload.name?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
            put("p_phone", payload.phone?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
            if (payload.missing != null) {
                put(
                    "p_missing",
                    buildJsonObject {
                        put("description", payload.missing.description)
                        put("age", payload.missing.age?.let { JsonPrimitive(it) } ?: kotlinx.serialization.json.JsonNull)
                        put("identifying_features", payload.missing.identifyingFeatures)
                        put("last_seen_at", payload.missing.lastSeenAtIso)
                        put("latitude", payload.missing.latitude)
                        put("longitude", payload.missing.longitude)
                        put("landmark", payload.missing.landmark)
                    },
                )
            } else {
                put("p_missing", kotlinx.serialization.json.JsonNull)
            }
            put("p_submission_id", submissionId)
        }

        val req = Request.Builder()
            .url("$BASE_URL/rest/v1/rpc/resq_flow_submit_request")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(rpcBody.toString().toRequestBody(JSON_MEDIA))
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Submission could not be confirmed. Retry the unchanged form to avoid duplicates."))
            val parsed = runCatching { json.parseToJsonElement(raw).jsonPrimitive.content }.getOrNull()
            parsed ?: raw.trim().trim('"')
        }
    }

    suspend fun reserveAndUploadPhoto(
        accessToken: String,
        requestId: String,
        extension: String,
        mimeType: String,
        bytes: ByteArray,
    ) = withContext(Dispatchers.IO) {
        val reserveBody = buildJsonObject {
            put("p_request_id", requestId)
            put("p_extension", extension)
        }
        val reserveReq = Request.Builder()
            .url("$BASE_URL/rest/v1/rpc/resq_flow_reserve_attachment")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(reserveBody.toString().toRequestBody(JSON_MEDIA))
            .build()

        val objectPath = http.newCall(reserveReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Failed to reserve photo upload."))
            runCatching { json.parseToJsonElement(raw).jsonPrimitive.content }.getOrNull() ?: raw.trim().trim('"')
        }

        val uploadReq = Request.Builder()
            .url("$BASE_URL/storage/v1/object/resq-flow-evidence/$objectPath")
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("x-upsert", "false")
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()

        http.newCall(uploadReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Photo upload failed."))
        }
    }

    suspend fun fetchMyReports(
        accessToken: String,
        userId: String,
        filter: String,
        page: Int,
    ): Pair<List<ConnectedReportRow>, Boolean> = withContext(Dispatchers.IO) {
        val uuidRegex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
        val filterClause = if (filter.isNotBlank()) {
            val enc = URLEncoder.encode(if (uuidRegex.matches(filter)) filter else filter.uppercase(), "UTF-8")
            if (uuidRegex.matches(filter)) "&id=eq.$enc" else "&tracking_code=eq.$enc"
        } else {
            ""
        }
        val start = page * 20
        val end = start + 20
        val url = "$BASE_URL/rest/v1/requests?select=id,tracking_code,details,status,verification,reported_severity,people_affected,landmark,created_at&reporter_id=eq.$userId$filterClause&order=created_at.desc,id.desc"

        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Range-Unit", "items")
            .addHeader("Range", "$start-$end")
            .get()
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Unable to load reports. Retry."))
            val all = json.decodeFromString<List<ConnectedReportRow>>(raw)
            all.take(20) to (all.size > 20)
        }
    }

    suspend fun fetchRequestUpdates(
        accessToken: String,
        requestId: String,
    ): List<ConnectedReportUpdate> = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/rest/v1/request_updates?select=id,message,created_at&request_id=eq.$requestId&citizen_visible=eq.true&order=created_at.desc&limit=100"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("Unable to load updates. Close and reopen this report to retry.")
            json.decodeFromString<List<ConnectedReportUpdate>>(raw)
        }
    }

    private fun parseSession(raw: String): SupabaseSession? {
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        val access = obj["access_token"]?.jsonPrimitive?.content ?: return null
        val refresh = obj["refresh_token"]?.jsonPrimitive?.content.orEmpty()
        val expiresAt = obj["expires_at"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
        val userObj = obj["user"]?.jsonObject ?: return null
        val userId = userObj["id"]?.jsonPrimitive?.content ?: return null
        val email = userObj["email"]?.jsonPrimitive?.content.orEmpty()
        return SupabaseSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            email = email,
            expiresAt = expiresAt,
        )
    }

    private fun extractError(raw: String, fallback: String): String {
        val elem: JsonElement = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return fallback
        val obj: JsonObject = elem as? JsonObject ?: return fallback
        return obj["msg"]?.jsonPrimitive?.content
            ?: obj["message"]?.jsonPrimitive?.content
            ?: obj["error_description"]?.jsonPrimitive?.content
            ?: obj["error"]?.jsonPrimitive?.content
            ?: fallback
    }
}
