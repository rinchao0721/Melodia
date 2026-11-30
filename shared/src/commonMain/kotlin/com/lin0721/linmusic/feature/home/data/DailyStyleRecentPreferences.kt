package com.lin0721.linmusic.feature.home.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lin0721.linmusic.core.auth.UserPreferences
import com.lin0721.linmusic.core.log.AppLogger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "DailyStyleRecentPrefs"
const val MAX_RECENT_STYLES = 3

@Serializable
data class RecentStyleRecord(
    val categoryId: Long,
    val tagId: Long,
    val tagName: String,
    val categoryName: String = ""
)

// 最近使用日推风格持久化，按网易账号 UID 隔离；去重、置顶、最多保留 3 个
class DailyStyleRecentPreferences(
    private val dataStore: DataStore<Preferences>? = null,
    private val userPreferences: UserPreferences? = null
) {
    private val memoryFallback = MutableStateFlow<Map<Long?, List<RecentStyleRecord>>>(emptyMap())

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        private fun keyFor(uid: Long?) =
            stringPreferencesKey(if (uid != null) "daily_style_recent_$uid" else "daily_style_recent_anon")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val recentStyles: Flow<List<RecentStyleRecord>> = if (dataStore == null) {
        if (userPreferences == null) {
            memoryFallback.map { it[null].orEmpty() }
        } else {
            userPreferences.activeUid
                .distinctUntilChanged()
                .flatMapLatest { uid -> memoryFallback.map { it[uid].orEmpty() } }
        }
    } else if (userPreferences == null) {
        dataStore.data.map { prefs -> decode(prefs[keyFor(null)]) }
    } else {
        userPreferences.activeUid
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                flow {
                    val key = keyFor(uid)
                    emitAll(dataStore.data.map { prefs -> decode(prefs[key]) })
                }
            }
    }

    suspend fun recordStyle(categoryId: Long, tagId: Long, tagName: String, categoryName: String = "") {
        if (categoryId <= 0L || tagId <= 0L || tagName.isBlank()) return
        val uid = userPreferences?.activeUid?.first()
        val item = RecentStyleRecord(
            categoryId = categoryId,
            tagId = tagId,
            tagName = tagName,
            categoryName = categoryName
        )
        if (dataStore == null) {
            memoryFallback.update { map ->
                val current = map[uid].orEmpty()
                map + (uid to mergeRecent(current, item))
            }
            return
        }
        dataStore.edit { prefs ->
            val key = keyFor(uid)
            val current = decode(prefs[key])
            prefs[key] = json.encodeToString(mergeRecent(current, item))
        }
    }

    private fun mergeRecent(current: List<RecentStyleRecord>, incoming: RecentStyleRecord): List<RecentStyleRecord> =
        (listOf(incoming) + current.filterNot { it.categoryId == incoming.categoryId && it.tagId == incoming.tagId })
            .take(MAX_RECENT_STYLES)

    private fun decode(raw: String?): List<RecentStyleRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<RecentStyleRecord>>(raw).take(MAX_RECENT_STYLES)
        } catch (e: Exception) {
            AppLogger.w(TAG, "解析最近使用风格记录失败", e)
            emptyList()
        }
    }
}
