package com.example.drive

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class DriveSyncedSource(
    val id: String,
    val name: String,
    val mimeType: String,
    val isFolder: Boolean,
    val lastSyncedModifiedTime: String = ""
)

data class DriveSyncConfig(
    val userId: String = "",
    val autoSyncEnabled: Boolean = false,
    val intervalHours: Long = 6L,
    val sources: List<DriveSyncedSource> = emptyList(),
    val lastSyncMillis: Long = 0L,
    val lastSyncStatus: String = "Not synced yet"
)

object DriveSyncPrefs {
    private const val PREF_NAME = "antf_drive_sync_prefs"
    private const val KEY_ACTIVE_UID = "active_uid"
    private const val KEY_CONFIG_PREFIX = "drive_cfg_"
    private const val KEY_FILE_MOD_PREFIX = "file_mod_"

    fun load(context: Context, userId: String): DriveSyncConfig {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_CONFIG_PREFIX$userId", null) ?: return DriveSyncConfig(userId = userId)
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("sources") ?: JSONArray()
            val sources = buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val id = s.optString("id")
                    if (id.isNotBlank()) {
                        add(
                            DriveSyncedSource(
                                id = id,
                                name = s.optString("name", "Drive File"),
                                mimeType = s.optString("mimeType"),
                                isFolder = s.optBoolean("isFolder", false),
                                lastSyncedModifiedTime = s.optString("lastSyncedModifiedTime")
                            )
                        )
                    }
                }
            }
            DriveSyncConfig(
                userId = userId,
                autoSyncEnabled = obj.optBoolean("autoSyncEnabled", false),
                intervalHours = obj.optLong("intervalHours", 6L).coerceIn(1L, 24L),
                sources = sources,
                lastSyncMillis = obj.optLong("lastSyncMillis", 0L),
                lastSyncStatus = obj.optString("lastSyncStatus", "Not synced yet")
            )
        }.getOrElse { DriveSyncConfig(userId = userId) }
    }

    fun save(context: Context, config: DriveSyncConfig) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        config.sources.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("id", src.id)
                    put("name", src.name)
                    put("mimeType", src.mimeType)
                    put("isFolder", src.isFolder)
                    put("lastSyncedModifiedTime", src.lastSyncedModifiedTime)
                }
            )
        }
        val root = JSONObject().apply {
            put("autoSyncEnabled", config.autoSyncEnabled)
            put("intervalHours", config.intervalHours)
            put("sources", arr)
            put("lastSyncMillis", config.lastSyncMillis)
            put("lastSyncStatus", config.lastSyncStatus)
        }
        prefs.edit()
            .putString(KEY_ACTIVE_UID, config.userId)
            .putString("$KEY_CONFIG_PREFIX${config.userId}", root.toString())
            .apply()
    }

    fun getActiveUserId(context: Context): String? =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_ACTIVE_UID, null)

    fun getLastFileModifiedTime(context: Context, userId: String, fileId: String): String? =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("${KEY_FILE_MOD_PREFIX}${userId}_$fileId", null)

    fun setLastFileModifiedTime(context: Context, userId: String, fileId: String, modifiedTime: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("${KEY_FILE_MOD_PREFIX}${userId}_$fileId", modifiedTime)
            .apply()
    }
}
