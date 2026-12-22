import SwiftUI

/// The group list: the split view's sidebar, which narrow windows show on its own, with the open
/// group pushed over it.
struct GroupsScreen: View {
    /// Nil until it loads (an open group doesn't wait for it).
    var summaries: [GroupSummary]?
    @Binding var selection: String?
    var onNewGroup: () -> Void
    var onJoin: () -> Void
    var onSettings: () -> Void

    var body: some View {
        SwiftUI.Group {
            if let summaries {
                List(selection: $selection) {
                    ForEach(Array(summaries.enumerated()), id: \.element.id) { index, summary in
                        GroupRow(summary: summary, index: index).tag(summary.group.id)
                    }
                }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .navigationTitle(L10n.t(.groups_title))
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onSettings) { Image(systemName: "gearshape") }
                    .accessibilityLabel(L10n.t(.settings_title))
            }
            ToolbarItemGroup(placement: .topBarTrailing) {
                Button(action: onJoin) { Image(systemName: "link") }
                    .accessibilityLabel(L10n.t(.groups_join))
                Button(action: onNewGroup) { Image(systemName: "plus") }
                    .accessibilityLabel(L10n.t(.groups_new_group))
            }
        }
    }
}

private struct GroupRow: View {
    var summary: GroupSummary
    var index: Int
    @Environment(\.money) private var money

    var body: some View {
        let group = summary.group
        let (bg, fg) = tileColors(index)
        HStack(spacing: 12) {
            IconTile(symbol: group.icon.symbol, container: bg, content: fg, size: 44, iconSize: 24, cornerRadius: 10)
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    Text(group.name).font(.body.weight(.medium)).lineLimit(1)
                    if summary.syncStatus == .pending { SyncPendingIcon() }
                }
                Text("\(L10n.tn(.participants_count, group.participants.count, group.participants.count)) · \(group.currency)")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
            Text(money.format(summary.totalSpent))
                .font(.subheadline.monospacedDigit())
                .foregroundStyle(.secondary)
                .lineLimit(1)
                .fixedSize()
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }
}

/// Joins a group from a pasted link: the group list's "Join a group" sheet.
struct JoinDialog: View {
    var onJoined: (String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var link = ""
    @State private var error: StringKey?
    @State private var checking = false
    @FocusState private var focused: Bool

    private var canJoin: Bool { !link.trimmingCharacters(in: .whitespaces).isEmpty && !checking }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField(L10n.t(.groups_join_link), text: $link)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .keyboardType(.URL)
                        .textContentType(.URL)
                        .focused($focused)
                        .submitLabel(.join)
                        .onSubmit { Task { await confirm() } }
                        .onChange(of: link) { error = nil }
                } header: {
                    Text(L10n.t(.groups_join_body)).textCase(nil)
                } footer: {
                    if let error { Text(L10n.t(error)).foregroundStyle(.red) }
                }
            }
            .navigationTitle(L10n.t(.groups_join))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t(.groups_join_cancel)) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if checking {
                        ProgressView()
                    } else {
                        Button { Task { await confirm() } } label: { Text(L10n.t(.groups_join_confirm)).bold() }
                            .disabled(!canJoin)
                    }
                }
            }
        }
        .presentationDetents([.medium])
        .onAppear { focused = true }
    }

    private func confirm() async {
        guard canJoin else { return }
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
    @Previewable @State var selection: String?
    NavigationStack {
        GroupsScreen(summaries: Samples.summaries, selection: $selection, onNewGroup: {}, onJoin: {}, onSettings: {})
    }
}

#Preview("Groups, dark") {
    @Previewable @State var selection: String?
    NavigationStack {
        GroupsScreen(summaries: Samples.summaries, selection: $selection, onNewGroup: {}, onJoin: {}, onSettings: {})
    }
    .preferredColorScheme(.dark)
}
