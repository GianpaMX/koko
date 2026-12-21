import SwiftUI

/// The group list, as cards: one column on phones, two in phone landscape (no large title) and on
/// tablets. On wide windows `GroupsSidebar` is the list instead, beside the open group.
struct GroupsScreen: View {
    var layout: WindowLayout
    var summaries: [GroupSummary]
    var onGroup: (String) -> Void
    var onNewGroup: () -> Void
    var onJoin: () -> Void
    var onSettings: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                KokoLogo()
                Spacer()
                IconButton(symbol: "link", label: L10n.t(.groups_join), action: onJoin)
                IconButton(symbol: "gearshape", label: L10n.t(.settings_title), action: onSettings)
            }
            .padding(.leading, 16)
            .padding(.trailing, 4)
            .frame(height: 56)
            list
        }
        .background(K.surface)
        .toolbar(.hidden, for: .navigationBar)
    }

    private var list: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                if layout != .landscape {
                    Text(L10n.t(.groups_title))
                        .font(.kokoHeadlineLarge)
                        .foregroundStyle(K.onSurface)
                        .padding(.top, 4)
                        .padding(.bottom, 20)
                }
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 12), count: layout == .phone ? 1 : 2), spacing: 12) {
                    ForEach(Array(summaries.enumerated()), id: \.element.id) { index, summary in
                        GroupCard(summary: summary, index: index) { onGroup(summary.group.id) }
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 104)
        }
        .background(K.surface)
        .overlay(alignment: .bottomTrailing) {
            Fab(symbol: "person.2.badge.plus", title: L10n.t(.groups_new_group), action: onNewGroup).padding(16)
        }
    }
}

private struct GroupCard: View {
    var summary: GroupSummary
    var index: Int
    var action: () -> Void
    @Environment(\.money) private var money

    var body: some View {
        let group = summary.group
        let (bg, fg) = tileColors(index)
        Button(action: action) {
            VStack(alignment: .leading, spacing: 16) {
                HStack(spacing: 16) {
                    IconTile(symbol: group.icon.symbol, container: bg, content: fg)
                    VStack(alignment: .leading, spacing: 2) {
                        HStack(spacing: 6) {
                            Text(group.name).font(.kokoTitleMedium).foregroundStyle(K.onSurface).lineLimit(1)
                            if summary.syncStatus == .pending { SyncPendingIcon() }
                        }
                        Text(group.description).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant).lineLimit(1)
                    }
                    Spacer(minLength: 0)
                }
                HStack(spacing: 12) {
                    AvatarStack(participants: group.participants, border: K.surfaceContainerLow)
                    CurrencyBadge(code: group.currency)
                    Spacer()
                    VStack(alignment: .trailing, spacing: 0) {
                        Text(L10n.t(.group_total_spent)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                        Text(money.format(summary.totalSpent))
                            .font(.system(size: 16, weight: .semibold).monospacedDigit())
                            .foregroundStyle(K.onSurface)
                    }
                }
            }
            .padding(16)
            .background(K.surfaceContainerLow, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }
}

/// The list beside the open group on wide windows: `GroupsWide`.
struct GroupsSidebar: View {
    var summaries: [GroupSummary]
    var selectedGroupId: String?
    var onGroup: (String) -> Void
    var onNewGroup: () -> Void
    var onJoin: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                Text(L10n.t(.groups_title)).font(.system(size: 22, weight: .semibold)).frame(maxWidth: .infinity, alignment: .leading)
                IconButton(symbol: "link", label: L10n.t(.groups_join), action: onJoin)
                Button(action: onNewGroup) {
                    Label { Text(L10n.t(.groups_new_group)) } icon: { KIcon("person.2.badge.plus", size: 18) }
                }
                .buttonStyle(.kokoTonal)
            }
            .padding(.leading, 8)
            .padding(.trailing, 4)
            .padding(.vertical, 8)
            ScrollView {
                LazyVStack(spacing: 8) {
                    ForEach(Array(summaries.enumerated()), id: \.element.id) { index, summary in
                        GroupRow(summary: summary, index: index, selected: summary.group.id == selectedGroupId) {
                            onGroup(summary.group.id)
                        }
                        .padding(.horizontal, 4)
                    }
                }
            }
        }
        .frame(width: 340)
    }
}

private struct GroupRow: View {
    var summary: GroupSummary
    var index: Int
    var selected: Bool
    var action: () -> Void
    @Environment(\.money) private var money

    var body: some View {
        let group = summary.group
        let (bg, fg) = tileColors(index)
        let text = selected ? K.onSecondaryContainer : K.onSurface
        Button(action: action) {
            HStack(spacing: 14) {
                IconTile(symbol: group.icon.symbol, container: bg, content: fg, size: 48, iconSize: 26, cornerRadius: 14)
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 6) {
                        Text(group.name).font(.kokoTitleMedium).foregroundStyle(text).lineLimit(1)
                        if summary.syncStatus == .pending { SyncPendingIcon() }
                    }
                    Text("\(L10n.tn(.participants_count, group.participants.count, group.participants.count)) · \(group.currency)")
                        .font(.system(size: 13))
                        .foregroundStyle(selected ? K.onSecondaryContainer : K.onSurfaceVariant)
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
                Text(money.format(summary.totalSpent))
                    .font(.system(size: 15, weight: .semibold).monospacedDigit())
                    .foregroundStyle(text)
            }
            .padding(.leading, 12)
            .padding(.vertical, 12)
            .padding(.trailing, 16)
            .frame(minHeight: 76)
            .background(selected ? K.secondaryContainer : .clear, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// Joins a group from a pasted link: the group list's "Join a group" dialog.
struct JoinDialog: View {
    var onJoined: (String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var link = ""
    @State private var error: StringKey?
    @State private var checking = false
    @FocusState private var focused: Bool

    var body: some View {
        VStack(spacing: 16) {
            KIcon("link").foregroundStyle(K.secondary)
            Text(L10n.t(.groups_join)).font(.kokoHeadline)
            Text(L10n.t(.groups_join_body)).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
            VStack(alignment: .leading, spacing: 4) {
                TextField(L10n.t(.groups_join_link), text: $link)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .keyboardType(.URL)
                    .focused($focused)
                    .submitLabel(.join)
                    .onSubmit { Task { await confirm() } }
                    .padding(14)
                    .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(error == nil ? K.outline : K.error))
                    .onChange(of: link) { error = nil }
                if let error {
                    Text(L10n.t(error)).font(.kokoCaption).foregroundStyle(K.error).padding(.horizontal, 16)
                }
            }
            HStack {
                Spacer()
                Button(L10n.t(.groups_join_cancel)) { dismiss() }.buttonStyle(.kokoText)
                Button(L10n.t(.groups_join_confirm)) { Task { await confirm() } }
                    .buttonStyle(.kokoText)
                    .disabled(link.trimmingCharacters(in: .whitespaces).isEmpty || checking)
            }
        }
        .padding(24)
        .presentationDetents([.height(340)])
        .presentationBackground(K.surfaceContainerHigh)
        .presentationCornerRadius(28)
        .onAppear { focused = true }
    }

    private func confirm() async {
        guard !link.trimmingCharacters(in: .whitespaces).isEmpty, !checking else { return }
        guard let invite = Bridge.inviteIn(link) else {
            error = .groups_join_invalid
            return
        }
        checking = true
        error = nil
        let result = (try? await Bridge.joinGroup(invite.groupId, inviteToken: invite.token)) ?? .offline
        checking = false
        switch result {
        case .joined: onJoined(invite.groupId)
        case .invalidInvite: error = .join_expired
        case .offline: error = .join_offline
        }
    }
}

#Preview("Groups") {
    NavigationStack {
        GroupsScreen(layout: .phone, summaries: Samples.summaries, onGroup: { _ in }, onNewGroup: {}, onJoin: {}, onSettings: {})
    }
}

#Preview("Groups, dark") {
    NavigationStack {
        GroupsScreen(layout: .phone, summaries: Samples.summaries, onGroup: { _ in }, onNewGroup: {}, onJoin: {}, onSettings: {})
    }
    .preferredColorScheme(.dark)
}
