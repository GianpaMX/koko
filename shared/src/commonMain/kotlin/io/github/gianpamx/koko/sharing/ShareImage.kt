package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A function that shares an image as a PNG: the share sheet on Android and iOS, the clipboard on
 * desktop. Only Android's share sheet uses `fileName`.
 */
@Composable
expect fun rememberShareImage(): suspend (image: ImageBitmap, fileName: String) -> ShareResult
