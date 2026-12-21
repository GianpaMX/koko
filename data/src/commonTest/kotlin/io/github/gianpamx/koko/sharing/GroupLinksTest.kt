package io.github.gianpamx.koko.sharing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GroupLinksTest {
  private val links = GroupLinks("koko.web.app")

  @Test
  fun linksToTheGroupsJoinPageWithItsToken() {
    assertEquals("https://koko.web.app/join/aB3dE/t0K3n", links.linkTo("aB3dE", "t0K3n"))
  }

  @Test
  fun linksToTheWebAppsPages() {
    assertEquals("https://koko.web.app/privacy/es/", links.webPage("privacy/es/"))
    assertEquals("https://koko.web.app/privacy/", links.webPage("/privacy/"))
  }

  @Test
  fun findsTheInviteInAJoinLinkFromAnyHost() {
    assertEquals(Invite("aB3dE", "t0K3n"), links.inviteIn("https://koko.web.app/join/aB3dE/t0K3n"))
    assertEquals(Invite("aB3dE", "t0K3n"), links.inviteIn("http://localhost:8080/join/aB3dE/t0K3n?utm=x"))
  }

  @Test
  fun findsTheInviteInWhatWasPasted() {
    assertEquals(Invite("aB3dE", "t0K3n"), links.inviteIn("Join “Trip” on Koko: https://koko.web.app/join/aB3dE/t0K3n\n"))
  }

  @Test
  fun needsBothTheGroupAndTheToken() {
    // Links from before invites carried only the group, which no longer lets anyone in.
    assertNull(links.inviteIn("https://koko.web.app/join/aB3dE"))
    assertNull(links.inviteIn("aB3dE"))
    assertNull(links.inviteIn("https://koko.web.app/"))
    assertNull(links.inviteIn(""))
  }
}
