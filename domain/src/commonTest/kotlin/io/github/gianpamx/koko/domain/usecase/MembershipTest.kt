package io.github.gianpamx.koko.domain.usecase

import io.github.gianpamx.koko.domain.FakeGroupRepository
import io.github.gianpamx.koko.domain.MyUid
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** JoinGroup, GetGroupMembers, RemoveMember and ResetInviteLink. */
class MembershipTest {
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val trip = Group("trip", "Trip", "", GroupIcon.Landscape, "MXN", listOf(ana, luis), ana.id, isOwner = true)
  private val groups = FakeGroupRepository(listOf(trip))
  private val me = Member(MyUid, ana.id, isMe = true)
  private val other = Member("luis-uid", luis.id, isMe = false)
  private val newcomer = Member("new-uid", null, isMe = false)

  @Test
  fun joinGroupPassesTheTokenOnAndReportsTheOutcome() = runTest {
    assertEquals(JoinResult.Joined, JoinGroup(groups)("trip", "token"))
    assertEquals(listOf("trip" to "token"), groups.joined)

    groups.joinResult = JoinResult.InvalidInvite
    assertEquals(JoinResult.InvalidInvite, JoinGroup(groups)("trip", "old"))
  }

  @Test
  fun membersComeWithTheirParticipantsYouFirstThenInTheGroupsOrder() = runTest {
    groups.members.value = mapOf("trip" to listOf(newcomer, other, me))

    assertEquals(
      listOf(GroupMember(me, ana), GroupMember(other, luis), GroupMember(newcomer, null)),
      GetGroupMembers(groups)("trip").first(),
    )
  }

  @Test
  fun theOwnerCanRemoveSomeoneElse() = runTest {
    groups.members.value = mapOf("trip" to listOf(me, other))

    RemoveMember(groups)("trip", other.uid)

    assertEquals(listOf("trip" to other.uid), groups.removedMembers)
  }

  @Test
  fun nobodyRemovesThemselvesAndOnlyTheOwnerRemovesAnyone() = runTest {
    groups.members.value = mapOf("trip" to listOf(me, other))

    assertFailsWith<IllegalArgumentException> { RemoveMember(groups)("trip", MyUid) }
    assertFailsWith<IllegalArgumentException> { RemoveMember(groups)("trip", "stranger") }
    groups.groups.value = listOf(trip.copy(isOwner = false))
    assertFailsWith<IllegalArgumentException> { RemoveMember(groups)("trip", other.uid) }
    assertTrue(groups.removedMembers.isEmpty())
  }

  @Test
  fun onlyTheOwnerResetsTheLink() = runTest {
    ResetInviteLink(groups)("trip")
    assertEquals(listOf("trip"), groups.resetInvites)

    groups.groups.value = listOf(trip.copy(isOwner = false))
    assertFailsWith<IllegalArgumentException> { ResetInviteLink(groups)("trip") }
    assertFailsWith<IllegalArgumentException> { ResetInviteLink(groups)("nope") }
    assertEquals(listOf("trip"), groups.resetInvites)
  }
}
