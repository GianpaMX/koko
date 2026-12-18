package io.github.gianpamx.koko

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.gianpamx.koko.firebase.initializeFirebase
import io.github.gianpamx.koko.sharing.openLink

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    initializeFirebase(applicationContext)
    // Only on a fresh start: after a configuration change the link was already opened.
    if (savedInstanceState == null) intent?.data?.let { openLink(it.toString()) }

    setContent {
      App()
    }
  }

  /** A group link opened while the app is running (launchMode singleTask). */
  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.data?.let { openLink(it.toString()) }
  }
}

@Preview
@Composable
fun AppAndroidPreview() {
  App()
}
