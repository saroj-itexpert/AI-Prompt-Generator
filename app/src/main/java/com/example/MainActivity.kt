package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PromptDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.PromptRepository
import com.example.ui.PromptForgeApp
import com.example.ui.state.PromptForgeViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = PromptDatabase.getInstance(applicationContext)
    val preferencesStore = UserPreferencesStore(applicationContext)
    val repository =
      PromptRepository(
        promptDao = database.promptDao(),
        preferencesStore = preferencesStore,
      )

    setContent {
      val viewModel: PromptForgeViewModel =
        viewModel(factory = PromptForgeViewModel.Factory(repository, preferencesStore))
      PromptForgeApp(viewModel = viewModel)
    }
  }
}
