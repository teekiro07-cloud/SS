package com.yaseenlibrary.print

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.rememberNavController
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.ui.navigation.YaseenNavHost
import com.yaseenlibrary.print.ui.theme.YaseenLibraryPrintTheme
import com.yaseenlibrary.print.ui.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsState()
            val layoutDirection = if (prefs.language == AppLanguage.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                YaseenLibraryPrintTheme(themeMode = prefs.themeMode) {
                    val navController = rememberNavController()
                    YaseenNavHost(navController = navController, vm = viewModel)
                }
            }
        }
    }
}
