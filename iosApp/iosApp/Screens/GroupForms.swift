import SwiftUI

/// New group and Edit group share this form: icon, name, description, currency, people, and who
/// this device is among them. React's `GroupForms.tsx`, Compose's `groupform/`.
struct GroupFormValues {
    struct Member: Identifiable, Hashable {
        var key: Int
        var id: String?
        var name: String
        var color: AvatarColorName
        var locked: Bool
        var identity: Int { key }
    }

    var icon: GroupIcon = .landscape
    var name = ""
    var description = ""
    var currency = "MXN"
    var members: [Member] = []
    var draftName = ""
    var meKey: Int?

    var meIndex: Int? { members.firstIndex { $0.key == meKey } }

    static func nextColor(_ index: Int) -> AvatarColorName {
        AvatarColorName.allCases[index % AvatarColorName.allCases.count]
    }

    mutating func addDraft() {
        let name = draftName.trimmingCharacters(in: .whitespaces)
        guard !name.isEmpty else { return }
        members.append(Member(key: (members.map(\.key).max() ?? 0) + 1, id: nil, name: name,
                              color: Self.nextColor(members.count), locked: false))
        // While nobody is "me", the one added is: people are asked to add themselves first.
        if meKey == nil { meKey = members.last?.key }
        draftName = ""
    }

    mutating func remove(_ key: Int) {
        guard let member = members.first(where: { $0.key == key }), !member.locked else { return }
        members.removeAll { $0.key == key }
        if meKey == key { meKey = nil }
    }

    mutating func cycleColor(_ key: Int) {
        guard let index = members.firstIndex(where: { $0.key == key }) else { return }
        let all = AvatarColorName.allCases
        let current = all.firstIndex(of: members[index].color) ?? 0
        members[index].color = all[(current + 1) % all.count]
    }
}

private struct GroupFormContent<Footer: View>: View {
    @Binding var values: GroupFormValues
    var error: String?
    var participantsFootnote: String
    var meTitle: String
    var meBody: String
    /// How many times Create/Save was tapped with something missing; from the first, it's marked.
    var failedSubmits: Int
    @ViewBuilder var footer: () -> Footer
    @State private var nameVisited = false
    @FocusState private var nameFocused: Bool

    private var nameMissing: Bool { failedSubmits > 0 && values.name.trimmingCharacters(in: .whitespaces).isEmpty }
    private var meMissing: Bool { failedSubmits > 0 && values.meIndex == nil }

    var body: some View {
        ScrollViewReader { proxy in
            form
                // On every such tap, bring what's missing into view: the name first, then "Who are you?".
                .onChange(of: failedSubmits) {
                    if nameMissing {
                        nameFocused = true
                    } else if meMissing {
                        withAnimation { proxy.scrollTo(MeSectionID.me, anchor: .center) }
                    }
                }
        }
    }

    private enum MeSectionID { case me }

    private var form: some View {
        Form {
            Section {
                VStack(spacing: 16) {
                    IconTile(symbol: values.icon.symbol, size: 88, iconSize: 44, cornerRadius: 20)
                    HStack(spacing: 6) {
                        ForEach(GroupIcon.allCases, id: \.self) { icon in
                            let selected = icon == values.icon
                            Button { values.icon = icon } label: {
                                Image(systemName: icon.symbol)
                                    .font(.body)
                                    .foregroundStyle(selected ? Color(.systemBackground) : Color.secondary)
                                    .frame(maxWidth: .infinity, minHeight: 36)
                                    .background(selected ? Color.accentColor : Color(.tertiarySystemFill),
                                                in: RoundedRectangle(cornerRadius: 8, style: .continuous))
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(icon.label)
                            .accessibilityAddTraits(selected ? .isSelected : [])
                        }
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8)
            } footer: {
                if let error { Text(error).foregroundStyle(.red) }
            }

            Section {
                TextField(L10n.t(.group_form_name), text: $values.name)
                    .focused($nameFocused)
                    .onChange(of: values.name) { nameVisited = true }
                TextField(L10n.t(.group_form_description), text: $values.description, prompt: Text(L10n.t(.group_form_description_placeholder)))
                ChoiceRow(
                    title: L10n.t(.group_form_currency),
                    options: Currency.all.map(\.code),
                    selection: $values.currency,
                    value: { $0 },
                    label: { code in
                        let currency = Currency.byCode(code)
                        return L10n.t(.group_form_currency_option, currency?.symbol ?? code, code, currency?.name ?? code)
                    }
                )
            } footer: {
                if (nameVisited || nameMissing) && values.name.trimmingCharacters(in: .whitespaces).isEmpty {
                    Text(L10n.t(.group_form_name_required)).foregroundStyle(.red)
                }
            }

            participants
            me
            footer()
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var participants: some View {
        Section {
            ForEach(values.members) { member in
                HStack(spacing: 12) {
                    Button { values.cycleColor(member.key) } label: {
                        ParticipantAvatar(initials: Bridge.initialsOf(member.name), color: member.color, size: 32, borderWidth: 0)
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel(L10n.t(.group_form_change_color, member.name))
                    Text(member.name).lineLimit(1)
                    if member.key == values.meKey {
                        Text(L10n.t(.group_form_you))
                            .font(.caption.weight(.medium))
                            .foregroundStyle(.secondary)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(Color(.tertiarySystemFill), in: Capsule())
                    }
                    Spacer(minLength: 0)
                    if member.locked {
                        Image(systemName: "lock")
                            .foregroundStyle(.secondary)
                            .accessibilityLabel(L10n.t(.group_form_participant_locked))
                    }
                }
                .deleteDisabled(member.locked)
            }
            .onDelete { offsets in
                for key in offsets.map({ values.members[$0].key }) { values.remove(key) }
            }
            HStack(spacing: 12) {
                ParticipantAvatar(initials: Bridge.initialsOf(values.draftName), color: GroupFormValues.nextColor(values.members.count), size: 32, borderWidth: 0)
                    .opacity(values.draftName.trimmingCharacters(in: .whitespaces).isEmpty ? 0.4 : 1)
                TextField(L10n.t(.group_form_add_participant), text: $values.draftName, prompt: Text(L10n.t(.group_form_add_participant_placeholder)))
                    .submitLabel(.next)
                    .onSubmit { values.addDraft() }
                Button { values.addDraft() } label: {
                    Image(systemName: "plus.circle.fill").font(.title3)
                }
                .buttonStyle(.borderless)
                .disabled(values.draftName.trimmingCharacters(in: .whitespaces).isEmpty)
                .accessibilityLabel(L10n.t(.group_form_add_participant))
            }
        } header: {
            Text(L10n.t(.group_form_participants))
        } footer: {
            VStack(alignment: .leading, spacing: 4) {
                Text(L10n.t(.group_form_participants_hint))
                Text(participantsFootnote)
            }
        }
    }

    private var me: some View {
        Section {
            ForEach(values.members) { member in
                Button { values.meKey = member.key } label: {
                    HStack(spacing: 12) {
                        ParticipantAvatar(initials: Bridge.initialsOf(member.name), color: member.color, size: 28, borderWidth: 0)
                        Text(member.name).foregroundStyle(Color.primary).lineLimit(1)
                        Spacer()
                        Checkmark(shown: member.key == values.meKey)
                    }
                }
                .accessibilityAddTraits(member.key == values.meKey ? .isSelected : [])
            }
        } header: {
            Text(meTitle)
        } footer: {
            VStack(alignment: .leading, spacing: 4) {
                Text(meBody)
                if meMissing {
                    Text(L10n.t(.group_form_me_required)).foregroundStyle(.red)
                } else if values.meIndex == nil {
                    Text(L10n.t(.group_form_not_on_list))
                }
            }
        }
        .id(MeSectionID.me)
    }
}

struct NewGroupScreen: View {
    var template: GroupTemplate?
    @Environment(Router.self) private var router
    @Environment(AppModel.self) private var app
    @State private var values = GroupFormValues()
    @State private var started = false
    @State private var saving = false
    @State private var error: String?
    @State private var failedSubmits = 0

    var body: some View {
        GroupFormContent(
                values: $values,
                error: error,
                participantsFootnote: L10n.t(.new_group_add_later),
                meTitle: L10n.t(.new_group_who_are_you),
                meBody: L10n.t(.new_group_who_are_you_body),
                failedSubmits: failedSubmits
            ) { EmptyView() }
        .toolbar {
            FormToolbar(title: L10n.t(.new_group_title), actionLabel: L10n.t(.new_group_create), actionEnabled: !saving,
                        onClose: { router.sheet = nil }, onAction: { Task { await create() } })
        }
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            guard !started else { return }
            started = true
            if let template {
                values.icon = template.icon
                values.name = template.title
            }
            values.currency = Currency.byCode(app.defaultCurrency) != nil ? app.defaultCurrency : "MXN"
        }
    }

    private func create() async {
        guard !saving else { return }
        guard !values.name.trimmingCharacters(in: .whitespaces).isEmpty, let meIndex = values.meIndex else {
            failedSubmits += 1
            return
        }
        saving = true
        error = nil
        do {
            let group = try await Bridge.createGroup(NewGroupInput(
                name: values.name, description: values.description, icon: values.icon, currency: values.currency,
                participants: values.members.map { NewParticipantInput(name: $0.name, color: $0.color) }, meIndex: meIndex
            ))
            router.sheet = nil
            router.openGroup(group.id)
        } catch {
            print("Could not create group: \(error)")
            saving = false
            self.error = L10n.t(.error_generic)
        }
    }
}

struct EditGroupScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @State private var values: GroupFormValues?
    @State private var groupName = ""
    @State private var isOwner = false
    @State private var busy = false
    @State private var error: String?
    @State private var memberToRemove: GroupMember?
    @State private var resetVisible = false
    @State private var wasReset = false
    @State private var deleteVisible = false
    @State private var failedSubmits = 0

    var body: some View {
        SwiftUI.Group {
            if let binding = Binding($values) {
                GroupFormContent(
                        values: binding,
                        error: error,
                        participantsFootnote: L10n.t(.edit_group_locked_note),
                        meTitle: L10n.t(.edit_group_you_are),
                        meBody: L10n.t(.edit_group_you_are_body),
                        failedSubmits: failedSubmits
                    ) { footer }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.edit_group_title), actionLabel: L10n.t(.edit_group_save), actionEnabled: values != nil && !busy,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
        }
        .navigationBarTitleDisplayMode(.inline)
        .task { await load() }
        .confirmationDialog(L10n.t(.edit_group_delete_title, groupName), isPresented: $deleteVisible, titleVisibility: .visible) {
            Button(L10n.t(.edit_group_delete_confirm), role: .destructive) { Task { await delete() } }
            Button(L10n.t(.edit_group_delete_cancel), role: .cancel) {}
        } message: {
            Text(L10n.t(.edit_group_delete_body))
        }
        .confirmDelete(removeShown, title: L10n.t(.edit_group_access_remove_title, memberToRemove?.participant?.name ?? L10n.t(.edit_group_access_remove_someone)),
                       message: L10n.t(.edit_group_access_remove_body), confirm: L10n.t(.edit_group_access_remove_confirm),
                       dismiss: L10n.t(.edit_group_access_cancel)) {
            Task { await remove() }
        }
        .alert(L10n.t(.edit_group_reset_title), isPresented: $resetVisible) {
            Button(L10n.t(.edit_group_access_cancel), role: .cancel) {}
            Button(L10n.t(.edit_group_reset_confirm)) { Task { await reset() } }
        } message: {
            Text(L10n.t(.edit_group_reset_body))
        }
    }

    private var removeShown: Binding<Bool> {
        Binding(get: { memberToRemove != nil }, set: { if !$0 { memberToRemove = nil } })
    }

    @ViewBuilder
    private var footer: some View {
        if isOwner {
            Section {
                AccessList(groupId: groupId) { memberToRemove = $0 }
                Button(L10n.t(.edit_group_reset_link)) {
                    resetVisible = true
                    wasReset = false
                }
            } header: {
                Text(L10n.t(.edit_group_access))
            } footer: {
                VStack(alignment: .leading, spacing: 4) {
                    Text(L10n.t(.edit_group_access_body))
                    if wasReset { Text(L10n.t(.edit_group_reset_done)).foregroundStyle(.tint) }
                }
            }
        }
        Section {
            Button(L10n.t(.edit_group_delete), role: .destructive) { deleteVisible = true }
                .frame(maxWidth: .infinity)
                .disabled(busy)
        }
    }

    private func load() async {
        guard values == nil else { return }
        do {
            guard let editable = try await Bridge.getGroupForEdit(groupId) else {
                router.sheet = nil
                return
            }
            let group = editable.group
            let formMembers = group.participants.enumerated().map { index, participant in
                GroupFormValues.Member(key: index + 1, id: participant.id, name: participant.name, color: participant.color,
                                       locked: editable.lockedParticipantIds.contains(participant.id))
            }
            groupName = group.name
            isOwner = group.isOwner
            values = GroupFormValues(
                icon: group.icon, name: group.name, description: group.description,
                currency: Currency.byCode(group.currency) != nil ? group.currency : "MXN",
                members: formMembers, meKey: formMembers.first { $0.id == group.meParticipantId }?.key
            )
        } catch {
            print("Could not load group for edit: \(error)")
            router.sheet = nil
        }
    }

    private func save() async {
        guard let values, !busy else { return }
        guard !values.name.trimmingCharacters(in: .whitespaces).isEmpty, let meIndex = values.meIndex else {
            failedSubmits += 1
            return
        }
        busy = true
        error = nil
        do {
            _ = try await Bridge.updateGroup(GroupEditInput(
                id: groupId, name: values.name, description: values.description, icon: values.icon, currency: values.currency,
                participants: values.members.map { EditedParticipantInput(id: $0.id, name: $0.name, color: $0.color) }, meIndex: meIndex
            ))
            router.sheet = nil
        } catch {
            print("Could not update group: \(error)")
            busy = false
            self.error = L10n.t(.error_generic)
        }
    }

    private func delete() async {
        busy = true
        do {
            try await Bridge.deleteGroup(groupId)
            router.sheet = nil
            router.closeGroup()
        } catch {
            print("Could not delete group: \(error)")
            busy = false
            self.error = L10n.t(.error_generic)
        }
    }

    private func reset() async {
        do {
            try await Bridge.resetInviteLink(groupId)
            wasReset = true
        } catch {
            print("Could not reset invite link: \(error)")
            self.error = L10n.t(.error_generic)
        }
    }

    private func remove() async {
        guard let target = memberToRemove else { return }
        memberToRemove = nil
        do {
            try await Bridge.removeMember(groupId, uid: target.member.uid)
        } catch {
            print("Could not remove member: \(error)")
            self.error = L10n.t(.error_generic)
        }
    }
}


/// The people with access to a group, which only its owner sees.
private struct AccessList: View {
    var groupId: String
    var onRemove: (GroupMember) -> Void
    @State private var members = Live<[GroupMember]>()

    var body: some View {
        ForEach(members.value ?? [], id: \.member.uid) { memberRow($0) }
            .live(members, id: groupId) { Bridge.groupMembers(groupId) }
    }

    private func memberRow(_ entry: GroupMember) -> some View {
        let name = entry.participant?.name
        let display = name.map { entry.member.isMe ? L10n.t(.edit_group_access_you, $0) : $0 } ?? L10n.t(.edit_group_access_unknown)
        return HStack(spacing: 12) {
            if let participant = entry.participant {
                ParticipantAvatar(participant, size: 28, borderWidth: 0)
            } else {
                ParticipantAvatar(initials: "?", color: .gray, size: 28, borderWidth: 0)
            }
            Text(display).foregroundStyle(entry.participant != nil ? Color.primary : Color.secondary)
            Spacer(minLength: 0)
            if !entry.member.isMe {
                Button { onRemove(entry) } label: {
                    Image(systemName: "minus.circle.fill").font(.title3).foregroundStyle(.red)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel(L10n.t(.edit_group_access_remove))
            }
        }
        .swipeActions(edge: .trailing) {
            if !entry.member.isMe {
                Button(L10n.t(.edit_group_access_remove_confirm), role: .destructive) { onRemove(entry) }
            }
        }
        .contextMenu {
            if !entry.member.isMe {
                Button(L10n.t(.edit_group_access_remove), systemImage: "person.badge.minus", role: .destructive) { onRemove(entry) }
            }
        }
    }
}

#Preview("New group") {
    NavigationStack { NewGroupScreen(template: .trip) }
        .environment(Router())
        .environment(AppModel())
}

#Preview("New group, dark") {
    NavigationStack { NewGroupScreen(template: nil) }
        .environment(Router())
        .environment(AppModel())
        .preferredColorScheme(.dark)
}
