package com.lin0721.linmusic.core.playlistexternal

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lin0721.linmusic.core.log.AppLogger
import com.lin0721.linmusic.core.platform.PlaylistId
import com.lin0721.linmusic.core.platform.TrackId
import com.lin0721.linmusic.core.platform.UnifiedTrack
import com.lin0721.linmusic.core.platform.toUnified
import com.lin0721.linmusic.core.source.ExternalTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "PlaylistExternalTrackStore"
internal const val PLAYLIST_EXTERNAL_TOMBSTONE_TTL_MS = 30L * 24 * 60 * 60 * 1000

@Serializable
data class PlaylistExternalEntry(val track: ExternalTrack, val addedAt: Long)

@Serializable
data class PlaylistExternalTombstone(
    val playlistId: Long,
    val resolveKey: String,
    val removedAt: Long
)

@Serializable
data class PlaylistExternalSnapshot(
    val entries: Map<Long, List<PlaylistExternalEntry>> = emptyMap(),
    val tombstones: List<PlaylistExternalTombstone> = emptyList(),
    val unifiedEntries: Map<String, List<PlaylistUnifiedEntry>> = emptyMap(),
    val unifiedTombstones: List<PlaylistUnifiedTombstone> = emptyList()
) {
    fun toV1Legacy(): PlaylistExternalSnapshot = PlaylistExternalSnapshot(
        entries = entries,
        tombstones = tombstones
    )
}

@Serializable
data class PlaylistUnifiedEntry(val track: UnifiedTrack, val addedAt: Long)

@Serializable
data class PlaylistUnifiedTombstone(
    val playlistId: PlaylistId,
    val trackKey: String,
    val removedAt: Long
)

@Serializable
data class PlaylistCoverMeta(
    val isAutoCover: Boolean,
    val observedRemoteCover: String = "",
    val remoteTopTrackAt: Long = 0L,
    val isLikedPlaylist: Boolean = false
)

// 跨平台歌单混排本地持久化仓库，同时保持与旧版网易云 Long 键与 LanLink 快照的双向兼容
class PlaylistExternalTrackStore(
    private val dataStore: DataStore<Preferences>,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {

    companion object {
        private val KEY_ENTRIES = stringPreferencesKey("playlist_external_entries")
        private val KEY_TOMBSTONES = stringPreferencesKey("playlist_external_tombstones")
        private val KEY_UNIFIED_ENTRIES = stringPreferencesKey("playlist_unified_entries")
        private val KEY_UNIFIED_TOMBSTONES = stringPreferencesKey("playlist_unified_tombstones")
        // 仅作本机封面判定缓存，刻意不并入 PlaylistExternalSnapshot 避免影响 LanLink 同步
        private val KEY_COVER_META = stringPreferencesKey("playlist_cover_meta")
        private val json = Json { ignoreUnknownKeys = true }
    }

    val all: Flow<Map<Long, List<PlaylistExternalEntry>>> = dataStore.data.map { prefs ->
        decodeEntries(prefs[KEY_ENTRIES])
    }

    val allUnified: Flow<Map<PlaylistId, List<PlaylistUnifiedEntry>>> = dataStore.data.map { prefs ->
        mergeLegacyAndUnifiedEntries(
            legacy = decodeEntries(prefs[KEY_ENTRIES]),
            unified = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
        )
    }.distinctUntilChanged()

    val allCoverMeta: Flow<Map<PlaylistId, PlaylistCoverMeta>> = dataStore.data.map { prefs ->
        decodeCoverMeta(prefs[KEY_COVER_META])
            .entries
            .mapNotNull { (rawKey, meta) ->
                PlaylistId.parseOrNull(rawKey)?.let { it to meta }
            }
            .toMap()
    }.distinctUntilChanged()

    val snapshotFlow: Flow<PlaylistExternalSnapshot> = dataStore.data.map { prefs ->
        val now = nowMs()
        val entries = decodeEntries(prefs[KEY_ENTRIES])
        val tombstones = pruneExpiredTombstones(decodeTombstones(prefs[KEY_TOMBSTONES]), now)
        val unifiedEntries = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
        val unifiedTombstones = pruneExpiredUnifiedTombstones(decodeUnifiedTombstones(prefs[KEY_UNIFIED_TOMBSTONES]), now)
        PlaylistExternalSnapshot(
            entries = entries,
            tombstones = tombstones,
            unifiedEntries = unifiedEntries,
            unifiedTombstones = unifiedTombstones
        )
    }.distinctUntilChanged()

    suspend fun snapshot(): PlaylistExternalSnapshot = snapshotFlow.first()

    fun entriesOf(playlistId: Long): Flow<List<PlaylistExternalEntry>> =
        all.map { it[playlistId].orEmpty() }.distinctUntilChanged()

    fun entriesOf(playlistId: PlaylistId): Flow<List<PlaylistUnifiedEntry>> =
        allUnified.map { it[playlistId].orEmpty() }.distinctUntilChanged()

    suspend fun contains(playlistId: Long, track: ExternalTrack): Boolean =
        all.first()[playlistId].orEmpty().any { it.track.resolveKey == track.resolveKey }

    suspend fun contains(playlistId: PlaylistId, trackId: TrackId): Boolean =
        allUnified.first()[playlistId].orEmpty().any { it.track.id == trackId }

    // 返回实际新增的数量，已在歌单里的按 resolveKey 去重跳过，并清除同名墓碑
    suspend fun add(playlistId: Long, tracks: List<ExternalTrack>, now: Long = nowMs()): Int {
        var added = 0
        dataStore.edit { prefs ->
            val current = decodeEntries(prefs[KEY_ENTRIES])
            val currentList = current[playlistId].orEmpty()
            val updated = prependEntries(currentList, tracks, now)
            added = updated.size - currentList.size
            if (added > 0) {
                prefs[KEY_ENTRIES] = json.encodeToString(current + (playlistId to updated))
                val addedKeys = tracks.mapTo(HashSet()) { it.resolveKey }
                val currentTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
                val updatedTombstones = pruneExpiredTombstones(
                    currentTombstones.filterNot { it.playlistId == playlistId && it.resolveKey in addedKeys },
                    now
                )
                writeTombstonesIfNeeded(prefs, currentTombstones, updatedTombstones)
            }
        }
        return added
    }

    // 向任意平台歌单添加跨平台曲目（支持 UnifiedTrack 与 KugouTrackMeta），按 TrackId.canonical 去重
    suspend fun add(playlistId: PlaylistId, tracks: List<UnifiedTrack>, now: Long = nowMs()): Int {
        if (tracks.isEmpty()) return 0
        var added = 0
        dataStore.edit { prefs ->
            val currentUnified = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
            val currentLegacy = decodeEntries(prefs[KEY_ENTRIES])
            val canonicalKey = playlistId.canonical
            val existingUnified = currentUnified[canonicalKey].orEmpty()
            val neteaseId = playlistId.neteaseIdOrNull()
            val legacyKeys = if (neteaseId != null) {
                currentLegacy[neteaseId].orEmpty().mapTo(HashSet()) { it.track.toUnified().id.canonical }
            } else {
                emptySet()
            }

            val existingKeys = existingUnified.mapTo(HashSet()) { it.track.id.canonical }
            existingKeys.addAll(legacyKeys)

            val fresh = tracks.distinctBy { it.id.canonical }
                .filter { existingKeys.add(it.id.canonical) }
                .map { PlaylistUnifiedEntry(track = it, addedAt = now) }
            added = fresh.size
            if (added > 0) {
                val updatedList = fresh + existingUnified
                prefs[KEY_UNIFIED_ENTRIES] = json.encodeToString(currentUnified + (canonicalKey to updatedList))

                val addedKeys = fresh.mapTo(HashSet()) { it.track.id.canonical }
                val currentUnifiedTombstones = decodeUnifiedTombstones(prefs[KEY_UNIFIED_TOMBSTONES])
                val updatedUnifiedTombstones = pruneExpiredUnifiedTombstones(
                    currentUnifiedTombstones.filterNot {
                        it.playlistId == playlistId && it.trackKey in addedKeys
                    },
                    now
                )
                writeUnifiedTombstonesIfNeeded(prefs, currentUnifiedTombstones, updatedUnifiedTombstones)

                if (neteaseId != null) {
                    val currentLegacyTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
                    val updatedLegacyTombstones = pruneExpiredTombstones(
                        currentLegacyTombstones.filterNot {
                            it.playlistId == neteaseId && it.resolveKey in addedKeys
                        },
                        now
                    )
                    writeTombstonesIfNeeded(prefs, currentLegacyTombstones, updatedLegacyTombstones)
                }
            }
        }
        return added
    }

    // 歌单里外部歌曲以 queueSongId 作为曲目 id 展示，删除也按它定位，并记录墓碑
    suspend fun remove(playlistId: Long, queueSongIds: Set<Long>) {
        if (queueSongIds.isEmpty()) return
        val now = nowMs()
        dataStore.edit { prefs ->
            val current = decodeEntries(prefs[KEY_ENTRIES])
            val entries = current[playlistId] ?: return@edit
            val removedEntries = entries.filter { it.track.queueSongId in queueSongIds }
            if (removedEntries.isEmpty()) return@edit
            val remaining = entries.filterNot { it.track.queueSongId in queueSongIds }
            val updated = if (remaining.isEmpty()) current - playlistId else current + (playlistId to remaining)
            prefs[KEY_ENTRIES] = json.encodeToString(updated)

            val currentTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
            val newTombstones = removedEntries.map {
                PlaylistExternalTombstone(playlistId = playlistId, resolveKey = it.track.resolveKey, removedAt = now)
            }
            val updatedTombstones = mergeTombstones(currentTombstones, newTombstones, now)
            prefs[KEY_TOMBSTONES] = json.encodeToString(updatedTombstones)
        }
    }

    // 从指定跨平台歌单移出本地混排曲目（同步清理可能存在于旧版 Long 存储里的同源条目）
    suspend fun remove(playlistId: PlaylistId, trackIds: Set<TrackId>) {
        if (trackIds.isEmpty()) return
        val now = nowMs()
        dataStore.edit { prefs ->
            val canonicalKey = playlistId.canonical
            val currentUnified = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
            val unifiedList = currentUnified[canonicalKey]
            if (unifiedList != null) {
                val removedUnified = unifiedList.filter { it.track.id in trackIds }
                if (removedUnified.isNotEmpty()) {
                    val remaining = unifiedList.filterNot { it.track.id in trackIds }
                    val updated = if (remaining.isEmpty()) currentUnified - canonicalKey else currentUnified + (canonicalKey to remaining)
                    prefs[KEY_UNIFIED_ENTRIES] = json.encodeToString(updated)

                    val currentTombstones = decodeUnifiedTombstones(prefs[KEY_UNIFIED_TOMBSTONES])
                    val newTombstones = removedUnified.map {
                        PlaylistUnifiedTombstone(playlistId = playlistId, trackKey = it.track.id.canonical, removedAt = now)
                    }
                    val updatedTombstones = pruneExpiredUnifiedTombstones(currentTombstones + newTombstones, now)
                    writeUnifiedTombstonesIfNeeded(prefs, currentTombstones, updatedTombstones)
                }
            }

            val neteaseId = playlistId.neteaseIdOrNull()
            if (neteaseId != null) {
                val currentLegacy = decodeEntries(prefs[KEY_ENTRIES])
                val legacyList = currentLegacy[neteaseId]
                if (legacyList != null) {
                    val removedLegacy = legacyList.filter { it.track.toUnified().id in trackIds }
                    if (removedLegacy.isNotEmpty()) {
                        val remaining = legacyList.filterNot { it.track.toUnified().id in trackIds }
                        val updated = if (remaining.isEmpty()) currentLegacy - neteaseId else currentLegacy + (neteaseId to remaining)
                        prefs[KEY_ENTRIES] = json.encodeToString(updated)

                        val currentTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
                        val newTombstones = removedLegacy.map {
                            PlaylistExternalTombstone(playlistId = neteaseId, resolveKey = it.track.resolveKey, removedAt = now)
                        }
                        prefs[KEY_TOMBSTONES] = json.encodeToString(mergeTombstones(currentTombstones, newTombstones, now))
                    }
                }
            }
        }
    }

    suspend fun saveCoverMeta(playlistId: PlaylistId, meta: PlaylistCoverMeta) {
        val key = playlistId.canonical
        val existing = decodeCoverMeta(dataStore.data.first()[KEY_COVER_META])[key]
        if (existing == meta) return
        dataStore.edit { prefs ->
            val current = decodeCoverMeta(prefs[KEY_COVER_META])
            if (current[key] == meta) return@edit
            prefs[KEY_COVER_META] = json.encodeToString(current + (key to meta))
        }
    }

    suspend fun markCustomCover(playlistId: PlaylistId, coverUrl: String) {
        val key = playlistId.canonical
        val normalized = PlaylistCoverResolver.normalizeCoverIdentity(coverUrl)
        val existingMap = decodeCoverMeta(dataStore.data.first()[KEY_COVER_META])
        val prevExisting = existingMap[key]
        val targetMeta = PlaylistCoverMeta(
            isAutoCover = false,
            observedRemoteCover = normalized,
            remoteTopTrackAt = prevExisting?.remoteTopTrackAt ?: 0L,
            isLikedPlaylist = prevExisting?.isLikedPlaylist ?: false
        )
        if (prevExisting == targetMeta) return
        dataStore.edit { prefs ->
            val current = decodeCoverMeta(prefs[KEY_COVER_META])
            val prev = current[key]
            val updated = PlaylistCoverMeta(
                isAutoCover = false,
                observedRemoteCover = normalized,
                remoteTopTrackAt = prev?.remoteTopTrackAt ?: 0L,
                isLikedPlaylist = prev?.isLikedPlaylist ?: false
            )
            if (prev == updated) return@edit
            prefs[KEY_COVER_META] = json.encodeToString(current + (key to updated))
        }
    }

    suspend fun clearPlaylist(playlistId: Long) {
        val now = nowMs()
        dataStore.edit { prefs ->
            val current = decodeEntries(prefs[KEY_ENTRIES])
            val entries = current[playlistId]
            if (entries != null) {
                prefs[KEY_ENTRIES] = json.encodeToString(current - playlistId)

                val currentTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
                val newTombstones = entries.map {
                    PlaylistExternalTombstone(playlistId = playlistId, resolveKey = it.track.resolveKey, removedAt = now)
                }
                val updatedTombstones = mergeTombstones(currentTombstones, newTombstones, now)
                prefs[KEY_TOMBSTONES] = json.encodeToString(updatedTombstones)
            }
            if (playlistId >= 0L) {
                removeCoverMetaIfPresent(prefs, PlaylistId.netease(playlistId).canonical)
            }
        }
    }

    suspend fun clearPlaylist(playlistId: PlaylistId) {
        val now = nowMs()
        dataStore.edit { prefs ->
            val canonicalKey = playlistId.canonical
            val currentUnified = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
            val unifiedList = currentUnified[canonicalKey]
            if (unifiedList != null) {
                prefs[KEY_UNIFIED_ENTRIES] = json.encodeToString(currentUnified - canonicalKey)
                val currentTombstones = decodeUnifiedTombstones(prefs[KEY_UNIFIED_TOMBSTONES])
                val newTombstones = unifiedList.map {
                    PlaylistUnifiedTombstone(playlistId = playlistId, trackKey = it.track.id.canonical, removedAt = now)
                }
                writeUnifiedTombstonesIfNeeded(
                    prefs,
                    currentTombstones,
                    pruneExpiredUnifiedTombstones(currentTombstones + newTombstones, now)
                )
            }

            val neteaseId = playlistId.neteaseIdOrNull()
            if (neteaseId != null) {
                val currentLegacy = decodeEntries(prefs[KEY_ENTRIES])
                val legacyList = currentLegacy[neteaseId]
                if (legacyList != null) {
                    prefs[KEY_ENTRIES] = json.encodeToString(currentLegacy - neteaseId)
                    val currentTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
                    val newTombstones = legacyList.map {
                        PlaylistExternalTombstone(playlistId = neteaseId, resolveKey = it.track.resolveKey, removedAt = now)
                    }
                    prefs[KEY_TOMBSTONES] = json.encodeToString(mergeTombstones(currentTombstones, newTombstones, now))
                }
            }
            removeCoverMetaIfPresent(prefs, canonicalKey)
        }
    }

    // 与远端快照做 LWW 合并；无有效变化时不写盘并返回 false，避免触发回推死循环
    suspend fun applyMergedRemoteSnapshot(
        remote: PlaylistExternalSnapshot,
        now: Long = nowMs()
    ): Boolean {
        var changed = false
        dataStore.edit { prefs ->
            val localRawEntries = decodeEntries(prefs[KEY_ENTRIES])
            val localRawTombstones = decodeTombstones(prefs[KEY_TOMBSTONES])
            val localRawUnifiedEntries = decodeUnifiedEntries(prefs[KEY_UNIFIED_ENTRIES])
            val localRawUnifiedTombstones = decodeUnifiedTombstones(prefs[KEY_UNIFIED_TOMBSTONES])
            val localNormalized = PlaylistExternalSnapshot(
                entries = localRawEntries,
                tombstones = pruneExpiredTombstones(localRawTombstones, now),
                unifiedEntries = localRawUnifiedEntries,
                unifiedTombstones = pruneExpiredUnifiedTombstones(localRawUnifiedTombstones, now)
            )
            val merged = mergePlaylistExternalSnapshots(localNormalized, remote, now)
            if (hasSameSemanticState(localNormalized, merged)) {
                changed = false
                return@edit
            }
            prefs[KEY_ENTRIES] = json.encodeToString(merged.entries)
            if (merged.tombstones.isEmpty()) {
                prefs.remove(KEY_TOMBSTONES)
            } else {
                prefs[KEY_TOMBSTONES] = json.encodeToString(merged.tombstones)
            }
            if (merged.unifiedEntries.isEmpty()) {
                prefs.remove(KEY_UNIFIED_ENTRIES)
            } else {
                prefs[KEY_UNIFIED_ENTRIES] = json.encodeToString(merged.unifiedEntries)
            }
            if (merged.unifiedTombstones.isEmpty()) {
                prefs.remove(KEY_UNIFIED_TOMBSTONES)
            } else {
                prefs[KEY_UNIFIED_TOMBSTONES] = json.encodeToString(merged.unifiedTombstones)
            }
            changed = true
        }
        return changed
    }

    private fun mergeLegacyAndUnifiedEntries(
        legacy: Map<Long, List<PlaylistExternalEntry>>,
        unified: Map<String, List<PlaylistUnifiedEntry>>
    ): Map<PlaylistId, List<PlaylistUnifiedEntry>> {
        val result = LinkedHashMap<PlaylistId, MutableList<PlaylistUnifiedEntry>>()

        unified.forEach { (rawPlaylistId, entries) ->
            val pid = PlaylistId.parseOrNull(rawPlaylistId) ?: return@forEach
            val bucket = result.getOrPut(pid) { ArrayList() }
            bucket.addAll(entries)
        }

        legacy.forEach { (legacyId, entries) ->
            if (legacyId < 0L) return@forEach
            val pid = PlaylistId.netease(legacyId)
            val bucket = result.getOrPut(pid) { ArrayList() }
            val existingKeys = bucket.mapTo(HashSet()) { it.track.id.canonical }
            entries.forEach { entry ->
                val unifiedTrack = entry.track.toUnified()
                if (existingKeys.add(unifiedTrack.id.canonical)) {
                    bucket.add(PlaylistUnifiedEntry(track = unifiedTrack, addedAt = entry.addedAt))
                }
            }
        }

        return result.mapValues { (_, list) ->
            list.sortedWith(
                compareByDescending<PlaylistUnifiedEntry> { it.addedAt }
                    .thenBy { it.track.id.canonical }
            )
        }
    }

    private fun writeTombstonesIfNeeded(
        prefs: MutablePreferences,
        before: List<PlaylistExternalTombstone>,
        after: List<PlaylistExternalTombstone>
    ) {
        if (before == after) return
        if (after.isEmpty()) {
            prefs.remove(KEY_TOMBSTONES)
        } else {
            prefs[KEY_TOMBSTONES] = json.encodeToString(after)
        }
    }

    private fun writeUnifiedTombstonesIfNeeded(
        prefs: MutablePreferences,
        before: List<PlaylistUnifiedTombstone>,
        after: List<PlaylistUnifiedTombstone>
    ) {
        if (before == after) return
        if (after.isEmpty()) {
            prefs.remove(KEY_UNIFIED_TOMBSTONES)
        } else {
            prefs[KEY_UNIFIED_TOMBSTONES] = json.encodeToString(after)
        }
    }

    private fun decodeEntries(raw: String?): Map<Long, List<PlaylistExternalEntry>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            json.decodeFromString<Map<Long, List<PlaylistExternalEntry>>>(raw)
        } catch (e: Exception) {
            AppLogger.w(TAG, "歌单外部歌曲反序列化失败", e)
            emptyMap()
        }
    }

    private fun decodeTombstones(raw: String?): List<PlaylistExternalTombstone> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<PlaylistExternalTombstone>>(raw)
        } catch (e: Exception) {
            AppLogger.w(TAG, "歌单外部歌曲墓碑反序列化失败", e)
            emptyList()
        }
    }

    private fun decodeUnifiedEntries(raw: String?): Map<String, List<PlaylistUnifiedEntry>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            json.decodeFromString<Map<String, List<PlaylistUnifiedEntry>>>(raw)
        } catch (e: Exception) {
            AppLogger.w(TAG, "跨平台歌单混排歌曲反序列化失败", e)
            emptyMap()
        }
    }

    private fun decodeUnifiedTombstones(raw: String?): List<PlaylistUnifiedTombstone> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<PlaylistUnifiedTombstone>>(raw)
        } catch (e: Exception) {
            AppLogger.w(TAG, "跨平台歌单混排墓碑反序列化失败", e)
            emptyList()
        }
    }

    private fun decodeCoverMeta(raw: String?): Map<String, PlaylistCoverMeta> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            json.decodeFromString<Map<String, PlaylistCoverMeta>>(raw)
        } catch (e: Exception) {
            AppLogger.w(TAG, "歌单封面元数据反序列化失败", e)
            emptyMap()
        }
    }

    private fun removeCoverMetaIfPresent(prefs: MutablePreferences, canonicalKey: String) {
        val current = decodeCoverMeta(prefs[KEY_COVER_META])
        if (canonicalKey !in current) return
        val updated = current - canonicalKey
        if (updated.isEmpty()) {
            prefs.remove(KEY_COVER_META)
        } else {
            prefs[KEY_COVER_META] = json.encodeToString(updated)
        }
    }
}

private fun pruneExpiredUnifiedTombstones(
    tombstones: List<PlaylistUnifiedTombstone>,
    now: Long
): List<PlaylistUnifiedTombstone> {
    if (tombstones.isEmpty()) return emptyList()
    val deduped = HashMap<Pair<PlaylistId, String>, PlaylistUnifiedTombstone>()
    for (tombstone in tombstones) {
        if (now - tombstone.removedAt > PLAYLIST_EXTERNAL_TOMBSTONE_TTL_MS) continue
        val key = tombstone.playlistId to tombstone.trackKey
        val existing = deduped[key]
        if (existing == null || tombstone.removedAt > existing.removedAt) {
            deduped[key] = tombstone
        }
    }
    return deduped.values.sortedWith(
        compareBy<PlaylistUnifiedTombstone> { it.playlistId.canonical }.thenBy { it.trackKey }
    )
}

internal fun prependEntries(
    current: List<PlaylistExternalEntry>,
    tracks: List<ExternalTrack>,
    now: Long
): List<PlaylistExternalEntry> {
    val existing = current.mapTo(HashSet()) { it.track.resolveKey }
    val fresh = tracks.distinctBy { it.resolveKey }
        .filter { existing.add(it.resolveKey) }
        .map { PlaylistExternalEntry(it, now) }
    return fresh + current
}

// 按 (playlistId, resolveKey) 对双端条目与有效墓碑做 LWW 合并
fun mergePlaylistExternalSnapshots(
    local: PlaylistExternalSnapshot,
    remote: PlaylistExternalSnapshot,
    now: Long
): PlaylistExternalSnapshot {
    val tombstoneByKey = HashMap<Pair<Long, String>, PlaylistExternalTombstone>()
    for (tombstone in local.tombstones + remote.tombstones) {
        if (now - tombstone.removedAt > PLAYLIST_EXTERNAL_TOMBSTONE_TTL_MS) continue
        val key = tombstone.playlistId to tombstone.resolveKey
        val existing = tombstoneByKey[key]
        if (existing == null || tombstone.removedAt > existing.removedAt) {
            tombstoneByKey[key] = tombstone
        }
    }

    val entryByKey = HashMap<Pair<Long, String>, PlaylistExternalEntry>()
    for ((playlistId, entries) in local.entries) {
        for (entry in entries) {
            val key = playlistId to entry.track.resolveKey
            val existing = entryByKey[key]
            if (existing == null || entry.addedAt > existing.addedAt) {
                entryByKey[key] = entry
            }
        }
    }
    for ((playlistId, entries) in remote.entries) {
        for (entry in entries) {
            val key = playlistId to entry.track.resolveKey
            val existing = entryByKey[key]
            if (existing == null || entry.addedAt > existing.addedAt) {
                entryByKey[key] = entry
            }
        }
    }

    val mergedEntries = LinkedHashMap<Long, MutableList<PlaylistExternalEntry>>()
    val activeTombstones = ArrayList<PlaylistExternalTombstone>()

    for ((key, entry) in entryByKey) {
        val tombstone = tombstoneByKey[key]
        // 同一时刻或更晚删除胜出，否则新增/重新加入胜出并清掉旧墓碑
        if (tombstone != null && tombstone.removedAt >= entry.addedAt) {
            activeTombstones.add(tombstone)
        } else {
            mergedEntries.getOrPut(key.first) { ArrayList() }.add(entry)
        }
    }
    for ((key, tombstone) in tombstoneByKey) {
        if (key !in entryByKey) {
            activeTombstones.add(tombstone)
        }
    }

    val sortedEntries = mergedEntries.entries
        .sortedBy { it.key }
        .associate { (playlistId, list) ->
            playlistId to list.sortedWith(
                compareByDescending<PlaylistExternalEntry> { it.addedAt }
                    .thenBy { it.track.resolveKey }
            )
        }
    val sortedTombstones = activeTombstones.sortedWith(
        compareBy<PlaylistExternalTombstone> { it.playlistId }.thenBy { it.resolveKey }
    )
    val mergedUnifiedTombstones = pruneExpiredUnifiedTombstones(local.unifiedTombstones + remote.unifiedTombstones, now)
    val mergedUnifiedEntries = mergeUnifiedEntriesMap(local.unifiedEntries, remote.unifiedEntries, mergedUnifiedTombstones, now)
    return PlaylistExternalSnapshot(
        entries = sortedEntries,
        tombstones = sortedTombstones,
        unifiedEntries = mergedUnifiedEntries,
        unifiedTombstones = mergedUnifiedTombstones
    )
}

private fun mergeUnifiedEntriesMap(
    local: Map<String, List<PlaylistUnifiedEntry>>,
    remote: Map<String, List<PlaylistUnifiedEntry>>,
    activeTombstones: List<PlaylistUnifiedTombstone>,
    now: Long
): Map<String, List<PlaylistUnifiedEntry>> {
    val tombstoneByKey = activeTombstones.associateBy { it.playlistId.canonical to it.trackKey }
    val entryByKey = HashMap<Pair<String, String>, PlaylistUnifiedEntry>()
    for (source in listOf(local, remote)) {
        for ((playlistId, entries) in source) {
            for (entry in entries) {
                val key = playlistId to entry.track.id.canonical
                val existing = entryByKey[key]
                if (existing == null || entry.addedAt > existing.addedAt) {
                    entryByKey[key] = entry
                }
            }
        }
    }
    val merged = LinkedHashMap<String, MutableList<PlaylistUnifiedEntry>>()
    for ((key, entry) in entryByKey) {
        val tombstone = tombstoneByKey[key]
        if (tombstone != null && tombstone.removedAt >= entry.addedAt) continue
        merged.getOrPut(key.first) { mutableListOf() }.add(entry)
    }
    for (list in merged.values) {
        list.sortByDescending { it.addedAt }
    }
    return merged
}

private fun pruneExpiredTombstones(
    tombstones: List<PlaylistExternalTombstone>,
    now: Long
): List<PlaylistExternalTombstone> {
    if (tombstones.isEmpty()) return emptyList()
    val deduped = HashMap<Pair<Long, String>, PlaylistExternalTombstone>()
    for (tombstone in tombstones) {
        if (now - tombstone.removedAt > PLAYLIST_EXTERNAL_TOMBSTONE_TTL_MS) continue
        val key = tombstone.playlistId to tombstone.resolveKey
        val existing = deduped[key]
        if (existing == null || tombstone.removedAt > existing.removedAt) {
            deduped[key] = tombstone
        }
    }
    return deduped.values.sortedWith(
        compareBy<PlaylistExternalTombstone> { it.playlistId }.thenBy { it.resolveKey }
    )
}

private fun mergeTombstones(
    existing: List<PlaylistExternalTombstone>,
    added: List<PlaylistExternalTombstone>,
    now: Long
): List<PlaylistExternalTombstone> = pruneExpiredTombstones(existing + added, now)

private fun hasSameSemanticState(
    a: PlaylistExternalSnapshot,
    b: PlaylistExternalSnapshot
): Boolean {
    val aEntries = a.entries.filterValues { it.isNotEmpty() }
    val bEntries = b.entries.filterValues { it.isNotEmpty() }
    if (aEntries.keys != bEntries.keys) return false
    for (playlistId in aEntries.keys) {
        val left = aEntries[playlistId].orEmpty().associateBy { it.track.resolveKey }
        val right = bEntries[playlistId].orEmpty().associateBy { it.track.resolveKey }
        if (left != right) return false
    }
    if (a.tombstones.toSet() != b.tombstones.toSet()) return false
    val aUnified = a.unifiedEntries.filterValues { it.isNotEmpty() }
    val bUnified = b.unifiedEntries.filterValues { it.isNotEmpty() }
    if (aUnified.keys != bUnified.keys) return false
    for (playlistId in aUnified.keys) {
        val left = aUnified[playlistId].orEmpty().associateBy { it.track.id.canonical }
        val right = bUnified[playlistId].orEmpty().associateBy { it.track.id.canonical }
        if (left != right) return false
    }
    return a.unifiedTombstones.toSet() == b.unifiedTombstones.toSet()
}
