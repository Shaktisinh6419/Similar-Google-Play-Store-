package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppEntity
import com.example.data.AppRepository
import com.example.data.ReviewEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppStoreViewModel(application: Application) : AndroidViewModel(application) {

    private val appDao = AppDatabase.getDatabase(application).appDao()
    private val repository = AppRepository(appDao)

    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All") // "All", "GAMES", "MUSIC", "PRODUCTIVITY", "UTILITIES", "CREATIVITY"

    // Active downloading apps: mapping packageName -> progress (0.0 to 1.0)
    val activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())

    init {
        viewModelScope.launch {
            // Seed the database with mock apps if they do not exist
            repository.prepopulateIfEmpty()
        }
    }

    // List of all apps combined with search & category filters
    val filteredApps: StateFlow<List<AppEntity>> = combine(
        repository.allApps,
        searchQuery,
        selectedCategory
    ) { apps, query, category ->
        apps.filter { app ->
            val matchesQuery = app.name.contains(query, ignoreCase = true) ||
                    app.developer.contains(query, ignoreCase = true) ||
                    app.description.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || app.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val featuredApps: StateFlow<List<AppEntity>> = repository.featuredApps.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun getReviewsForApp(packageName: String): StateFlow<List<ReviewEntity>> {
        val flow = repository.getReviewsForApp(packageName)
        return flow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun getAppByPackage(packageName: String): StateFlow<AppEntity?> {
        val flow = repository.getAppByPackage(packageName)
        return flow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    fun startInstall(packageName: String) {
        if (activeDownloads.value.containsKey(packageName)) return

        viewModelScope.launch {
            // Initialize progress at 0.0
            activeDownloads.value = activeDownloads.value + (packageName to 0.01f)
            repository.updateInstallState(packageName, isInstalled = false, progress = 0.01f)

            // Simulate progress ticks
            val totalTicks = 30
            val delayMs = 100L
            for (tick in 1..totalTicks) {
                delay(delayMs)
                val progress = tick.toFloat() / totalTicks
                activeDownloads.value = activeDownloads.value + (packageName to progress)
                repository.updateInstallState(packageName, isInstalled = false, progress = progress)
            }

            // Mark as installed
            activeDownloads.value = activeDownloads.value - packageName
            repository.updateInstallState(packageName, isInstalled = true, progress = 1.0f)
        }
    }

    fun uninstallApp(packageName: String) {
        viewModelScope.launch {
            activeDownloads.value = activeDownloads.value - packageName
            repository.updateInstallState(packageName, isInstalled = false, progress = 0f)
        }
    }

    fun postReview(packageName: String, userName: String, rating: Int, comment: String) {
        viewModelScope.launch {
            val colors = listOf("#FF5722", "#4285F4", "#34A853", "#FBBC05", "#9C27B0", "#E040FB", "#00E5FF")
            val randomColor = colors.random()
            val newReview = ReviewEntity(
                appPackageName = packageName,
                userName = userName.ifBlank { "Anonymous Critic" },
                rating = rating.coerceIn(1, 5),
                comment = comment.ifBlank { "Great app!" },
                avatarColorHex = randomColor
            )
            repository.insertReview(newReview)

            // Adjust overall app rating slightly for high realism
            val appFlow = repository.getAppByPackage(packageName)
            appFlow.firstOrNull()?.let { app ->
                if (app != null) {
                    val newCount = app.ratingCount + 1
                    val newRating = ((app.rating * app.ratingCount) + rating) / newCount
                    val updatedApp = app.copy(
                        rating = String.format("%.1f", newRating).toFloatOrNull() ?: 4.5f,
                        ratingCount = newCount
                    )
                    repository.insertApp(updatedApp)
                }
            }
        }
    }
}
