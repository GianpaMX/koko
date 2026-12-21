package io.github.gianpamx.koko.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gianpamx.koko.data.SampleHistory
import io.github.gianpamx.koko.designsystem.KokoTheme
import io.github.gianpamx.koko.designsystem.component.HistoryEntryRow
import io.github.gianpamx.koko.designsystem.component.format
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.history_empty
import koko.shared.generated.resources.history_incomplete
import koko.shared.generated.resources.history_not_up_to_date
import koko.shared.generated.resources.history_show_more
import koko.shared.generated.resources.history_title
import koko.shared.generated.resources.ic_arrow_back
import koko.shared.generated.resources.settings_back
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ContentMaxWidth = 600.dp

@Composable
fun HistoryScreen(groupId: String, onBack: () -> Unit = {}, onExpenseClick: (expenseId: String) -> Unit = {}) {
  val viewModel = koinViewModel<HistoryViewModel>(key = groupId) { parametersOf(groupId) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  val currentOnBack by rememberUpdatedState(onBack)
  LaunchedEffect(state.isNotFound) {
    if (state.isNotFound) currentOnBack()
  }
  HistoryScreen(state, onBack, onExpenseClick, viewModel::onShowMore)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  state: HistoryViewModel.State,
  onBack: () -> Unit = {},
  onExpenseClick: (expenseId: String) -> Unit = {},
  onShowMore: () -> Unit = {},
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(Res.string.history_title)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(painterResource(Res.drawable.ic_arrow_back), stringResource(Res.string.settings_back))
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    val days = state.days ?: return@Scaffold
    Box(Modifier.fillMaxSize().consumeWindowInsets(innerPadding), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
        contentPadding = PaddingValues(
          top = innerPadding.calculateTopPadding(),
          bottom = innerPadding.calculateBottomPadding() + 16.dp,
        ),
      ) {
        days.forEach { (day, entries) ->
          item(key = "day-${entries.first().id}", contentType = "day") {
            Text(
              text = day.format(),
              modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp).semantics { heading() },
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(entries, key = { it.id }, contentType = { "entry" }) { entry ->
            HistoryEntryRow(
              entry = entry,
              listedUnder = day,
              onClick = entry.expenseId?.let { { onExpenseClick(it) } },
            )
          }
        }
        if (state.hasMore) {
          item(key = "more") {
            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
              TextButton(onClick = onShowMore) { Text(stringResource(Res.string.history_show_more)) }
            }
          }
        }
        if (days.isEmpty() && state.isUpToDate) item(key = "empty") { Note(stringResource(Res.string.history_empty), isTitle = true) }
        if (state.isOlderThanHistory) item(key = "older") { Note(stringResource(Res.string.history_incomplete)) }
        if (state.isLate) item(key = "late") { Note(stringResource(Res.string.history_not_up_to_date)) }
      }
    }
  }
}

@Composable
private fun Note(text: String, isTitle: Boolean = false) {
  Text(
    text = text,
    modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = if (isTitle) 48.dp else 16.dp, end = 32.dp),
    style = if (isTitle) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    color = if (isTitle) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
}

internal fun previewState() = HistoryViewModel.State(
  days = SampleHistory.groupBy { it.day }.map { (day, entries) -> HistoryViewModel.Day(day, entries) },
  isOlderThanHistory = true,
)

@Preview
@Composable
private fun HistoryScreenLightPreview() {
  KokoTheme(darkTheme = false) { HistoryScreen(previewState()) }
}

@Preview
@Composable
private fun HistoryScreenDarkPreview() {
  KokoTheme(darkTheme = true) { HistoryScreen(previewState()) }
}

@Preview
@Composable
private fun HistoryScreenEmptyLightPreview() {
  KokoTheme(darkTheme = false) { HistoryScreen(HistoryViewModel.State(days = emptyList(), isOlderThanHistory = true)) }
}

@Preview
@Composable
private fun HistoryScreenEmptyDarkPreview() {
  KokoTheme(darkTheme = true) { HistoryScreen(HistoryViewModel.State(days = emptyList(), isOlderThanHistory = true)) }
}
