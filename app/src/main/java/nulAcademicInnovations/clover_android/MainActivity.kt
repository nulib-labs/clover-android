package nulAcademicInnovations.clover_android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import nulAcademicInnovations.clover_android.data.AppAppearance
import nulAcademicInnovations.clover_android.ui.AppViewModel
import nulAcademicInnovations.clover_android.ui.CloverAndroidApp
import nulAcademicInnovations.clover_android.ui.theme.CloverAndroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val appViewModel: AppViewModel = viewModel()
            val settings = appViewModel.settings

            val darkTheme = when (settings.appAppearance) {
                AppAppearance.SYSTEM -> isSystemInDarkTheme()
                AppAppearance.LIGHT -> false
                AppAppearance.DARK -> true
            }

            CloverAndroidTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.appAppearance == AppAppearance.SYSTEM,
            ) {
                CloverAndroidApp(viewModel = appViewModel)
            }
        }
    }
}
