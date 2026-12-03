package io.github.gianpamx.koko.sharing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GroupLinksTest {
  private val links = GroupLinks("koko.web.app")

  @Test
  fun linksToTheGroupsJoinPage() {
    assertEquals("https://koko.web.app/join/aB3dE", links.linkTo("aB3dE"))
  }

  @Test
  fun findsTheGroupInAJoinLinkFromAnyHost() {
    assertEquals("aB3dE", links.groupIdInLink("https://koko.web.app/join/aB3dE"))
    assertEquals("aB3dE", links.groupIdInLink("http://localhost:8080/join/aB3dE?utm=x"))
    assertNull(links.groupIdInLink("https://koko.web.app/"))
    assertNull(links.groupIdInLink("aB3dE"))
  }

  @Test
  fun findsTheGroupInWhatWasPasted() {
    assertEquals("aB3dE", links.groupIdIn("Join “Trip” on Koko: https://koko.web.app/join/aB3dE"))
    assertEquals("aB3dE", links.groupIdIn("  aB3dE \n"))
    assertNull(links.groupIdIn(""))
    assertNull(links.groupIdIn("not a link"))
  }
}
