package com.sos.studentonstudy.data.repository

import android.util.Log
import com.sos.studentonstudy.data.local.HelpHistoryEntity
import com.sos.studentonstudy.data.local.HelperDao
import com.sos.studentonstudy.data.local.HelperEntity
import com.sos.studentonstudy.data.remote.HelperProfileDto
import com.sos.studentonstudy.data.remote.HelperStatsDto
import com.sos.studentonstudy.data.remote.ReviewDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow

/** Helpers shown in Explore → Helper and on helper profiles. */
interface HelperRepository {
    val helpers: Flow<List<HelperEntity>>
    fun helper(id: Long): Flow<HelperEntity?>
    fun recentHelps(helperId: Long): Flow<List<HelpHistoryEntity>>

    /** Pulls helpers from the server into the local cache. Returns false on failure; a no-op offline. */
    suspend fun refresh(): Boolean = true
}

/**
 * With a [remote] Supabase client, helpers are the `profiles` rows with `is_helper = true`; their
 * numbers come from `helper_stats` and "Recent Helps" from `reviews`. Room is the cache the screens observe.
 * Without one, the seeded local helpers are used.
 */
class HelperRepositoryImpl(
    private val helperDao: HelperDao,
    private val remote: SupabaseClient? = null
) : HelperRepository {
    private val online = remote != null

    override val helpers: Flow<List<HelperEntity>> = helperDao.observeAll(online)

    override fun helper(id: Long): Flow<HelperEntity?> = helperDao.observe(id)

    override fun recentHelps(helperId: Long): Flow<List<HelpHistoryEntity>> = helperDao.observeHistory(helperId)

    override suspend fun refresh(): Boolean {
        val client = remote ?: return true
        client.auth.awaitInitialization()
        val myId = client.auth.currentUserOrNull()?.id ?: return false
        return runCatching {
            val profiles = client.from("profiles").select {
                filter { eq("is_helper", true) }
            }.decodeList<HelperProfileDto>().filter { it.id != myId }
            val stats = client.from("helper_stats").select().decodeList<HelperStatsDto>().associateBy { it.helperId }
            val reviews = client.from("reviews").select {
                order("created_at", Order.DESCENDING)
                limit(REVIEW_LIMIT)
            }.decodeList<ReviewDto>().groupBy { it.helperId }

            val now = System.currentTimeMillis()
            for (profile in profiles) {
                val stat = stats[profile.id]
                val existing = helperDao.findByRemoteId(profile.id)
                val entity = HelperEntity(
                    id = existing?.id ?: 0,
                    name = profile.name.ifBlank { "Helper" },
                    rating = stat?.rating ?: 0.0,
                    helps = (stat?.helps ?: 0).toInt(),
                    requests = (stat?.requests ?: 0).toInt(),
                    reviews = (stat?.reviews ?: 0).toInt(),
                    education = listOf(profile.major, profile.university).filter { it.isNotBlank() }.joinToString(", "),
                    skills = profile.skills.joinToString(","),
                    linkedinUrl = profile.linkedinUrl,
                    online = now - profile.lastSeenAt.toEpochMilliseconds() < ONLINE_WINDOW_MILLIS,
                    portfolio = profile.portfolio,
                    remoteId = profile.id
                )
                val localId = if (existing == null) helperDao.insert(entity) else { helperDao.update(entity); existing.id }
                helperDao.clearHistory(localId)
                reviews[profile.id].orEmpty().take(HISTORY_PER_HELPER).forEach { review ->
                    helperDao.insertHistory(
                        HelpHistoryEntity(
                            helperId = localId,
                            title = review.title.ifBlank { "Completed help" },
                            stars = review.stars,
                            tags = review.tags.joinToString(","),
                            completedAt = review.createdAt.toEpochMilliseconds()
                        )
                    )
                }
            }
            // Someone who stopped helping (or a chat-only contact) stays cached for their chats but leaves the list.
            val keep = profiles.map { it.id }.toSet()
            helperDao.allRemote().filter { it.listed && it.remoteId !in keep }.forEach { helperDao.unlist(it.id) }
        }.onFailure { Log.w(TAG, "Helper refresh failed", it) }.isSuccess
    }

    private companion object {
        const val TAG = "HelperRepository"
        const val ONLINE_WINDOW_MILLIS = 10 * 60 * 1000L
        const val REVIEW_LIMIT = 500L
        const val HISTORY_PER_HELPER = 20
    }
}
