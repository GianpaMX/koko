import SwiftUI

/// A group: its header, the Expenses and Balances segments, and their actions. "Who are you?" asks
/// for this device's "me" when it hasn't said yet.
struct GroupDetailScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @State private var summary = Live<GroupSummary?>()
    @State private var expenses = Live<[Expense]>()
    @State private var balances = Live<GroupBalances?>()

    var body: some View {
        content
            .live(summary, id: groupId) { Bridge.groupSummary(groupId) }
            .live(expenses, id: groupId) { Bridge.groupExpenses(groupId) }
            .live(balances, id: groupId) { Bridge.groupBalances(groupId) }
            .onChange(of: summary.value) { _, value in
                // Gone (deleted, or this device was removed): back to the list.
                if case .some(.none) = value, router.groupId == groupId { router.closeGroup() }
            }
    }

    @ViewBuilder
    private var content: some View {
        if let summary = summary.value, let expenses = expenses.value, let balances = balances.value {
            if let summary, let balances {
                GroupDetailContent(summary: summary, expenses: expenses, balances: balances)
            } else {
                Color.clear
            }
        } else {
            let queries: [any LiveQuery] = [summary, expenses, balances]
            LoadingState(failed: queries.contains { $0.failed }) {
                queries.filter(\.failed).forEach { $0.retry() }
            }
        }
    }
}

/// What a screen with several live queries asks of each.
@MainActor
protocol LiveQuery: AnyObject {
    var failed: Bool { get }
    func retry()
}

extension Live: LiveQuery {}

struct GroupDetailContent: View {
    var summary: GroupSummary
    var expenses: [Expense]
    var balances: GroupBalances
    @Environment(Router.self) private var router
    @Environment(\.money) private var money
    @State private var tab = Tab.expenses
    @State private var meAnswered = false
    @State private var message: String?
    @State private var lastId: String?

    enum Tab { case expenses, balances }

    private var group: Group { summary.group }

    var body: some View {
        ScrollViewReader { proxy in
            List {
                Section { GroupHeader(summary: summary) }
                Section {
                    Picker(L10n.t(.group_detail_tab_expenses), selection: $tab) {
                        Text(L10n.t(.group_detail_tab_expenses)).tag(Tab.expenses)
                        Text(L10n.t(.group_detail_tab_balances)).tag(Tab.balances)
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets())
                }
                switch tab {
                case .expenses:
                    ExpensesSection(expenses: expenses, participants: group.participants, groupId: group.id)
                case .balances:
                    BalancesSections(
                        balances: balances,
                        onMarkPaid: { item in Task { await markPaid(item) } },
                        onUndo: { item in Task { await undo(item) } }
                    )
                }
            }
            .listSectionSpacing(.compact)
            // A new expense at the end scrolls into view.
            .onAppear { lastId = expenses.last?.id }
            .onChange(of: expenses.last?.id) { _, id in
                guard let id, id != lastId else { return }
                lastId = id
                if tab == .expenses { withAnimation { proxy.scrollTo(id, anchor: .bottom) } }
            }
        }
        .errorAlert($message)
        .navigationTitle(group.name)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { toolbar }
        .sheet(isPresented: whoAreYouShown) {
            WhoAreYouDialog(participants: group.participants, onConfirm: confirmMe) { meAnswered = true }
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        if summary.syncStatus == .pending {
            ToolbarItem(placement: .principal) {
                HStack(spacing: 6) {
                    Text(group.name).font(.headline).lineLimit(1)
                    SyncPendingIcon()
                }
            }
        }
        ToolbarItemGroup(placement: .topBarTrailing) {
            switch tab {
            case .expenses:
                Button { router.push(.groupReceipt(groupId: group.id)) } label: { Image(systemName: "receipt") }
                    .accessibilityLabel(L10n.t(.group_receipt_title))
            case .balances:
                Button { router.push(.balancesReceipt(groupId: group.id)) } label: { Image(systemName: "receipt") }
                    .accessibilityLabel(L10n.t(.balances_receipt))
            }
            Button {
                presentShareSheet([L10n.t(.group_detail_share_text, group.name, Bridge.buildJoinLink(group.id, inviteToken: group.inviteToken))])
            } label: { Image(systemName: "square.and.arrow.up") }
            .accessibilityLabel(L10n.t(.group_detail_share))
            Menu {
                Button { router.push(.history(groupId: group.id)) } label: {
                    Label(L10n.t(.history_open), systemImage: "clock.arrow.circlepath")
                }
                Button { router.sheet = .editGroup(groupId: group.id) } label: {
                    Label(L10n.t(.group_detail_edit), systemImage: "pencil")
                }
            } label: {
                Image(systemName: "ellipsis.circle")
            }
            .accessibilityLabel(L10n.t(.group_detail_more))
        }
        if tab == .expenses {
            ToolbarItemGroup(placement: .bottomBar) {
                Button { router.sheet = .newExpense(groupId: group.id) } label: {
                    // A Label would show only its icon in a bottom bar.
                    HStack(spacing: 6) {
                        Image(systemName: "plus.circle.fill")
                        Text(L10n.t(.group_detail_add_expense))
                    }
                    .font(.headline)
                }
                Spacer()
            }
        }
    }

    private var whoAreYouShown: Binding<Bool> {
        Binding(
            get: { !meAnswered && !group.participants.contains { $0.id == group.meParticipantId } },
            set: { if !$0 { meAnswered = true } }
        )
    }

    private func confirmMe(_ choice: WhoAreYouDialog.Choice) {
        meAnswered = true
        Task {
            do {
                switch choice {
                case .existing(let id): try await Bridge.setMeParticipant(group.id, id)
                case .new(let name): _ = try await Bridge.addMeParticipant(group.id, name: name)
                }
            } catch {
                print("Could not save who you are: \(error)")
                meAnswered = false
                message = L10n.t(.error_generic)
            }
        }
    }

    private func markPaid(_ item: SettleUpItem) async {
        guard !item.isSettled else { return }
        do {
            _ = try await Bridge.recordSettlement(group.id, from: item.fromId, to: item.toId, minorUnits: item.amount.minorUnits)
        } catch {
            print("Could not record settlement: \(error)")
            message = L10n.t(.error_generic)
        }
    }

    private func undo(_ item: SettleUpItem) async {
        guard let id = item.settlementId else { return }
        do {
            try await Bridge.deleteSettlement(group.id, id)
        } catch {
            print("Could not delete settlement: \(error)")
            message = L10n.t(.error_generic)
        }
    }
}

private struct GroupHeader: View {
    var summary: GroupSummary
    @Environment(\.money) private var money

    var body: some View {
        let group = summary.group
        VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 14) {
                IconTile(symbol: group.icon.symbol, size: 52, iconSize: 28, cornerRadius: 12)
                VStack(alignment: .leading, spacing: 2) {
                    if !group.description.trimmingCharacters(in: .whitespaces).isEmpty {
                        Text(group.description).font(.subheadline)
                    }
                    Label {
                        Text(Currency.byCode(group.currency).map { L10n.t(.group_detail_currency, group.currency, $0.name) } ?? group.currency)
                    } icon: {
                        Image(systemName: "banknote")
                    }
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                }
                Spacer(minLength: 0)
            }
            HStack(alignment: .bottom, spacing: 8) {
                AvatarStack(participants: group.participants, size: 32, border: Color(.secondarySystemGroupedBackground))
                Spacer()
                VStack(alignment: .trailing, spacing: 0) {
                    Text(L10n.t(.group_total_spent)).font(.caption).foregroundStyle(.secondary)
                    Text(money.format(summary.totalSpent)).font(.title3.weight(.semibold).monospacedDigit())
                }
                .accessibilityElement(children: .combine)
            }
        }
        .padding(.vertical, 4)
    }
}

/// Who paid an expense, an arrow, and who it was for.
struct ExpenseLegend: View {
    var expense: Expense
    var participants: [Participant]

    var body: some View {
        let byId = Dictionary(participants.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        let payers = expense.payers.compactMap { byId[$0.participantId] }
        let beneficiaries = expense.beneficiaryIds.compactMap { byId[$0] }
        let everyone = participants.allSatisfy { expense.beneficiaryIds.contains($0.id) }
        let forWhom = everyone ? L10n.t(.expense_legend_everyone) : joinNames(beneficiaries.map(\.name.firstName))
        HStack(spacing: 4) {
            AvatarStack(participants: payers, size: 20, border: Color(.secondarySystemGroupedBackground))
            KIcon("arrow.right", size: 14).foregroundStyle(.secondary)
            AvatarStack(participants: beneficiaries, size: 20, border: Color(.secondarySystemGroupedBackground))
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.t(.expense_legend, joinNames(payers.map(\.name.firstName)), forWhom))
    }
}

private struct ExpensesSection: View {
    var expenses: [Expense]
    var participants: [Participant]
    var groupId: String
    @Environment(\.money) private var money
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        if expenses.isEmpty {
            Section {
                ContentUnavailableView(
                    L10n.t(.group_detail_no_expenses),
                    systemImage: "receipt",
                    description: Text(L10n.t(.group_detail_no_expenses_body))
                )
                .listRowBackground(Color.clear)
            }
        } else {
            Section {
                ForEach(expenses) { expense in
                    NavigationLink(value: Route.expense(groupId: groupId, expenseId: expense.id)) { row(expense) }
                        .id(expense.id)
                }
            }
        }
    }

    private func row(_ expense: Expense) -> some View {
        // At the largest text sizes the amount goes under the name, and the tile goes.
        let large = dynamicTypeSize.isAccessibilitySize
        let layout = large ? AnyLayout(VStackLayout(alignment: .leading, spacing: 4)) : AnyLayout(HStackLayout(spacing: 12))
        return layout {
            if !large {
                IconTile(symbol: expense.icon.symbol, container: K.secondaryContainer, content: K.onSecondaryContainer, size: 40, iconSize: 22, cornerRadius: 10)
            }
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(expense.name).lineLimit(1)
                    if expense.syncStatus == .pending { SyncPendingIcon() }
                }
                // If the legend doesn't fit beside the date it goes below.
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 6) {
                        date(expense)
                        Text("·").font(.footnote).foregroundStyle(.secondary)
                        ExpenseLegend(expense: expense, participants: participants)
                    }
                    VStack(alignment: .leading, spacing: 4) {
                        date(expense)
                        ExpenseLegend(expense: expense, participants: participants)
                    }
                }
            }
            if !large { Spacer(minLength: 0) }
            Text(money.format(expense.total))
                .font(.body.monospacedDigit())
                .lineLimit(1)
                .fixedSize()
        }
        .padding(.vertical, 2)
    }

    private func date(_ expense: Expense) -> some View {
        Text(DateText.weekdayDate(expense.date)).font(.footnote).foregroundStyle(.secondary).lineLimit(1).fixedSize()
    }
}

private struct BalancesSections: View {
    var balances: GroupBalances
    var onMarkPaid: (SettleUpItem) -> Void
    var onUndo: (SettleUpItem) -> Void
    @Environment(\.money) private var money

    var body: some View {
        let group = balances.group
        let largest = balances.balances.map { abs($0.net.minorUnits) }.max() ?? 0
        let settled = balances.settleUp.filter(\.isSettled).count
        Section(L10n.t(.balances_who_paid_what)) {
            ForEach(balances.balances, id: \.participantId) { balance in
                if let participant = group.participant(balance.participantId) {
                    NavigationLink(value: Route.balance(groupId: group.id, participantId: balance.participantId)) {
                        balanceRow(balance, participant, largest: largest, currency: group.currency)
                    }
                }
            }
        }
        Section {
            if balances.settleUp.isEmpty {
                Text(L10n.t(.balances_all_settled)).foregroundStyle(.secondary)
            } else {
                ForEach(Array(balances.settleUp.enumerated()), id: \.offset) { _, item in
                    if let from = group.participant(item.fromId), let to = group.participant(item.toId) {
                        settleRow(item, from, to)
                    }
                }
            }
        } header: {
            HStack {
                Text(L10n.t(.balances_how_to_settle_up))
                Spacer()
                if !balances.settleUp.isEmpty {
                    Text(L10n.t(.balances_settled_count, settled, balances.settleUp.count)).textCase(nil)
                }
            }
        } footer: {
            if !balances.settleUp.isEmpty { Text(L10n.t(.balances_fewest_payments)) }
        }
    }

    private func balanceRow(_ balance: Balance, _ participant: Participant, largest: Int64, currency: String) -> some View {
        let net = balance.net.minorUnits
        let fraction = largest == 0 ? 0 : CGFloat(abs(net)) / CGFloat(largest)
        let formatted = money.format(net, currency)
        return VStack(spacing: 8) {
            HStack(spacing: 12) {
                ParticipantAvatar(participant, size: 36, borderWidth: 0)
                VStack(alignment: .leading, spacing: 0) {
                    Text(participant.name)
                    Text(L10n.t(.balances_paid_spent, money.format(balance.paid.minorUnits, currency), money.format(balance.spent.minorUnits, currency)))
                        .font(.caption.monospacedDigit()).foregroundStyle(.secondary)
                        .lineLimit(1).minimumScaleFactor(0.8)
                }
                Spacer(minLength: 0)
                VStack(alignment: .trailing, spacing: 0) {
                    Text(net > 0 ? L10n.t(.balances_net_positive, formatted) : formatted)
                        .font(.body.weight(.semibold).monospacedDigit())
                        .foregroundStyle(net < 0 ? Color.red : Color.primary)
                    Text(net > 0 ? L10n.t(.balances_gets_back) : net < 0 ? L10n.t(.balances_owes) : L10n.t(.balances_settled))
                        .font(.caption).foregroundStyle(.secondary)
                }
            }
            // Owing grows left of the middle, getting back grows right.
            HStack(spacing: 0) {
                GeometryReader { proxy in
                    ZStack(alignment: .trailing) {
                        Color(.tertiarySystemFill)
                        if net < 0 { Color.red.frame(width: proxy.size.width * fraction) }
                    }
                }
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: 2, bottomLeadingRadius: 2))
                Color(.separator).frame(width: 1)
                GeometryReader { proxy in
                    ZStack(alignment: .leading) {
                        Color(.tertiarySystemFill)
                        if net >= 0 && fraction > 0 { Color.accentColor.frame(width: proxy.size.width * fraction) }
                    }
                }
                .clipShape(UnevenRoundedRectangle(bottomTrailingRadius: 2, topTrailingRadius: 2))
            }
            .frame(height: 4)
            .accessibilityHidden(true)
        }
        .padding(.vertical, 4)
    }

    private func settleRow(_ item: SettleUpItem, _ from: Participant, _ to: Participant) -> some View {
        HStack(spacing: 12) {
            HStack(spacing: 2) {
                ParticipantAvatar(from, size: 28, borderWidth: 0)
                Image(systemName: "arrow.right").font(.caption).foregroundStyle(.secondary)
                ParticipantAvatar(to, size: 28, borderWidth: 0)
            }
            .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(L10n.t(.balances_pays, from.name.firstName, to.name.firstName)).font(.subheadline).foregroundStyle(.secondary)
                Text(money.format(item.amount)).font(.body.weight(.semibold).monospacedDigit())
            }
            Spacer(minLength: 0)
            if item.isSettled {
                Button { onUndo(item) } label: {
                    Label(L10n.t(.balances_settled_button), systemImage: "checkmark.circle.fill")
                }
                .buttonStyle(.borderless)
                .font(.subheadline)
                .accessibilityLabel(L10n.t(.balances_undo_settled, from.name.firstName))
            } else {
                Button(L10n.t(.balances_mark_paid)) { onMarkPaid(item) }
                    .buttonStyle(.bordered)
                    .controlSize(.small)
            }
        }
        .foregroundStyle(item.isSettled ? .secondary : .primary)
        .swipeActions(edge: .trailing) {
            if item.isSettled {
                Button(L10n.t(.balances_undo_settled, from.name.firstName)) { onUndo(item) }
            } else {
                Button(L10n.t(.balances_mark_paid)) { onMarkPaid(item) }.tint(.green)
            }
        }
    }
}

/// Asks a device that hasn't said who it is in the group: one of its people, or someone new.
struct WhoAreYouDialog: View {
    enum Choice { case existing(String), new(String) }

    var participants: [Participant]
    var onConfirm: (Choice) -> Void
    var onDismiss: () -> Void
    @State private var selectedId: String?
    @State private var isNew = false
    @State private var newName = ""
    @FocusState private var nameFocused: Bool

    private var choice: Choice? {
        if isNew {
            let name = newName.trimmingCharacters(in: .whitespaces)
            return name.isEmpty ? nil : .new(newName)
        }
        return selectedId.map(Choice.existing)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    ForEach(participants) { participant in
                        Button {
                            selectedId = participant.id
                            isNew = false
                        } label: {
                            HStack(spacing: 12) {
                                ParticipantAvatar(participant, size: 32, borderWidth: 0)
                                Text(participant.name).foregroundStyle(Color.primary)
                                Spacer()
                                Checkmark(shown: !isNew && selectedId == participant.id)
                            }
                        }
                        .accessibilityAddTraits(!isNew && selectedId == participant.id ? .isSelected : [])
                    }
                    Button {
                        isNew = true
                        selectedId = nil
                        nameFocused = true
                    } label: {
                        HStack(spacing: 12) {
                            Image(systemName: "person.badge.plus").frame(width: 32)
                            Text(L10n.t(.group_detail_who_are_you_new))
                            Spacer()
                            Checkmark(shown: isNew)
                        }
                    }
                    if isNew {
                        TextField(L10n.t(.group_detail_who_are_you_name), text: $newName)
                            .focused($nameFocused)
                            .submitLabel(.done)
                            .onSubmit { if let choice { onConfirm(choice) } }
                    }
                } header: {
                    Text(L10n.t(.group_detail_who_are_you_body)).textCase(nil)
                }
            }
            .navigationTitle(L10n.t(.group_detail_who_are_you))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t(.group_detail_who_are_you_not_now), action: onDismiss)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button { if let choice { onConfirm(choice) } } label: { Text(L10n.t(.group_detail_who_are_you_confirm)).bold() }
                        .disabled(choice == nil)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

#Preview("Group detail") {
    NavigationStack {
        GroupDetailContent(summary: Samples.summaries[0], expenses: Samples.expenses, balances: Samples.balances)
    }
    .environment(Router())
}

#Preview("Group detail, dark") {
    NavigationStack {
        GroupDetailContent(summary: Samples.summaries[0], expenses: Samples.expenses, balances: Samples.balances)
    }
    .environment(Router())
    .preferredColorScheme(.dark)
}
