package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.PersistedDemoState
import com.example.domain.Roles
import com.example.domain.SeedData
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "resqflow_prefs")

class ResQPreferences(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    companion object {
        private val KEY_DEMO_STATE = stringPreferencesKey("resqflow_v1")
        private val KEY_SESSION = stringPreferencesKey("supabase_session")
    }

    suspend fun loadDemoState(): PersistedDemoState {
        val prefs = context.dataStore.data.first()
        val raw = prefs[KEY_DEMO_STATE] ?: return SeedData.makeSeed()
        return parseAndNormalizeDemoState(raw) ?: SeedData.makeSeed()
    }

    fun parseAndNormalizeDemoState(raw: String): PersistedDemoState? {
        return runCatching {
            // Normalize retired roles (e.g., "coordinator") in raw JSON before decoding
            // so persisted profiles migrate cleanly to Citizen without resetting data.
            val root = json.parseToJsonElement(raw).jsonObject
            val userObj = root["user"]?.jsonObject
            val rawRole = userObj?.get("role")?.jsonPrimitive?.content
            val normalizedRole = Roles.normalizeRole(rawRole).wire
            val patchedRoot: JsonObject = if (userObj != null && rawRole != normalizedRole) {
                buildJsonObject {
                    root.forEach { (k, v) ->
                        if (k == "user") {
                            put(
                                "user",
                                buildJsonObject {
                                    userObj.forEach { (uk, uv) ->
                                        if (uk == "role") put("role", normalizedRole) else put(uk, uv)
                                    }
                                },
                            )
                        } else {
                            put(k, v)
                        }
                    }
                }
            } else {
                root
            }
            json.decodeFromJsonElement(PersistedDemoState.serializer(), patchedRoot)
        }.getOrNull()
    }

    suspend fun saveDemoState(state: PersistedDemoState) {
        val encoded = json.encodeToString(state)
        context.dataStore.edit { prefs ->
            prefs[KEY_DEMO_STATE] = encoded
        }
    }

    suspend fun loadSession(): SupabaseSession? {
        val prefs = context.dataStore.data.first()
        val raw = prefs[KEY_SESSION] ?: return null
        return runCatching { json.decodeFromString<SupabaseSession>(raw) }.getOrNull()
    }

    suspend fun saveSession(session: SupabaseSession?) {
        context.dataStore.edit { prefs ->
            if (session == null) {
                prefs.remove(KEY_SESSION)
            } else {
                prefs[KEY_SESSION] = json.encodeToString(session)
            }
        }
    }

    suspend fun getOrCreateSubmissionId(key: String): String {
        val prefKey = stringPreferencesKey(key)
        val existing = context.dataStore.data.first()[prefKey]
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        context.dataStore.edit { it[prefKey] = created }
        return created
    }

    suspend fun clearSubmissionId(key: String) {
        val prefKey = stringPreferencesKey(key)
        context.dataStore.edit { it.remove(prefKey) }
    }
}
