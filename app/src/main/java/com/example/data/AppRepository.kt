package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow

class AppRepository(private val appDao: AppDao) {

    val allApps: Flow<List<AppEntity>> = appDao.getAllApps()
    val featuredApps: Flow<List<AppEntity>> = appDao.getFeaturedApps()

    fun getAppsByCategory(category: String): Flow<List<AppEntity>> {
        return appDao.getAppsByCategory(category)
    }

    fun getAppByPackage(packageName: String): Flow<AppEntity?> {
        return appDao.getAppByPackage(packageName)
    }

    fun getReviewsForApp(packageName: String): Flow<List<ReviewEntity>> {
        return appDao.getReviewsForApp(packageName)
    }

    suspend fun insertApp(app: AppEntity) {
        appDao.insertApp(app)
    }

    suspend fun updateInstallState(packageName: String, isInstalled: Boolean, progress: Float) {
        appDao.updateInstallState(packageName, isInstalled, progress)
    }

    suspend fun insertReview(review: ReviewEntity) {
        appDao.insertReview(review)
    }

    suspend fun prepopulateIfEmpty() {
        if (appDao.getAppsCount() == 0) {
            val apps = listOf(
                AppEntity(
                    packageName = "com.mini.pixelrunner",
                    name = "Retro Pixel Runner",
                    developer = "8Bit Retro Games",
                    category = "GAMES",
                    rating = 4.8f,
                    ratingCount = 14200,
                    sizeMb = 4.2f,
                    downloads = "500K+",
                    description = "Dash and jump in this high-energy retro pixel runner!",
                    longDescription = "Retro Pixel Runner takes you back to the golden era of 8-bit arcade gaming. Guide our pixelated hero through challenging obstacle courses, spike pits, and unpredictable platforms. Featuring high-fidelity 8-bit synthetic soundtracks, responsive one-touch controls, and an addictive high-score chase. Can you master the timing and beat the developer's high score?",
                    isFeatured = true,
                    price = 0.0,
                    accentColorHex = "#FF5722",
                    secondaryColorHex = "#FFC107",
                    miniAppType = "RUNNER"
                ),
                AppEntity(
                    packageName = "com.mini.synthwave",
                    name = "Zen SynthWave",
                    developer = "Cyberpunk Audio Lab",
                    category = "MUSIC",
                    rating = 4.7f,
                    ratingCount = 8900,
                    sizeMb = 12.8f,
                    downloads = "100K+",
                    description = "Interactive cyberpunk synthwave radio & retro visualizer.",
                    longDescription = "Escape into a gorgeous neon twilight with Zen SynthWave. This isn't just a static player; it's a living audio synthesizer and procedural soundwave generator. Customize oscillator frequencies, play custom synth patterns, and watch beautiful retro-futuristic canvases pulse in real-time synchronicity to your audio. The ultimate companion for coding, relaxing, or driving through neon highways.",
                    isFeatured = true,
                    price = 0.0,
                    accentColorHex = "#E040FB",
                    secondaryColorHex = "#00E5FF",
                    miniAppType = "SYNTH"
                ),
                AppEntity(
                    packageName = "com.mini.taskflow",
                    name = "Taskflow Kanban",
                    developer = "Focus productivity",
                    category = "PRODUCTIVITY",
                    rating = 4.6f,
                    ratingCount = 21000,
                    sizeMb = 5.6f,
                    downloads = "1M+",
                    description = "Boost focus with modern Kanban columns and local sync.",
                    longDescription = "Taskflow Kanban reimagines daily planning with a streamlined, ultra-tactile card column layout. Drag, drop, add, and check off tasks with instant haptic visual response. Easily categorize your workload into To-Do, In Progress, and Completed states. Perfect for solo developers, students, or anyone looking to regain focus and crush their daily goals without any external trackers.",
                    isFeatured = false,
                    price = 0.0,
                    accentColorHex = "#2196F3",
                    secondaryColorHex = "#4CAF50",
                    miniAppType = "KANBAN"
                ),
                AppEntity(
                    packageName = "com.mini.securevault",
                    name = "SecureVault Pass",
                    developer = "Shield Cryptography",
                    category = "UTILITIES",
                    rating = 4.9f,
                    ratingCount = 35400,
                    sizeMb = 3.1f,
                    downloads = "2M+",
                    description = "Generate, verify, and store secure encrypted passwords.",
                    longDescription = "Keep your online identities bulletproof with SecureVault Pass. Our cryptographic generator creates military-grade, fully customized secure passwords using customizable combinations of entropy. Includes an interactive live Password Strength Analyzer that grades complexity under security standards, and local secure storage so you can easily reference generated credentials safely on-device.",
                    isFeatured = false,
                    price = 0.0,
                    accentColorHex = "#00E676",
                    secondaryColorHex = "#3F51B5",
                    miniAppType = "VAULT"
                ),
                AppEntity(
                    packageName = "com.mini.pixelart",
                    name = "Pixel Canvas",
                    developer = "Creative Pixel Lab",
                    category = "CREATIVITY",
                    rating = 4.5f,
                    ratingCount = 5400,
                    sizeMb = 6.7f,
                    downloads = "50K+",
                    description = "Draw retro pixel art with beautiful grid colors.",
                    longDescription = "Unleash your inner artist with Pixel Canvas. Draw retro pixel art on a dynamic 16x16 grid with custom color palettes, quick fill tools, custom grid lines, and smooth export controls. Fun and incredibly relaxing, it's designed to give you a quick creative outlet anywhere you go.",
                    isFeatured = true,
                    price = 1.99,
                    accentColorHex = "#9C27B0",
                    secondaryColorHex = "#FFEB3B",
                    miniAppType = "ART"
                )
            )
            appDao.insertApps(apps)

            // Insert initial reviews
            val reviews = listOf(
                ReviewEntity(
                    appPackageName = "com.mini.pixelrunner",
                    userName = "RetroGamer99",
                    rating = 5,
                    comment = "This is so addictive! My highest score is 450. The jump animation and timing is spot on!",
                    avatarColorHex = "#FF5722"
                ),
                ReviewEntity(
                    appPackageName = "com.mini.pixelrunner",
                    userName = "SpeedySonia",
                    rating = 4,
                    comment = "Reminds me of classic arcade games. Fun, lightweight, and super responsive controls.",
                    avatarColorHex = "#3F51B5"
                ),
                ReviewEntity(
                    appPackageName = "com.mini.synthwave",
                    userName = "NeonDriver",
                    rating = 5,
                    comment = "Absolutely incredible atmosphere. The retro grid visualizer bouncing to the synthesizer beats is mesmerizing.",
                    avatarColorHex = "#E040FB"
                ),
                ReviewEntity(
                    appPackageName = "com.mini.synthwave",
                    userName = "CodeMaster",
                    rating = 5,
                    comment = "The custom synthesizer is brilliant. I leave this running in the background while I code. Best focus music ever!",
                    avatarColorHex = "#00E5FF"
                ),
                ReviewEntity(
                    appPackageName = "com.mini.taskflow",
                    userName = "DevAlex",
                    rating = 5,
                    comment = "This replaced my complicated project trackers. Simple, offline-first, and highly satisfying tactile layout.",
                    avatarColorHex = "#4CAF50"
                ),
                ReviewEntity(
                    appPackageName = "com.mini.securevault",
                    userName = "CyberShield",
                    rating = 5,
                    comment = "The password complexity analyzer is extremely helpful. High-quality UI and very useful utility.",
                    avatarColorHex = "#607D8B"
                )
            )
            for (review in reviews) {
                appDao.insertReview(review)
            }
        }
    }
}
