package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.AppThemeMode
import com.example.ui.navigation.PdflyApp
import com.example.ui.state.PdflyViewModel
import com.example.ui.theme.PdflyTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PdflyViewModel by viewModels {
        PdflyViewModel.factory((application as PdflyApplication).container.repository)
    }

    private var incomingPdfUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingPdfUri = extractPdfUri(intent)

        setContent {
            val prefs by viewModel.preferences.collectAsState()
            val darkTheme = when (prefs.appThemeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            PdflyTheme(darkTheme = darkTheme) {
                PdflyApp(
                    viewModel = viewModel,
                    incomingPdfUri = incomingPdfUri,
                    onConsumeIncomingUri = { incomingPdfUri = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractPdfUri(intent)?.let { incomingPdfUri = it }
    }

    private fun extractPdfUri(intent: Intent?): Uri? {
        return if (intent?.action == Intent.ACTION_VIEW) intent.data else null
    }
}
