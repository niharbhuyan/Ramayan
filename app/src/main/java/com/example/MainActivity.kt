package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobManager
import com.example.data.RamayanContentRepository
import com.example.data.db.RamayanDatabase
import com.example.ui.RamayanApp
import com.example.ui.RamayanViewModel

/**
 * Main Jetpack Compose entry point for the Ramayan app.
 *
 * Initializes Firebase App Check and Google AdMob, wires the local Room-backed
 * [RamayanContentRepository] (storing all 7 Kandas, 42 episodes,
 * localized scripts, and storyboard scenes across all 22 scheduled
 * Indian languages and English), and hosts [RamayanApp].
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before creating UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        // Initialize Google Mobile Ads SDK cleanly
        AdMobManager.initialize(this)

        enableEdgeToEdge()

        val database = RamayanDatabase.getInstance(applicationContext)
        val repository = RamayanContentRepository(database)

        setContent {
            val viewModel: RamayanViewModel = viewModel(
                factory = RamayanViewModel.Factory(application, repository)
            )
            RamayanApp(viewModel = viewModel)
        }
    }
}
