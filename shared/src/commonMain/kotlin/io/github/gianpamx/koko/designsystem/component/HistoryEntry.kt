package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.data.SampleHistory
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.history_day_time
import koko.shared.generated.resources.history_synced
import koko.shared.generated.resources.history_today
import koko.shared.generated.resources.history_yesterday
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val AvatarSize = 36.dp

/** Something someone did, as a history lists it. Map a domain `HistoryItem` to one with `toHistoryEntry()`. */
data class HistoryEntry(
  val id: String,
  /** Null when it isn't known who did it. */
  val avatar: Avatar?,
  /** Who did what. */
  val title: HistoryText,
  /** What changed, a line each. */
  val details: List<HistoryText>,
  /** When it was done. */
  val doneAt: HistoryTime,
  /** When the others got it, if that was much later: it was done offline. */
  val syncedAt: HistoryTime?,
  /** The server hasn't got it yet. */
  val isPending: Boolean,
  /** The expense to open from it, if it's still there. */
  val expenseId: String?,
) {
  /** The day it's listed under: the one the others got it, so nothing turns up unseen further down. */
  val day: HistoryDay get() = (syncedAt ?: doneAt).day
}

/** A day, with the date to write it with unless it's today or yesterday. */
data class HistoryDay(val date: LocalDate, val isToday: Boolean = false, val isYesterday: Boolean = false)

data class HistoryTime(val day: HistoryDay, val time: LocalTime)

/** A text that's put together when it's drawn, since what goes in it depends on the language and region. */
data class HistoryText(val resource: StringResource, val args: List<HistoryArg> = emptyList())

/** What goes in a placeholder of a [HistoryText]. */
sealed interface HistoryArg {
  data class Text(val text: String) : HistoryArg
  data class Resource(val resource: StringResource) : HistoryArg
  data class Amount(val amount: MoneyAmount) : HistoryArg
  data class Date(val date: LocalDate) : HistoryArg
}

@Composable
fun HistoryText.format(): String {
  val texts = args.map { arg ->
    when (arg) {
      is HistoryArg.Text -> arg.text
      is HistoryArg.Resource -> stringResource(arg.resource)
      is HistoryArg.Amount -> arg.amount.format()
      is HistoryArg.Date -> arg.date.formatWeekdayMonthDay()
    }
  }
  return stringResource(resource, *texts.toTypedArray())
}

@Composable
fun HistoryDay.format(): String = when {
  isToday -> stringResource(Res.string.history_today)
  isYesterday -> stringResource(Res.string.history_yesterday)
  else -> date.formatWeekdayMonthDay()
}

/** Just the time when it's listed [under] its own day. */
@Composable
private fun HistoryTime.format(under: HistoryDay?): String {
  val timeText = time.formatTimeOfDay()
  return if (day == under) timeText else stringResource(Res.string.history_day_time, day.format(), timeText)
}

/**
 * One entry of a history.
 *
 * @param listedUnder the day in the heading above it, which its times then leave out.
 * @param onClick null if there's nothing to open.
 */
@Composable
fun HistoryEntryRow(
  entry: HistoryEntry,
  modifier: Modifier = Modifier,
  listedUnder: HistoryDay? = null,
  onClick: (() -> Unit)? = null,
) {
  // Whole lines, so half their height is the middle of the first one, which the initials line up with.
  val titleStyle = MaterialTheme.typography.bodyLarge.copy(
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
  )
  val titleOffset = with(LocalDensity.current) { (AvatarSize - titleStyle.lineHeight.toDp()) / 2 }
  Row(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ParticipantAvatar(
      initials = entry.avatar?.initials ?: "?",
      containerColor = entry.avatar?.containerColor ?: MaterialTheme.colorScheme.surfaceContainerHighest,
      contentColor = entry.avatar?.contentColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
      // The title already says who. With large fonts it's the avatar that moves down to the line.
      modifier = Modifier.padding(top = (-titleOffset).coerceAtLeast(0.dp)).clearAndSetSemantics {},
      size = AvatarSize,
      borderWidth = 0.dp,
    )
    Column(
      modifier = Modifier.weight(1f).padding(top = titleOffset.coerceAtLeast(0.dp)),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      val doneAt = entry.doneAt.format(listedUnder)
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = entry.title.format(),
          modifier = Modifier.weight(1f).alignByBaseline(),
          style = titleStyle,
          color = MaterialTheme.colorScheme.onSurface,
        )
        // With when it was synced it's too long to go beside the title.
        if (entry.syncedAt == null) {
          Row(
            modifier = Modifier.alignByBaseline(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (entry.isPending) SyncPendingIcon()
            TimeText(doneAt)
          }
        }
      }
      entry.details.forEach {
        Text(
          text = it.format(),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      entry.syncedAt?.let { synced ->
        TimeText("$doneAt · ${stringResource(Res.string.history_synced, synced.format(listedUnder))}")
      }
    }
  }
}

@Composable
private fun TimeText(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun HistoryEntryRowPreviewContent() {
  Surface { Column { SampleHistory.forEach { HistoryEntryRow(it) } } }
}

@Preview
@Composable
private fun HistoryEntryRowLightPreview() {
  KokoTheme(darkTheme = false) { HistoryEntryRowPreviewContent() }
}

@Preview
@Composable
private fun HistoryEntryRowDarkPreview() {
  KokoTheme(darkTheme = true) { HistoryEntryRowPreviewContent() }
}
