package io.github.gianpamx.koko.domain.repository

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import kotlinx.coroutines.flow.Flow

/**
 * Where groups come from. Implemented outside the domain. It knows
 * nothing about expenses: totals and who has expenses come from [ExpenseRepository]. Each group's
 * [Group.meParticipantId] comes from [MeParticipantRepository], which is kept on the device.
 *
 * Only a group's [Member]s can read or change it. Whoever creates a group is its first member and
 * its owner; anyone else becomes a member by joining with its [Group.inviteToken].
 *
 * Every write takes the [ActivityEvent] it goes down as in the group's history, stored along with it:
 * both or neither. Null where nothing anyone would look for changed.
 */
interface GroupRepository {
  /**
   * Emits every group this device lists (those it has a "me" for in [MeParticipantRepository]), and
   * again whenever any of them changes.
   */
  fun observeGroups(): Flow<List<Group>>

  /**
   * Emits the group with [id], whether or not this device lists it (a group opened from a link has
   * no "me" yet), and again whenever it changes; null while there's no such group.
   */
  fun observeGroup(id: String): Flow<Group?>

  /** The group with [id], or null if there's none. */
  suspend fun getGroup(id: String): Group?

  /**
   * Stores a new group, owned by the person using the app, who becomes its first member (as
   * [Group.meParticipantId]). It gets a new [Group.inviteToken].
   */
  suspend fun createGroup(group: Group, event: ActivityEvent)

  /** Replaces the stored group that has the same id. */
  suspend fun updateGroup(group: Group, event: ActivityEvent?)

  /**
   * Adds [participant] at the end of group [groupId]'s participants without touching the rest of
   * the group, so it doesn't undo changes someone else made on another device meanwhile.
   */
  suspend fun addParticipant(groupId: String, participant: Participant, event: ActivityEvent)

  /**
   * Makes the person using the app a member of group [groupId], if [inviteToken] is the group's
   * current one. Unlike the other writes it waits for the server, which is the one that checks.
   */
  suspend fun joinGroup(groupId: String, inviteToken: String, event: ActivityEvent): JoinResult

  /** Records on the person using the app's membership of group [groupId] that they're [participantId]. */
  suspend fun setMyParticipant(groupId: String, participantId: String, event: ActivityEvent?)

  /** Emits who has access to group [groupId], and again whenever that changes. */
  fun observeMembers(groupId: String): Flow<List<Member>>

  /** Takes away [uid]'s access to group [groupId]. Only its owner may. */
  suspend fun removeMember(groupId: String, uid: String, event: ActivityEvent)

  /** Gives group [groupId] a new invite token, so links shared before stop working. Only its owner may. */
  suspend fun resetInvite(groupId: String, event: ActivityEvent)

  /** Gives up the person using the app's access to group [groupId]; it takes a new link to come back. */
  suspend fun leaveGroup(groupId: String, event: ActivityEvent)
}
