package io.github.gianpamx.koko.store

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.use
import io.github.gianpamx.koko.designsystem.KokoSymbol
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.KokoWordmark
import io.github.gianpamx.koko.groupdetail.GroupDetailPreviewState
import io.github.gianpamx.koko.groupdetail.GroupDetailScreen
import io.github.gianpamx.koko.groupdetail.GroupDetailViewModel
import io.github.gianpamx.koko.groups.GroupDetailPane
import io.github.gianpamx.koko.groups.GroupsScreen
import io.github.gianpamx.koko.groups.PreviewState as groupsState
import io.github.gianpamx.koko.website.Shots
import java.io.File
import java.util.Locale
import kotlin.test.Test
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.welcome_body
import koko.shared.generated.resources.welcome_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Surface

/**
 * The Play Store listing's graphics, in English and in Spanish (`es/`), drawn from the real screens:
 * - `phone/`: one phone screenshot per step of the website's "How it works", with its title, its text
 *   and the screen in a phone, 1080×1920 PNGs.
 * - `tablet/`: 10-inch tablet screenshots, 2560×1440 PNGs: a title and text above the app on a
 *   tablet (a 1280×800 dp window), the group list beside the open group, and the dialogs over them.
 * - `feature-graphic.png`: the logo, the welcome title and text and the group list in a phone,
 *   1024×500, opaque (Play takes no alpha in it).
 *
 * Only runs with `KOKO_PLAY_DIR` set to where they go:
 * `KOKO_PLAY_DIR=store/play ./gradlew :shared:jvmTest --tests "*PlayStoreScreenshots*"`.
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
    val dir = System.getenv("KOKO_PLAY_DIR")?.takeIf { it.isNotBlank() } ?: return
    // Gradle runs tests in the module's folder; a relative path is from the repository's root.
    val root = File(dir).let { if (it.isAbsolute) it else File(File(System.getProperty("user.dir")).parentFile, dir) }
    val default = Locale.getDefault()
    try {
      listOf(Locale.US to root, Locale.forLanguageTag("es-MX") to File(root, "es")).forEach { (locale, folder) ->
        Locale.setDefault(locale)
        val phone = File(root, "phone").let { if (folder == root) it else File(it, "es") }.apply { mkdirs() }
        steps.forEachIndexed { index, step ->
          val (title, text) = if (locale.language == "es") step.es else step.en
          File(phone, "${index + 1}-${step.shot}.png").writeBytes(
            image(1080, 1920) { StoreImage(number = index + 1, title = title, text = text, screen = Shots.screen(step.shot)) },
          )
        }
        folder.mkdirs()
        val tablet = File(root, "tablet").let { if (folder == root) it else File(it, "es") }.apply { mkdirs() }
        tabletShots.forEachIndexed { index, shot ->
          val (title, text) = if (locale.language == "es") shot.es else shot.en
          File(tablet, "${index + 1}-${shot.name}.png").writeBytes(
            image(2560, 1440, density = TabletDensity) { TabletImage(title, text, shot.content) },
          )
        }
        File(folder, "feature-graphic.png").writeBytes(image(1024, 500, density = FeatureDensity, opaque = true) { FeatureGraphic() })
      }
    } finally {
      Locale.setDefault(default)
    }
  }

  /** A tablet shot: what the app shows and, by language, its title and text. */
  private class TabletShot(
    val name: String,
    val en: Pair<String, String>,
    val es: Pair<String, String>,
    val content: @Composable () -> Unit,
  )

  /** The tablet shots: list-detail on the Expenses and the Balances tabs, then dialogs over them. */
  private val tabletShots = listOf(
    TabletShot(
      "groups",
      "Made for tablets too" to "On a big screen, your groups and the one you're in sit side by side.",
      "Hecha también para tabletas" to "En una pantalla grande, tus grupos y el que tienes abierto se ven lado a lado.",
    ) { ListDetail(GroupDetailViewModel.Tab.Expenses) },
    TabletShot(
      "balances",
      "Balances beside your groups" to "See who owes whom and settle up without leaving the list.",
      "Saldos junto a tus grupos" to "Ve quién le debe a quién y salda cuentas sin salir de la lista.",
    ) { ListDetail(GroupDetailViewModel.Tab.Balances) },
    TabletShot(
      "new-expense",
      "Add an expense right there" to "Forms open over your groups, so you never lose your place.",
      "Agrega un gasto ahí mismo" to "Los formularios se abren sobre tus grupos, así nunca pierdes tu lugar.",
    ) { DialogOver({ ListDetail(GroupDetailViewModel.Tab.Expenses) }, Shots.screen("new-expense")) },
    TabletShot(
      "receipt",
      "Receipts on the big screen" to "Print the whole group as a receipt and share it as an image.",
      "Recibos en pantalla grande" to "Imprime el grupo completo como recibo y compártelo como imagen.",
    ) { DialogOver({ ListDetail(GroupDetailViewModel.Tab.Expenses) }, Shots.screen("receipt")) },
    TabletShot(
      "history",
      "Every change, in view" to "The group's history opens over it: who did what, and when.",
      "Cada cambio, a la vista" to "El historial del grupo se abre sobre él: quién hizo qué, y cuándo.",
    ) { DialogOver({ ListDetail(GroupDetailViewModel.Tab.Balances) }, Shots.screen("history")) },
  )

  /** A tablet shot's image: its title and text above the app on a tablet that runs off the bottom. */
  @Composable
  private fun TabletImage(title: String, text: String, content: @Composable () -> Unit) {
    KokoTheme(darkTheme = false, dynamicColor = false) {
      val colors = MaterialTheme.colorScheme
      Column(
        Modifier.fillMaxSize().background(colors.background).padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(title, color = colors.onSurface, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(
          text,
          Modifier.padding(top = 8.dp),
          color = colors.onSurfaceVariant,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Normal,
        )
        Tablet(Modifier.padding(top = 36.dp), content)
      }
    }
  }

  /** [screen] in a tablet's window (1280×800 dp), drawn [TabletWidth] dp wide in a navy frame. */
  @Composable
  private fun Tablet(modifier: Modifier, screen: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outer = LocalDensity.current
    val scale = (TabletWidth - TabletBezel * 2) / TabletScreenWidth
    Box(
      modifier
        .wrapContentHeight(Alignment.Top, unbounded = true)
        .shadow(24.dp, RoundedCornerShape(36.dp))
        .clip(RoundedCornerShape(36.dp))
        .background(colors.primary)
        .padding(TabletBezel.dp),
    ) {
      Box(
        Modifier
          .size((TabletScreenWidth * scale).dp, (TabletScreenHeight * scale).dp)
          .clip(RoundedCornerShape(24.dp))
          .background(colors.background),
      ) {
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
          Box(Modifier.requiredSize(TabletScreenWidth.dp, TabletScreenHeight.dp)) { screen() }
        }
      }
    }
  }

  /** The group list with the first group beside it, on [tab]: what a wide window shows. */
  @Composable
  private fun ListDetail(tab: GroupDetailViewModel.Tab) {
    GroupsScreen(
      groupsState,
      detailPane = GroupDetailPane(groupsState.groups.first().id) {
        GroupDetailScreen(GroupDetailPreviewState.copy(selectedTab = tab), inPane = true)
      },
    )
  }

  /**
   * [dialog] as a wide window opens forms and receipts (`FormFrame` in KokoNavDisplay: 480 dp wide,
   * the window's height less 80 dp), over [behind].
   */
  @Composable
  private fun DialogOver(behind: @Composable () -> Unit, dialog: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
      behind()
      Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)), contentAlignment = Alignment.Center) {
        M3Surface(
          modifier = Modifier.size(width = 480.dp, height = (TabletScreenHeight - 80).dp).consumeWindowInsets(WindowInsets.safeDrawing),
          shape = RoundedCornerShape(28.dp),
          color = MaterialTheme.colorScheme.surface,
          shadowElevation = 8.dp,
          content = dialog,
        )
      }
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
        Phone(Modifier.padding(top = 28.dp), PhoneWidth, screen)
      }
    }
  }

  /**
   * The feature graphic: the logo, the welcome title and text on the left, the group list in a phone
   * on the right, running off the bottom.
   */
  @Composable
  private fun FeatureGraphic() {
    KokoTheme(darkTheme = false, dynamicColor = false) {
      val colors = MaterialTheme.colorScheme
      Row(
        Modifier.fillMaxSize().background(colors.background).padding(start = 40.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            KokoSymbol(Modifier.size(width = 48.dp, height = 29.dp), contentDescription = null)
            KokoWordmark(Modifier.padding(start = 8.dp), fontSize = 32.sp)
          }
          Text(
            stringResource(Res.string.welcome_title),
            Modifier.padding(top = 18.dp),
            color = colors.onSurface,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            stringResource(Res.string.welcome_body),
            Modifier.padding(top = 6.dp),
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
          )
        }
        Phone(Modifier.padding(start = 24.dp, end = 36.dp, top = 24.dp), FeaturePhoneWidth, Shots.screen("groups"))
      }
    }
  }

  /**
   * [screen] at a phone's size (390×844 dp), drawn [width] dp wide in a navy frame, sharp at any
   * scale. The frame's border and corners scale with [width], from their size at [PhoneWidth].
   */
  @Composable
  private fun Phone(modifier: Modifier, width: Float, screen: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outer = LocalDensity.current
    val frame = width / PhoneWidth
    val bezel = Bezel * frame
    val scale = (width - bezel * 2) / ScreenWidth
    Box(
      modifier
        .wrapContentHeight(Alignment.Top, unbounded = true)
        .shadow((24 * frame).dp, RoundedCornerShape((44 * frame).dp))
        .clip(RoundedCornerShape((44 * frame).dp))
        .background(colors.primary)
        .padding(bezel.dp),
    ) {
      Box(
        Modifier
          .size((ScreenWidth * scale).dp, (ScreenHeight * scale).dp)
          .clip(RoundedCornerShape((34 * frame).dp))
          .background(colors.surface),
      ) {
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
          Box(Modifier.requiredSize(ScreenWidth.dp, ScreenHeight.dp)) { screen() }
        }
      }
    }
  }

  /** [content] at [width]×[height] px and [density], as a PNG; without an alpha channel if [opaque]. */
  private fun image(
    width: Int,
    height: Int,
    density: Float = Density_,
    opaque: Boolean = false,
    content: @Composable () -> Unit,
  ): ByteArray =
    ImageComposeScene(width = width, height = height, density = Density(density), content = content).use { scene ->
      // A few frames, for resources, layout and animations to settle.
      var image = scene.render(0)
      repeat(Frames) { image = scene.render((it + 1) * FrameNanos) }
      if (opaque) image = image.opaque()
      requireNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes
    }

  /** This image's pixels marked opaque, so its PNG has no alpha channel. */
  private fun Image.opaque(): Image =
    Surface.makeRaster(ImageInfo(width, height, ColorType.N32, ColorAlphaType.OPAQUE)).use { surface ->
      surface.canvas.drawImage(this, 0f, 0f)
      surface.makeImageSnapshot()
    }

  private companion object {
    /** 1080 px is 432 dp wide. */
    const val Density_ = 2.5f
    /** The tablet shots are 1280×720 dp, with the app's window (a 10" tablet's) in it at 1000 dp. */
    const val TabletDensity = 2f
    const val TabletWidth = 1000f
    const val TabletBezel = 14f
    const val TabletScreenWidth = 1280f
    const val TabletScreenHeight = 800f
    /** The feature graphic is 512×250 dp. */
    const val FeatureDensity = 2f
    const val PhoneWidth = 320f
    const val FeaturePhoneWidth = 170f
    const val Bezel = 10f
    const val ScreenWidth = 390f
    const val ScreenHeight = 844f
    const val Frames = 30
    const val FrameNanos = 100_000_000L
  }
}
