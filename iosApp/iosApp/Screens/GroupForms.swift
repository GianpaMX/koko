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
    var participantsFootnote: String
    var meTitle: String
    var meBody: String
    @ViewBuilder var footer: () -> Footer
    @State private var nameVisited = false

    var body: some View {
        FormColumn {
            VStack(spacing: 16) {
                IconTile(symbol: values.icon.symbol, size: 96, iconSize: 48, cornerRadius: 28)
                HStack(spacing: 6) {
                    ForEach(GroupIcon.allCases, id: \.self) { icon in
                        let selected = icon == values.icon
                        Button { values.icon = icon } label: {
                            KIcon(icon.symbol, size: 22)
                                .foregroundStyle(selected ? K.onPrimary : K.onSurfaceVariant)
                                .frame(maxWidth: .infinity, minHeight: 40)
                                .background(selected ? K.primary : K.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 12))
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(icon.label)
                        .accessibilityAddTraits(selected ? .isSelected : [])
                    }
                }
            }
            .frame(maxWidth: .infinity)

            VStack(spacing: 16) {
                KokoTextField(
                    label: L10n.t(.group_form_name),
                    text: $values.name,
                    error: nameVisited && values.name.trimmingCharacters(in: .whitespaces).isEmpty ? L10n.t(.group_form_name_required) : nil
                )
                .onChange(of: values.name) { nameVisited = true }
                KokoTextField(
                    label: L10n.t(.group_form_description),
                    text: $values.description,
                    placeholder: L10n.t(.group_form_description_placeholder),
                    helper: L10n.t(.group_form_optional)
                )
                KokoMenuField(label: L10n.t(.group_form_currency), selection: $values.currency, options: Currency.all.map(\.code)) { code in
                    let currency = Currency.byCode(code)
                    return L10n.t(.group_form_currency_option, currency?.symbol ?? code, code, currency?.name ?? code)
                }
            }

            participants
            me
            footer()
        }
    }

    private var participants: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(L10n.t(.group_form_participants)).font(.kokoTitleSmall).foregroundStyle(K.primary)
                Spacer()
                Text(L10n.t(.group_form_participants_hint)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
            }
            .padding(.bottom, 4)
            ForEach(values.members) { member in
                HStack(spacing: 16) {
                    Button { values.cycleColor(member.key) } label: {
                        ParticipantAvatar(initials: Bridge.initialsOf(member.name), color: member.color, size: 40, borderWidth: 0)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L10n.t(.group_form_change_color, member.name))
                    HStack(spacing: 8) {
                        Text(member.name).font(.kokoBody).foregroundStyle(K.onSurface).lineLimit(1)
                        if member.key == values.meKey {
                            Text(L10n.t(.group_form_you))
                                .font(.system(size: 11, weight: .medium))
                                .padding(.horizontal, 8)
                                .frame(height: 20)
                                .foregroundStyle(K.onPrimaryContainer)
                                .background(K.primaryContainer, in: Capsule())
                        }
                    }
                    Spacer(minLength: 0)
                    if member.locked {
                        KIcon("lock", size: 18)
                            .foregroundStyle(K.onSurfaceVariant)
                            .frame(width: 48, height: 48)
                            .accessibilityHidden(false)
                            .accessibilityLabel(L10n.t(.group_form_participant_locked))
                    } else {
                        IconButton(symbol: "xmark", label: L10n.t(.group_form_remove_participant, member.name)) {
                            values.remove(member.key)
                        }
                    }
                }
                .frame(minHeight: 56)
            }
            HStack(alignment: .bottom, spacing: 12) {
                KokoTextField(
                    label: L10n.t(.group_form_add_participant),
                    text: $values.draftName,
                    placeholder: L10n.t(.group_form_add_participant_placeholder),
                    onSubmit: { values.addDraft() }
                ) {
                    ParticipantAvatar(initials: Bridge.initialsOf(values.draftName), color: GroupFormValues.nextColor(values.members.count), size: 32, borderWidth: 0)
                }
                Button { values.addDraft() } label: {
                    KIcon("person.badge.plus")
                        .foregroundStyle(K.onSecondaryContainer)
                        .frame(width: 56, height: 56)
                        .background(K.secondaryContainer, in: RoundedRectangle(cornerRadius: 16))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L10n.t(.group_form_add_participant))
            }
            Text(participantsFootnote).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).padding(.horizontal, 16).padding(.top, 4)
        }
    }

    private var me: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top, spacing: 12) {
                KIcon("person.crop.circle").foregroundStyle(K.primary)
                VStack(alignment: .leading, spacing: 2) {
                    Text(meTitle).font(.kokoTitleMedium)
                    Text(meBody).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                }
            }
            if !values.members.isEmpty {
                FlowLayout {
                    ForEach(values.members) { member in
                        KokoChip(label: member.name.firstName, selected: member.key == values.meKey) {
                            values.meKey = member.key
                        } leading: {
                            ParticipantAvatar(initials: Bridge.initialsOf(member.name), color: member.color, size: 24, borderWidth: 0)
                        }
                    }
                }
                .padding(.leading, 36)
            }
            if values.meIndex == nil {
                Text(L10n.t(.group_form_not_on_list)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).padding(.leading, 36)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(K.surfaceContainerLow, in: RoundedRectangle(cornerRadius: 16))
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

    private var canCreate: Bool {
        !values.name.trimmingCharacters(in: .whitespaces).isEmpty && values.meIndex != nil && !saving
    }

    var body: some View {
        VStack(spacing: 0) {
            if let error { Text(error).font(.kokoBodySmall).foregroundStyle(K.error).padding(.horizontal, 16) }
            GroupFormContent(
                values: $values,
                participantsFootnote: L10n.t(.new_group_add_later),
                meTitle: L10n.t(.new_group_who_are_you),
                meBody: L10n.t(.new_group_who_are_you_body)
            ) { EmptyView() }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.new_group_title), actionLabel: L10n.t(.new_group_create), actionEnabled: canCreate,
                        onClose: { router.sheet = nil }, onAction: { Task { await create() } })
        }
        .kokoNavigationBar()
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
        guard canCreate, let meIndex = values.meIndex else { return }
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

    private var canSave: Bool {
        guard let values else { return false }
        return !values.name.trimmingCharacters(in: .whitespaces).isEmpty && values.meIndex != nil && !busy
    }

    var body: some View {
        SwiftUI.Group {
            if let binding = Binding($values) {
                VStack(spacing: 0) {
                    if let error { Text(error).font(.kokoBodySmall).foregroundStyle(K.error).padding(.horizontal, 16) }
                    GroupFormContent(
                        values: binding,
                        participantsFootnote: L10n.t(.edit_group_locked_note),
                        meTitle: L10n.t(.edit_group_you_are),
                        meBody: L10n.t(.edit_group_you_are_body)
                    ) { footer }
                }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.edit_group_title), actionLabel: L10n.t(.edit_group_save), actionEnabled: canSave,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
        }
        .kokoNavigationBar()
        .task { await load() }
        .confirmDelete($deleteVisible, title: L10n.t(.edit_group_delete_title, groupName), message: L10n.t(.edit_group_delete_body),
                       confirm: L10n.t(.edit_group_delete_confirm), dismiss: L10n.t(.edit_group_delete_cancel)) {
            Task { await delete() }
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
        VStack(alignment: .leading, spacing: 24) {
            if isOwner {
                VStack(alignment: .leading, spacing: 8) {
                    Text(L10n.t(.edit_group_access)).font(.kokoTitleSmall).foregroundStyle(K.onSurfaceVariant)
                    Text(L10n.t(.edit_group_access_body)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                    AccessList(groupId: groupId) { memberToRemove = $0 }
                    Button {
                        resetVisible = true
                        wasReset = false
                    } label: {
                        Label { Text(L10n.t(.edit_group_reset_link)) } icon: { KIcon("link", size: 18) }
                    }
                    .buttonStyle(.kokoOutlined)
                    if wasReset {
                        Text(L10n.t(.edit_group_reset_done)).font(.kokoCaption).foregroundStyle(K.primary)
                    }
                }
            }
            Button { deleteVisible = true } label: {
                Label { Text(L10n.t(.edit_group_delete)) } icon: { KIcon("trash", size: 18) }
            }
            .buttonStyle(KokoButtonStyle(kind: .danger))
            .overlay(Capsule().strokeBorder(K.outline))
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
        guard let values, canSave, let meIndex = values.meIndex else { return }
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
        VStack(spacing: 0) {
            ForEach(members.value ?? [], id: \.member.uid) { memberRow($0) }
        }
        .live(members, id: groupId) { Bridge.groupMembers(groupId) }
    }

    private func memberRow(_ entry: GroupMember) -> some View {
        let name = entry.participant?.name
        let display = name.map { entry.member.isMe ? L10n.t(.edit_group_access_you, $0) : $0 } ?? L10n.t(.edit_group_access_unknown)
        return HStack(spacing: 12) {
            if let participant = entry.participant {
                ParticipantAvatar(participant, size: 32, borderWidth: 0)
            } else {
                ParticipantAvatar(initials: "?", color: .gray, size: 32, borderWidth: 0)
            }
            Text(display).font(.kokoBody).foregroundStyle(entry.participant != nil ? K.onSurface : K.onSurfaceVariant)
            Spacer(minLength: 0)
            if !entry.member.isMe {
                IconButton(symbol: "minus.circle", label: L10n.t(.edit_group_access_remove), color: K.error) {
                    onRemove(entry)
                }
            }
        }
        .frame(minHeight: 48)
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
