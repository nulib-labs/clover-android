package nulAcademicInnovations.clover_android.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import nulAcademicInnovations.clover_android.data.DEFAULT_MANIFEST_URL
import nulAcademicInnovations.clover_android.data.FavoriteManifest
import nulAcademicInnovations.clover_android.data.FavoriteManifestStore
import nulAcademicInnovations.clover_android.data.IIIFRepository
import nulAcademicInnovations.clover_android.data.ViewerSettingsState
import nulAcademicInnovations.clover_android.data.ViewerSettingsStore

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val favoriteStore = FavoriteManifestStore(application)
    private val settingsStore = ViewerSettingsStore(application)

    val repository = IIIFRepository()

    var manifestUrl by mutableStateOf(DEFAULT_MANIFEST_URL)
        private set

    var favorites by mutableStateOf(favoriteStore.load())
        private set

    var settings by mutableStateOf(settingsStore.load())
        private set

    fun selectManifest(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotEmpty()) {
            manifestUrl = trimmed
        }
    }

    fun isFavorite(url: String): Boolean {
        val normalized = url.trim()
        return favorites.any { it.id == normalized }
    }

    fun toggleFavorite(url: String, title: String) {
        val normalized = url.trim()
        if (normalized.isEmpty()) return

        val existingIndex = favorites.indexOfFirst { it.id == normalized }
        val updated = favorites.toMutableList()
        if (existingIndex >= 0) {
            updated.removeAt(existingIndex)
        } else {
            val resolvedTitle = title.trim().ifBlank { "Untitled Manifest" }
            updated.add(
                0,
                FavoriteManifest(
                    id = normalized,
                    title = resolvedTitle,
                    url = normalized,
                    dateAddedMillis = System.currentTimeMillis(),
                )
            )
        }

        favorites = updated
        favoriteStore.save(updated)
    }

    fun removeFavorite(url: String) {
        val normalized = url.trim()
        val updated = favorites.filterNot { it.id == normalized }
        favorites = updated
        favoriteStore.save(updated)
    }

    fun updateSettings(transform: (ViewerSettingsState) -> ViewerSettingsState) {
        val updated = transform(settings)
        settings = updated
        settingsStore.save(updated)
    }
}
