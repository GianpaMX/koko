package io.github.gianpamx.koko.store

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.use
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.website.Shots
import java.io.File
import java.util.Locale
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

/**
 * The phone screenshots of the Play Store listing (`store/play/phone/`): one per step of the
 * website's "How it works", with its title, its text and the real screen in a phone, 1080×1920 PNGs
 * in English and in Spanish (`es/`). Only runs with `KOKO_PLAY_SCREENSHOTS_DIR` set to where they go:
 * `KOKO_PLAY_SCREENSHOTS_DIR=store/play/phone ./gradlew :shared:jvmTest --tests "*PlayStoreScreenshots*"`.
 */
class PlayStoreScreenshots {
  /** A step: its screen in [Shots] and, by language, its title and text. */
  private class Step(val shot: String, val en: Pair<String, String>, val es: Pair<String, String>)

  // The website's steps (website/index.html, website/es/index.html), first paragraph: change them together.
  private val steps = listOf(
    Step(
      "welcome",
      "Start a group in seconds" to "Pick a starting point (a trip, a home you share, a night out or an event) or start from a blank group. There's no account to create: open Koko and you're ready.",
      "Crea un grupo en segundos" to "Elige un punto de partida (un viaje, la casa que compartes, una salida de noche o un evento) o empieza con un grupo en blanco. No hay cuenta que crear: abre Koko y listo.",
    ),
    Step(
      "new-group",
      "Add who's in" to "Give the group a name, an icon and its currency, then add the people in it. Each one gets a color and their initials, so they're easy to spot everywhere.",
      "Agrega a quienes participan" to "Ponle al grupo un nombre, un ícono y su moneda, y agrega a las personas. Cada una tiene un color y sus iniciales, para reconocerla en todas partes.",
    ),
    Step(
      "group",
      "Invite everyone with a link" to "Tap share to send the group's link in any chat. Whoever opens it joins the group, says which participant they are, and sees the same expenses on their own phone.",
      "Invita a todos con un enlace" to "Toca compartir para mandar el enlace del grupo por cualquier chat. Quien lo abra se une al grupo, dice qué participante es y ve los mismos gastos en su propio teléfono.",
    ),
    Step(
      "new-expense",
      "Log what was paid" to "Add an expense with its name and date, and who paid. If two people chipped in, add them both with what each one put in.",
      "Anota lo que se pagó" to "Agrega un gasto con su nombre, su fecha y quién pagó. Si pusieron dos personas, agrégalas a ambas con lo que puso cada una.",
    ),
    Step(
      "balances",
      "See who owes whom, and settle up" to "The Balances tab shows what everyone paid, what they spent and where they stand. Koko works out the fewest payments that even everything out.",
      "Ve quién le debe a quién y salda cuentas" to "La pestaña Saldos muestra lo que pagó y gastó cada quien y cómo va. Koko calcula los menos pagos posibles para dejar todo parejo.",
    ),
    Step(
      "receipt",
      "Share a receipt" to "Every expense, the whole group, the balances and each person's share can be printed as a receipt, and shared as an image with anyone, even if they don't use Koko.",
      "Comparte un recibo" to "Cada gasto, el grupo completo, los saldos y la parte de cada persona se pueden imprimir como recibo y compartir como imagen con quien sea, aunque no use Koko.",
    ),
    Step(
      "history",
      "Know who changed what" to "The group's history shows who added, changed or deleted each expense, who recorded each payment and who joined, and when. Nothing gets lost and nobody has to wonder.",
      "Sabe quién cambió qué" to "El historial del grupo muestra quién agregó, cambió o borró cada gasto, quién registró cada pago y quién se unió, y cuándo. Nada se pierde y nadie se queda con la duda.",
    ),
  )

  @Test
  fun render() {
    val dir = System.getenv("KOKO_PLAY_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() } ?: return
    // Gradle runs tests in the module's folder; a relative path is from the repository's root.
    val root = File(dir).let { if (it.isAbsolute) it else File(File(System.getProperty("user.dir")).parentFile, dir) }
    val default = Locale.getDefault()
    try {
      listOf(Locale.US to root, Locale.forLanguageTag("es-MX") to File(root, "es")).forEach { (locale, folder) ->
        Locale.setDefault(locale)
        folder.mkdirs()
        steps.forEachIndexed { index, step ->
          val (title, text) = if (locale.language == "es") step.es else step.en
          File(folder, "${index + 1}-${step.shot}.png").writeBytes(
            image { StoreImage(number = index + 1, title = title, text = text, screen = Shots.screen(step.shot)) },
          )
        }
      }
    } finally {
      Locale.setDefault(default)
    }
  }

  /** A step's image: its number, title and text above the screen, in a phone that runs off the bottom. */
  @Composable
  private fun StoreImage(number: Int, title: String, text: String, screen: @Composable () -> Unit) {
    KokoTheme(darkTheme = false, dynamicColor = false) {
      val colors = MaterialTheme.colorScheme
      Column(
        Modifier.fillMaxSize().background(colors.background).padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text("$number", color = colors.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Text(
          title,
          Modifier.padding(start = 28.dp, end = 28.dp, top = 16.dp),
          color = colors.onSurface,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Text(
          text,
          Modifier.padding(start = 32.dp, end = 32.dp, top = 10.dp),
          color = colors.onSurfaceVariant,
          style = MaterialTheme.typography.bodyLarge,
          textAlign = TextAlign.Center,
        )
        Phone(Modifier.padding(top = 28.dp), screen)
      }
    }
  }

  /** [screen] at a phone's size (390×844 dp), drawn at [PhoneWidth] in a navy frame, sharp at any scale. */
  @Composable
  private fun Phone(modifier: Modifier, screen: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outer = LocalDensity.current
    val scale = (PhoneWidth - Bezel * 2) / ScreenWidth
    Box(
      modifier
        .wrapContentHeight(Alignment.Top, unbounded = true)
        .shadow(24.dp, RoundedCornerShape(44.dp))
        .clip(RoundedCornerShape(44.dp))
        .background(colors.primary)
        .padding(Bezel.dp),
    ) {
      Box(
        Modifier
          .size((ScreenWidth * scale).dp, (ScreenHeight * scale).dp)
          .clip(RoundedCornerShape(34.dp))
          .background(colors.surface),
      ) {
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
          Box(Modifier.requiredSize(ScreenWidth.dp, ScreenHeight.dp)) { screen() }
        }
      }
    }
  }

  /** [content] at 1080×1920 px, as a PNG. */
  private fun image(content: @Composable () -> Unit): ByteArray =
    ImageComposeScene(width = 1080, height = 1920, density = Density(Density_), content = content).use { scene ->
      // A few frames, for resources, layout and animations to settle.
      var image = scene.render(0)
      repeat(Frames) { image = scene.render((it + 1) * FrameNanos) }
      requireNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes
    }

  private companion object {
    /** 1080 px is 432 dp wide. */
    const val Density_ = 2.5f
    const val PhoneWidth = 320f
    const val Bezel = 10f
    const val ScreenWidth = 390f
    const val ScreenHeight = 844f
    const val Frames = 30
    const val FrameNanos = 100_000_000L
  }
}
