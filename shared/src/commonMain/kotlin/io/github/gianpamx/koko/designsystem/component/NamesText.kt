package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.list_last_two
import koko.shared.generated.resources.list_separator
import org.jetbrains.compose.resources.stringResource

/** "Ana", "Ana and Luis", "Ana, Luis and Sofía". */
@Composable
fun joinNames(names: List<String>): String = when (names.size) {
  0 -> ""
  1 -> names.single()
  else -> stringResource(
    Res.string.list_last_two,
    names.dropLast(1).joinToString(stringResource(Res.string.list_separator)),
    names.last(),
  )
}
