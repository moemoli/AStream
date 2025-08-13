package moe.imoli.astream

import android.Manifest
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationManagerCompat
import moe.imoli.astream.service.MediaRecoderService
import moe.imoli.astream.ui.theme.AStreamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        val mediaProjectionManager = getSystemService(MediaProjectionManager::class.java)
        val startMediaProjection = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runOnUiThread {
                        val bound = DisplayMetrics()
                        window.windowManager.defaultDisplay.getMetrics(bound)

                        startForegroundService(Intent(this, MediaRecoderService::class.java).apply {
                            putExtra("code", result.resultCode)
                            putExtra("data", result.data)
                            putExtra("width", bound.widthPixels)
                            putExtra("height", bound.heightPixels)
                            putExtra("dpi", bound.densityDpi)

                        })
                    }
                }


            }
        }

        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            val req = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {

            }

            req.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
        }


        enableEdgeToEdge()
        setContent {
            AStreamTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                            .clickable {

                                startMediaProjection.launch(mediaProjectionManager.createScreenCaptureIntent())
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AStreamTheme {
        Greeting("Android")
    }
}