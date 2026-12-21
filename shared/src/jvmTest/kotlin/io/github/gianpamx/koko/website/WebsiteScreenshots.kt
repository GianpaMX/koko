package io.github.gianpamx.koko.website

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.groupdetail.GroupDetailPreviewState
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groupreceipt.GroupReceiptScreen
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.groups.GroupsViewModel
import io.github.gianpamx.koko.history.HistoryScreen
import io.github.gianpamx.koko.newexpense.NewExpenseScreen
import io.github.gianpamx.koko.newgroup.NewGroupScreen
import java.io.File
import java.util.Locale
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import io.github.gianpamx.koko.groupreceipt.previewState as groupReceiptState
import io.github.gianpamx.koko.groups.PreviewState as groupsState
import io.github.gianpamx.koko.history.previewState as historyState
import io.github.gianpamx.koko.newexpense.PreviewState as newExpenseState
import io.github.gianpamx.koko.newgroup.previewState as newGroupState

/**
 * The screenshots of the website (`website/img/`): the real screens with the previews' sample data,
 * phone-sized WebPs, light and dark, in English and in Spanish (`es/`). Only runs with
 * `KOKO_SCREENSHOTS_DIR` set to where they go:
 * `KOKO_SCREENSHOTS_DIR=website/img ./gradlew :shared:jvmTest --tests "*WebsiteScreenshots*"`.
 */
class WebsiteScreenshots {
  private val shots: List<Pair<String, @Composable () -> Unit>> = listOf(
    "welcome" to { GroupsScreen(GroupsViewModel.State(isLoaded = true)) },
    "new-group" to { NewGroupScreen(newGroupState()) },
    "group" to { GroupDetailScreen(GroupDetailPreviewState) },
    "new-expense" to { NewExpenseScreen(newExpenseState, focusNameOnOpen = false) },
    "balances" to { GroupDetailScreen(GroupDetailPreviewState.copy(selectedTab = GroupDetailViewModel.Tab.Balances)) },
    "receipt" to { GroupReceiptScreen(groupReceiptState()) },
    "history" to { HistoryScreen(historyState()) },
    "groups" to { GroupsScreen(groupsState) },
  )

  @Test
  fun render() {
    val dir = System.getenv("KOKO_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() } ?: return
    // Gradle runs tests in the module's folder; a relative path is from the repository's root.
    val root = File(dir).let { if (it.isAbsolute) it else File(File(System.getProperty("user.dir")).parentFile, dir) }
    val default = Locale.getDefault()
    try {
      listOf(Locale.US to root, Locale.forLanguageTag("es-MX") to File(root, "es")).forEach { (locale, folder) ->
        Locale.setDefault(locale)
        folder.mkdirs()
        shots.forEach { (name, screen) ->
          listOf(false to "light", true to "dark").forEach { (dark, suffix) ->
            File(folder, "$name-$suffix.webp").writeBytes(image { KokoTheme(darkTheme = dark, dynamicColor = false) { screen() } })
          }
        }
      }
    } finally {
      Locale.setDefault(default)
    }
  }

  /** [content] on a phone (390×844 dp) at 2×, as a WebP. */
  private fun image(content: @Composable () -> Unit): ByteArray =
    ImageComposeScene(width = 390 * Scale, height = 844 * Scale, density = Density(Scale.toFloat()), content = content).use { scene ->
      // A few frames, for resources, layout and animations to settle.
      var image = scene.render(0)
      repeat(Frames) { image = scene.render((it + 1) * FrameNanos) }
      requireNotNull(image.encodeToData(EncodedImageFormat.WEBP, Quality)).bytes
    }

  private companion object {
    const val Scale = 2
    const val Frames = 30
    const val Quality = 88
    const val FrameNanos = 100_000_000L
  }
}
