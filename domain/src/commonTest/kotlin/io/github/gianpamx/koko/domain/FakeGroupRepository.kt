package io.github.gianpamx.koko.domain

import io.github.gianpamx.koko.domain.entity.ActivityEvent
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.JoinResult
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Keeps groups in memory like the real repository does, and records every write so tests can assert on it. */
class FakeGroupRepository(groups: List<Group> = emptyList()) : GroupRepository {
  val groups = MutableStateFlow(groups)

  /** What the writes went down as in the history, oldest first. */
  val events = mutableListOf<ActivityEvent>()
  val created = mutableListOf<Group>()
  val updated = mutableListOf<Group>()
  val deleted = mutableListOf<String>()
  val addedParticipants = mutableListOf<Pair<String, Participant>>()

  /** Members by groupId. */
  val members = MutableStateFlow<Map<String, List<Member>>>(emptyMap())

  /** What [joinGroup] answers; it also adds "me" as a member when it's [JoinResult.Joined]. */
  var joinResult = JoinResult.Joined
  val joined = mutableListOf<Pair<String, String>>()
  val myParticipants = mutableListOf<Pair<String, String>>()
  val removedMembers = mutableListOf<Pair<String, String>>()
  val resetInvites = mutableListOf<String>()
  val left = mutableListOf<String>()

  /** Like the real repository, only the groups this device has a "me" for. */
  override fun observeGroups() = groups.map { list -> list.filter { it.meParticipantId != null } }

  override fun observeGroup(id: String) = groups.map { list -> list.firstOrNull { it.id == id } }

  override suspend fun getGroup(id: String) = groups.value.firstOrNull { it.id == id }

  override suspend fun createGroup(group: Group, event: ActivityEvent) {
    events += event
    created += group
    groups.update { it + group }
  }

  override suspend fun updateGroup(group: Group, event: ActivityEvent?) {
    event?.let { events += it }
    updated += group
    groups.update { list -> list.map { if (it.id == group.id) group else it } }
  }

  override suspend fun addParticipant(groupId: String, participant: Participant, event: ActivityEvent) {
    events += event
    addedParticipants += groupId to participant
    groups.update { list ->
      list.map { if (it.id == groupId) it.copy(participants = it.participants + participant) else it }
    }
  }

  override suspend fun joinGroup(groupId: String, inviteToken: String, event: ActivityEvent): JoinResult {
    events += event
    joined += groupId to inviteToken
    if (joinResult == JoinResult.Joined) {
      members.update { it + (groupId to (it[groupId].orEmpty() + Member(MyUid, null, isMe = true))) }
    }
    return joinResult
  }

  override suspend fun setMyParticipant(groupId: String, participantId: String, event: ActivityEvent?) {
    event?.let { events += it }
    myParticipants += groupId to participantId
    members.update { all ->
      all + (groupId to all[groupId].orEmpty().map { if (it.isMe) it.copy(participantId = participantId) else it })
    }
  }

  override fun observeMembers(groupId: String) = members.map { it[groupId].orEmpty() }

  override suspend fun removeMember(groupId: String, uid: String, event: ActivityEvent) {
    events += event
    removedMembers += groupId to uid
    members.update { all -> all + (groupId to all[groupId].orEmpty().filterNot { it.uid == uid }) }
  }

  override suspend fun resetInvite(groupId: String, event: ActivityEvent) {
    events += event
    resetInvites += groupId
  }

  override suspend fun leaveGroup(groupId: String, event: ActivityEvent) {
    events += event
    left += groupId
    members.update { all -> all + (groupId to all[groupId].orEmpty().filterNot { it.isMe }) }
  }

  /** Makes the group disappear, as if it were deleted from storage. */
  fun deleteGroup(id: String) {
    deleted += id
    groups.update { list -> list.filterNot { it.id == id } }
  }
}

/** The uid [FakeGroupRepository] gives the person using the app. */
const val MyUid = "my-uid"
