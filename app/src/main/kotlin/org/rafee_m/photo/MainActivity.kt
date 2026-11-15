package org.rafee_m.photo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.rafee_m.photo.core.designsystem.theme.PhotoTheme
import org.rafee_m.photo.navigation.AppNavigation

/** The app's only activity: applies the theme and hands the screen to [AppNavigation]. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PhotoTheme {
                AppNavigation()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Decisions are saved in batches; make sure nothing is pending when the app leaves the screen.
        (application as PhotoApp).saveOpenSessions()
    }
}
