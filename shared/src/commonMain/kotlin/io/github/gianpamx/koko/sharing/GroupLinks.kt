package io.github.gianpamx.koko.sharing

/**
 * The links that share a group: `https://<host>/join/<groupId>`. A group's Firestore id is
 * unguessable, so whoever has the link can open the group, say who they are and add it to their
 * device. On a device without the app the link opens the web app, which is hosted at [host].
 */
class GroupLinks(private val host: String) {
  /** The link that shares group [groupId]. */
  fun linkTo(groupId: String): String = "https://$host/join/$groupId"

  /** The group a link the app was opened with points at, from any host; null if it's no join link. */
  fun groupIdInLink(url: String): String? = JoinPath.find(url)?.groupValues?.get(1)

  /**
   * The group in what someone pasted: a join link, a message with one in it, or just the group's
   * id. Null if it's none of those.
   */
  fun groupIdIn(input: String): String? {
    val text = input.trim()
    return groupIdInLink(text) ?: text.takeIf { GroupId.matches(it) }
  }

  private companion object {
    /** Firestore auto-ids are letters and digits. */
    val GroupId = Regex("[A-Za-z0-9]+")
    val JoinPath = Regex("/join/([A-Za-z0-9]+)")
  }
}
