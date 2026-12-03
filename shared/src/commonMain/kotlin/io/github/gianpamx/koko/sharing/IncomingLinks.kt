package io.github.gianpamx.koko.sharing

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Links the app was opened with, waiting for `KokoNavDisplay` to open them. Platforms hand them
 * over with [openLink], which may happen before the UI is up, so they're buffered until then and
 * each one is opened once.
 */
internal object IncomingLinks {
  private val channel = Channel<String>(Channel.UNLIMITED)

  val links: Flow<String> = channel.receiveAsFlow()

  fun send(url: String) {
    channel.trySend(url)
  }
}

/**
 * Opens [url] if it's a link to a group (see [GroupLinks]); other links are ignored. Called by each
 * launcher: Android's `MainActivity` with its intent's data, iOS's `onOpenURL` (as
 * `IncomingLinksKt.openLink(url:)`) and the web app with the page's address.
 */
fun openLink(url: String) = IncomingLinks.send(url)
