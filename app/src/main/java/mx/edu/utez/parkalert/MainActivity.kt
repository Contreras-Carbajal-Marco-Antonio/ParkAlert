package mx.edu.utez.parkalert

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mx.edu.utez.parkalert.navigation.AppNavGraph
import mx.edu.utez.parkalert.ui.theme.ParkAlertTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as ParkAlertApplication).appContainer

        // Con la app abierta se revisan las notificaciones cada 30 s
        // (en segundo plano lo hace NotificationWorker cada 15 min)
        lifecycleScope.launch {
            // Si ya había sesión abierta, asegurar que la revisión en segundo plano esté programada
            runCatching { appContainer.userPreferencesRepository.currentSession() }.getOrNull()
                ?.takeIf { it.isLoggedIn }
                ?.let { appContainer.workScheduler.scheduleFor(it) }

            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val session = runCatching { appContainer.userPreferencesRepository.currentSession() }.getOrNull()
                    if (session != null) runCatching { appContainer.notifier.check(session) }
                    delay(FOREGROUND_CHECK_INTERVAL_MS)
                }
            }
        }

        setContent {
            ParkAlertTheme {
                AppNavGraph(appContainer = appContainer)
            }
        }
    }

    private companion object {
        const val FOREGROUND_CHECK_INTERVAL_MS = 30_000L
    }
}
