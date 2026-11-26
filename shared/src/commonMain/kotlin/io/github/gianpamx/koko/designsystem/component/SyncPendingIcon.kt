package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_cloud_upload
import koko.shared.generated.resources.sync_pending
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Marks something with changes the server hasn't confirmed yet. Shown only while that's the case. */
@Composable
fun SyncPendingIcon(modifier: Modifier = Modifier) {
  Icon(
    painter = painterResource(Res.drawable.ic_cloud_upload),
    contentDescription = stringResource(Res.string.sync_pending),
    modifier = modifier.size(16.dp),
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Preview
@Composable
private fun SyncPendingIconLightPreview() {
  KokoTheme(darkTheme = false) { Surface { SyncPendingIcon(Modifier.padding(16.dp)) } }
}

@Preview
@Composable
private fun SyncPendingIconDarkPreview() {
  KokoTheme(darkTheme = true) { Surface { SyncPendingIcon(Modifier.padding(16.dp)) } }
}
