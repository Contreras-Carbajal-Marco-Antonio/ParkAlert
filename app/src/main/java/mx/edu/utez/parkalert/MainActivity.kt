package mx.edu.utez.parkalert

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mx.edu.utez.parkalert.navigation.AppNavGraph
import mx.edu.utez.parkalert.ui.theme.ParkAlertTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as ParkAlertApplication).appContainer

        setContent {
            ParkAlertTheme {
                AppNavGraph(appContainer = appContainer)
            }
        }
    }
}
