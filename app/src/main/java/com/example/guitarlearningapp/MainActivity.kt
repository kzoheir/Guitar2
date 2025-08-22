package com.example.guitarlearningapp

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.children
import com.example.guitarlearningapp.ui.theme.GuitarTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var settingsDataStore: SettingsDataStore
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settingsDataStore = SettingsDataStore(applicationContext)
        enableEdgeToEdge()

        var initialBpm = SettingsDataStore.DEFAULT_BPM // Default value

        // Load initial BPM before setting content
        activityScope.launch {
            initialBpm = settingsDataStore.getBpm.first() // Get the first emitted value
            setContent {
                GuitarTheme {
                    MainAppScreen(settingsDataStore, initialBpm)
                }
            }
        }
        // Set content with default BPM immediately and update when loaded
        // This avoids a blank screen if DataStore is slow, but MetronomeSmall will recompose
        if (!activityScope.coroutineContext.job.children.any()) { // If launch didn't start yet
            setContent {
                GuitarTheme {
                    MainAppScreen(settingsDataStore, initialBpm)
                }
            }
        }
    }
}


@Composable
fun MainAppScreen(settingsDataStore: SettingsDataStore, initialBpm: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Your main app content will go here in the center
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Main Content Area", fontSize = 24.sp)
            Text("Guitar Learning App Features Will Go Here")
            // Example: Button to navigate to lessons, tuner etc.
        }

        // Small Metronome in the top right
        MetronomeSmall(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            settingsDataStore = settingsDataStore,
            initialBpm = initialBpm
        )
    }
}

@Composable
fun MetronomeSmall(
    modifier: Modifier = Modifier,
    settingsDataStore: SettingsDataStore,
    initialBpm: Float
) {
    var bpm by remember { mutableStateOf(initialBpm) }
    var isPlaying by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var mediaPlayer: MediaPlayer? by remember { mutableStateOf(null) }
    val coroutineScope = rememberCoroutineScope() // For saving BPM

    // Load initial BPM and observe changes
    LaunchedEffect(Unit) {
        bpm = settingsDataStore.getBpm.first() // Ensure we have the latest persisted BPM on compose
    }


    DisposableEffect(context) { // Changed key to context to re-create MP if context changes
        mediaPlayer = MediaPlayer.create(context, R.raw.metronome_tick)
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    LaunchedEffect(isPlaying, bpm) {
        if (isPlaying && bpm > 0 && mediaPlayer != null) {
            val delayMillis = 60000L / bpm
            while (isPlaying) {
                mediaPlayer?.start()
                delay(delayMillis)
            }
        } else {
            mediaPlayer?.pause()
        }
    }

    // Function to update BPM and save it
    val updateAndSaveBpm: (Float) -> Unit = { newBpm ->
        bpm = newBpm.coerceIn(40f, 240f) // Coerce within valid range
        coroutineScope.launch {
            settingsDataStore.saveBpm(bpm)
        }
    }

    Card( // Use a Card for a slightly elevated look
        modifier = modifier.width(IntrinsicSize.Min), // Shrink to fit content
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Metronome", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("BPM: ${bpm.toInt()}", fontSize = 16.sp)

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { updateAndSaveBpm(bpm - 10) }) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Decrease BPM by 10")
                }
                Spacer(modifier = Modifier.width(8.dp)) // Spacing between buttons and play
                Button(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .height(40.dp)
                        .width(60.dp), // Smaller button
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(if (isPlaying) "Stop" else "Start", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = { updateAndSaveBpm(bpm + 10) }) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Increase BPM by 10")
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 1200) // Tablet like preview
@Composable
fun MainAppScreenPreview() {
    GuitarTheme {
        // For preview, we can pass a dummy DataStore or mock it if needed
        // Here, we just pass null for simplicity of previewing the UI layout
        // In a real test, you'd mock SettingsDataStore
        val context = LocalContext.current
        MainAppScreen(settingsDataStore = SettingsDataStore(context), initialBpm = 120f)
    }
}
