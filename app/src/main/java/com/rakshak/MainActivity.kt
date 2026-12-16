package com.rakshak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.rakshak.navigation.RakshakNavigation
import com.rakshak.ui.theme.RakshakTheme
import com.rakshak.monitoring.MonitoringRecovery
import com.rakshak.monitoring.MonitoringStarter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleRecoveryIntent(intent)
        setContent {
            RakshakTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RakshakNavigation()
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRecoveryIntent(intent)
    }

    private fun handleRecoveryIntent(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(MonitoringRecovery.EXTRA_RESTART, false) == true) {
            MonitoringStarter.start(this, "restart notification tapped")
            intent.removeExtra(MonitoringRecovery.EXTRA_RESTART)
        }
        if (intent?.getBooleanExtra(MonitoringRecovery.EXTRA_FULLSCREEN_SETTINGS, false) == true && android.os.Build.VERSION.SDK_INT >= 34) {
            intent.removeExtra(MonitoringRecovery.EXTRA_FULLSCREEN_SETTINGS)
            com.rakshak.monitoring.safeRun("Rakshak/Activity", "Full-screen settings intent unavailable", Unit) {
                startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, android.net.Uri.parse("package:$packageName")))
            }
        }
    }
}
