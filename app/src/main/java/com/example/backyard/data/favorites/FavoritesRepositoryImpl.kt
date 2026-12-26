package com.example.backyard.data.favorites

import android.content.Context
import androidx.core.content.edit
import com.example.backyard.domain.repository.FavoritesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : FavoritesRepository {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _favoriteIds = MutableStateFlow(readFavoriteIds())
    override val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    override fun toggleFavorite(trackId: Long) {
        val updated = _favoriteIds.value.toMutableSet()
        if (!updated.remove(trackId)) {
            updated.add(trackId)
        }
        preferences.edit {
            putStringSet(KEY_FAVORITE_IDS, updated.map { id -> id.toString() }.toSet())
        }
        _favoriteIds.value = updated
    }

    private fun readFavoriteIds(): Set<Long> =
        preferences.getStringSet(KEY_FAVORITE_IDS, emptySet())
            .orEmpty()
            .mapNotNull { value -> value.toLongOrNull() }
            .toSet()

    private companion object {
        const val PREFERENCES_NAME = "backyard_favorites"
        const val KEY_FAVORITE_IDS = "favorite_ids"
    }
}
