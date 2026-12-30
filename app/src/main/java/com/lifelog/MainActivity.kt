package com.lifelog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.lifelog.ui.navigation.LifeLogApp
import com.lifelog.ui.theme.LifeLogTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifelog.data.AppDatabase
import com.lifelog.data.CloudSyncRepository
import com.lifelog.data.EntryRepository
import com.lifelog.ui.viewmodel.EntryViewModel
import com.lifelog.ui.viewmodel.EntryViewModelFactory

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lifelog.data.SettingsRepository
import com.lifelog.data.ThemePreference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Database and Repository
        val database = AppDatabase.getDatabase(this)
        val repository = EntryRepository(database.entryDao(), CloudSyncRepository())
        val settingsRepository = SettingsRepository(this)
        
        setContent {
            val themePreference by settingsRepository.themePreferenceFlow.collectAsState(initial = ThemePreference.SYSTEM)
            val isDarkTheme = when (themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            LifeLogTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: EntryViewModel = viewModel(
                        factory = EntryViewModelFactory(repository)
                    )
                    LifeLogApp(viewModel = viewModel, settingsRepository = settingsRepository)
                }
            }
        }
    }
}
