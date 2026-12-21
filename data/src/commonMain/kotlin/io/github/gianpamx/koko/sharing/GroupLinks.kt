package io.github.gianpamx.koko.sharing

/** What a join link carries: the group, and the invite token that lets someone in. */
data class Invite(val groupId: String, val token: String)

/**
 * The links that share a group: `https://<host>/join/<groupId>/<inviteToken>`. Only the group's
 * members can read it; the link's token makes whoever opens it one, until the group's owner resets
 * it. On a device without the app the link opens the web app, which is hosted at [host].
 */
class GroupLinks(private val host: String) {
  /** The link that shares group [groupId] with its current [inviteToken]. */
  fun linkTo(groupId: String, inviteToken: String): String = "https://$host/join/$groupId/$inviteToken"

  /** The web app's page at [path] (such as `privacy/`, the privacy policy). */
  fun webPage(path: String): String = "https://$host/${path.removePrefix("/")}"

  /**
   * The invite in a link the app was opened with, from any host, or in what someone pasted (a
   * message with a link in it). Null if there's no join link in it.
   */
  fun inviteIn(text: String): Invite? =
    JoinPath.find(text)?.let { Invite(groupId = it.groupValues[1], token = it.groupValues[2]) }

  private companion object {
    /** Firestore auto-ids, which both parts are, are letters and digits. */
    val JoinPath = Regex("/join/([A-Za-z0-9]+)/([A-Za-z0-9]+)")
  }
}
