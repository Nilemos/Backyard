package com.example.backyard.data.recommendation.feedback

import android.content.Context
import androidx.core.content.edit
import com.example.backyard.data.recommendation.local.RecommendationDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LegacyFavoritesMigrator @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: RecommendationDao,
) {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun ensureMigrated() {
        if (preferences.getBoolean(KEY_MIGRATED, false)) return
        mutex.withLock {
            if (preferences.getBoolean(KEY_MIGRATED, false)) return@withLock
            val legacyIds = preferences
                .getStringSet(KEY_FAVORITE_IDS, emptySet())
                .orEmpty()
                .mapNotNull { value -> value.toLongOrNull() }
            val now = System.currentTimeMillis()
            legacyIds.forEach { trackId ->
                dao.setLiked(trackId = trackId, liked = true, updatedAt = now)
            }
            preferences.edit {
                remove(KEY_FAVORITE_IDS)
                putBoolean(KEY_MIGRATED, true)
            }
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "backyard_favorites"
        const val KEY_FAVORITE_IDS = "favorite_ids"
        const val KEY_MIGRATED = "favorites_migrated_to_room_v1"
    }
}
