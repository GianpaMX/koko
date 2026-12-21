import SwiftUI

/// A group: its header, the Expenses and Balances tabs and their floating buttons. "Who are you?"
/// asks for this device's "me" when it hasn't said yet.
struct GroupDetailScreen: View {
    var groupId: String
    var inPane: Bool
    @Environment(Router.self) private var router
    @State private var summary = Live<GroupSummary?>()
    @State private var expenses = Live<[Expense]>()
    @State private var balances = Live<GroupBalances?>()

    var body: some View {
        content
            .background(K.surface)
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
                GroupDetailContent(summary: summary, expenses: expenses, balances: balances, inPane: inPane)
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
    var inPane: Bool
    @Environment(Router.self) private var router
    @State private var tab = Tab.expenses
    @State private var meAnswered = false
    @State private var message: String?

    enum Tab { case expenses, balances }

    private var group: Group { summary.group }

    var body: some View {
        VStack(spacing: 0) {
            GroupHeader(summary: summary)
            tabs
            SwiftUI.Group {
                switch tab {
                case .expenses:
                    ExpensesTab(expenses: expenses, participants: group.participants) {
                        router.push(.expense(groupId: group.id, expenseId: $0))
                    }
                case .balances:
                    BalancesTab(
                        balances: balances,
                        onBalance: { router.push(.balance(groupId: group.id, participantId: $0)) },
                        onMarkPaid: { item in Task { await markPaid(item) } },
                        onUndo: { item in Task { await undo(item) } }
                    )
                }
            }
            .frame(maxHeight: .infinity)
        }
        // Nothing here takes text, so a keyboard left from a form's sheet mustn't lift the FAB.
        .ignoresSafeArea(.keyboard, edges: .bottom)
        .overlay(alignment: .bottomTrailing) {
            SwiftUI.Group {
                switch tab {
                case .expenses:
                    Fab(symbol: "plus", title: L10n.t(.group_detail_add_expense)) { router.sheet = .newExpense(groupId: group.id) }
                case .balances:
                    Fab(symbol: "receipt", title: L10n.t(.balances_receipt)) { router.push(.balancesReceipt(groupId: group.id)) }
                }
            }
            .padding(16)
        }
        .snackbar($message)
        .toolbar { toolbar }
        .navigationBarBackButtonHidden(inPane)
        .kokoNavigationBar()
        .sheet(isPresented: whoAreYouShown) {
            WhoAreYouDialog(participants: group.participants, onConfirm: confirmMe) { meAnswered = true }
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        ToolbarItem(placement: .principal) {
            HStack(spacing: 8) {
                Text(group.name).font(.kokoTitle).foregroundStyle(K.onSurface).lineLimit(1)
                if summary.syncStatus == .pending { SyncPendingIcon() }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        ToolbarItemGroup(placement: .topBarTrailing) {
            Button { router.push(.groupReceipt(groupId: group.id)) } label: { Image(systemName: "receipt") }
                .accessibilityLabel(L10n.t(.group_receipt_title))
            // A Button like its neighbours: the toolbar doesn't style a ShareLink as it does them.
            Button {
                presentShareSheet([L10n.t(.group_detail_share_text, group.name, Bridge.buildJoinLink(group.id, inviteToken: group.inviteToken))])
            } label: { Image(systemName: "square.and.arrow.up") }
            .accessibilityLabel(L10n.t(.group_detail_share))
            Menu {
                Button { router.push(.history(groupId: group.id)) } label: {
                    Label { Text(L10n.t(.history_open)) } icon: { Image(systemName: "clock.arrow.circlepath") }
                }
                Button { router.sheet = .editGroup(groupId: group.id) } label: {
                    Label { Text(L10n.t(.group_detail_edit)) } icon: { Image(systemName: "pencil") }
                }
            } label: {
                Image(systemName: "ellipsis")
            }
            .accessibilityLabel(L10n.t(.group_detail_more))
        }
    }

    private var tabs: some View {
        HStack(spacing: 0) {
            tabButton(.expenses, symbol: "receipt", title: L10n.t(.group_detail_tab_expenses))
            tabButton(.balances, symbol: "wallet.bifold", title: L10n.t(.group_detail_tab_balances))
        }
        .overlay(alignment: .bottom) { Rectangle().fill(K.outlineVariant).frame(height: 1) }
    }

    private func tabButton(_ value: Tab, symbol: String, title: String) -> some View {
        let selected = tab == value
        return Button { tab = value } label: {
            HStack(spacing: 8) {
                KIcon(symbol, size: 20)
                Text(title).font(.kokoTitleSmall)
            }
            .foregroundStyle(selected ? K.primary : K.onSurfaceVariant)
            .frame(maxWidth: .infinity, minHeight: 48)
            .overlay(alignment: .bottom) {
                if selected { Capsule().fill(K.primary).frame(width: 64, height: 3) }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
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
        VStack(spacing: 16) {
            HStack(spacing: 16) {
                IconTile(symbol: group.icon.symbol, size: 56, iconSize: 30)
                VStack(alignment: .leading, spacing: 4) {
                    if !group.description.trimmingCharacters(in: .whitespaces).isEmpty {
                        Text(group.description).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                    }
                    HStack(spacing: 6) {
                        KIcon("banknote", size: 16)
                        Text(Currency.byCode(group.currency).map { L10n.t(.group_detail_currency, group.currency, $0.name) } ?? group.currency)
                            .font(.kokoCaptionMedium)
                    }
                    .foregroundStyle(K.onSurfaceVariant)
                }
                Spacer(minLength: 0)
            }
            HStack(spacing: 8) {
                AvatarStack(participants: group.participants, size: 36)
                Spacer()
                VStack(alignment: .trailing, spacing: 0) {
                    Text(L10n.t(.group_total_spent)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                    Text(money.format(summary.totalSpent))
                        .font(.system(size: 20, weight: .medium).monospacedDigit())
                        .foregroundStyle(K.onSurface)
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
        .padding(.bottom, 16)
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
            AvatarStack(participants: payers, size: 20, border: K.surface)
            KIcon("arrow.right", size: 14).foregroundStyle(K.onSurfaceVariant)
            AvatarStack(participants: beneficiaries, size: 20, border: K.surface)
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.t(.expense_legend, joinNames(payers.map(\.name.firstName)), forWhom))
    }
}

private struct ExpensesTab: View {
    var expenses: [Expense]
    var participants: [Participant]
    var onExpense: (String) -> Void
    @Environment(\.money) private var money
    @State private var lastId: String?

    var body: some View {
        if expenses.isEmpty {
            VStack(spacing: 8) {
                Text(L10n.t(.group_detail_no_expenses)).font(.kokoTitleMedium).foregroundStyle(K.onSurface)
                Text(L10n.t(.group_detail_no_expenses_body)).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                    .multilineTextAlignment(.center)
            }
            .padding(.horizontal, 32)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(spacing: 0) {
                        ForEach(expenses) { expense in
                            row(expense).id(expense.id)
                        }
                    }
                    .padding(.top, 8)
                    .padding(.bottom, 96)
                }
                // A new expense at the end scrolls into view.
                .onAppear { lastId = expenses.last?.id }
                .onChange(of: expenses.last?.id) { _, id in
                    guard let id, id != lastId else { return }
                    lastId = id
                    withAnimation { proxy.scrollTo(id, anchor: .bottom) }
                }
            }
        }
    }

    private func row(_ expense: Expense) -> some View {
        Button { onExpense(expense.id) } label: {
            HStack(spacing: 16) {
                IconTile(symbol: expense.icon.symbol, container: K.secondaryContainer, content: K.onSecondaryContainer, size: 44, iconSize: 24, cornerRadius: 14)
                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 6) {
                        Text(expense.name).font(.kokoBody).foregroundStyle(K.onSurface).lineLimit(1)
                        if expense.syncStatus == .pending { SyncPendingIcon() }
                    }
                    // If the legend doesn't fit beside the date it goes below.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: 8) {
                            date(expense)
                            Circle().fill(K.onSurfaceVariant).frame(width: 3, height: 3)
                            ExpenseLegend(expense: expense, participants: participants)
                        }
                        VStack(alignment: .leading, spacing: 4) {
                            date(expense)
                            ExpenseLegend(expense: expense, participants: participants)
                        }
                    }
                }
                Spacer(minLength: 0)
                Text(money.format(expense.total))
                    .font(.kokoTitleMedium.monospacedDigit())
                    .foregroundStyle(K.onSurface)
                    .lineLimit(1)
                    .fixedSize()
            }
            .padding(.leading, 16)
            .padding(.trailing, 24)
            .padding(.vertical, 12)
            .frame(minHeight: 76)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func date(_ expense: Expense) -> some View {
        Text(DateText.weekdayDate(expense.date)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).lineLimit(1).fixedSize()
    }
}

private struct BalancesTab: View {
    var balances: GroupBalances
    var onBalance: (String) -> Void
    var onMarkPaid: (SettleUpItem) -> Void
    var onUndo: (SettleUpItem) -> Void
    @Environment(\.money) private var money

    var body: some View {
        let group = balances.group
        let largest = balances.balances.map { abs($0.net.minorUnits) }.max() ?? 0
        let settled = balances.settleUp.filter(\.isSettled).count
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(L10n.t(.balances_who_paid_what)).font(.kokoTitleSmall).foregroundStyle(K.primary).padding(.horizontal, 4)
                    VStack(spacing: 2) {
                        ForEach(balances.balances, id: \.participantId) { balance in
                            if let participant = group.participant(balance.participantId) {
                                balanceRow(balance, participant, largest: largest, currency: group.currency)
                            }
                        }
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                }
                VStack(alignment: .leading, spacing: 8) {
                    HStack(alignment: .firstTextBaseline) {
                        Text(L10n.t(.balances_how_to_settle_up)).font(.kokoTitleSmall).foregroundStyle(K.primary)
                        Spacer()
                        if !balances.settleUp.isEmpty {
                            Text(L10n.t(.balances_settled_count, settled, balances.settleUp.count))
                                .font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                        }
                    }
                    .padding(.horizontal, 4)
                    .padding(.bottom, 4)
                    if balances.settleUp.isEmpty {
                        Text(L10n.t(.balances_all_settled)).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant).padding(.horizontal, 4)
                    } else {
                        ForEach(Array(balances.settleUp.enumerated()), id: \.offset) { _, item in
                            if let from = group.participant(item.fromId), let to = group.participant(item.toId) {
                                settleRow(item, from, to)
                            }
                        }
                        Text(L10n.t(.balances_fewest_payments)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                            .padding(.horizontal, 4).padding(.top, 4)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 16)
            .padding(.bottom, 96)
        }
    }

    private func balanceRow(_ balance: Balance, _ participant: Participant, largest: Int64, currency: String) -> some View {
        let net = balance.net.minorUnits
        let fraction = largest == 0 ? 0 : CGFloat(abs(net)) / CGFloat(largest)
        let formatted = money.format(net, currency)
        return Button { onBalance(balance.participantId) } label: {
            VStack(spacing: 10) {
                HStack(spacing: 14) {
                    ParticipantAvatar(participant, size: 40, borderWidth: 0)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(participant.name).font(.kokoBody).foregroundStyle(K.onSurface)
                        Text(L10n.t(.balances_paid_spent, money.format(balance.paid.minorUnits, currency), money.format(balance.spent.minorUnits, currency)))
                            .font(.kokoCaption.monospacedDigit()).foregroundStyle(K.onSurfaceVariant)
                    }
                    Spacer(minLength: 0)
                    VStack(alignment: .trailing, spacing: 0) {
                        Text(net > 0 ? L10n.t(.balances_net_positive, formatted) : formatted)
                            .font(.system(size: 16, weight: .semibold).monospacedDigit())
                            .foregroundStyle(net < 0 ? K.error : K.primary)
                        Text(net > 0 ? L10n.t(.balances_gets_back) : net < 0 ? L10n.t(.balances_owes) : L10n.t(.balances_settled))
                            .font(.kokoCaption).foregroundStyle(K.onSurfaceVariant)
                    }
                }
                // Owing grows left of the middle, getting back grows right.
                HStack(spacing: 0) {
                    GeometryReader { proxy in
                        ZStack(alignment: .trailing) {
                            K.surfaceContainerHigh
                            if net < 0 { K.error.frame(width: proxy.size.width * fraction) }
                        }
                    }
                    .clipShape(UnevenRoundedRectangle(topLeadingRadius: 3, bottomLeadingRadius: 3))
                    K.outline.frame(width: 1)
                    GeometryReader { proxy in
                        ZStack(alignment: .leading) {
                            K.surfaceContainerHigh
                            if net >= 0 && fraction > 0 { K.primary.frame(width: proxy.size.width * fraction) }
                        }
                    }
                    .clipShape(UnevenRoundedRectangle(bottomTrailingRadius: 3, topTrailingRadius: 3))
                }
                .frame(height: 6)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .background(K.surfaceContainerLow)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func settleRow(_ item: SettleUpItem, _ from: Participant, _ to: Participant) -> some View {
        HStack(spacing: 12) {
            HStack(spacing: 0) {
                ParticipantAvatar(from, size: 32, borderWidth: 0)
                KIcon("arrow.right", size: 18).foregroundStyle(K.onSurfaceVariant)
                ParticipantAvatar(to, size: 32, borderWidth: 0)
            }
            .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(L10n.t(.balances_pays, from.name.firstName, to.name.firstName)).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                Text(money.format(item.amount)).font(.system(size: 16, weight: .semibold).monospacedDigit()).foregroundStyle(K.onSurface)
            }
            Spacer(minLength: 0)
            if item.isSettled {
                Button { onUndo(item) } label: {
                    Label { Text(L10n.t(.balances_settled_button)) } icon: { KIcon("checkmark.circle", size: 18) }
                }
                .buttonStyle(.koko(.text, small: true))
                .accessibilityLabel(L10n.t(.balances_undo_settled, from.name.firstName))
            } else {
                Button(L10n.t(.balances_mark_paid)) { onMarkPaid(item) }
                    .buttonStyle(SecondaryTonalButtonStyle())
            }
        }
        .padding(.leading, 16)
        .padding(.trailing, 12)
        .padding(.vertical, 12)
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(K.outlineVariant))
        .opacity(item.isSettled ? 0.6 : 1)
    }
}

private struct SecondaryTonalButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.kokoLabel)
            .padding(.horizontal, 14)
            .frame(minHeight: 32)
            .foregroundStyle(K.onSecondaryContainer)
            .background(K.secondaryContainer, in: Capsule())
            .opacity(configuration.isPressed ? 0.7 : 1)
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
        ScrollView {
            VStack(spacing: 16) {
                KIcon("person.crop.circle", size: 28).foregroundStyle(K.onSurfaceVariant)
                Text(L10n.t(.group_detail_who_are_you)).font(.kokoHeadline).multilineTextAlignment(.center)
                Text(L10n.t(.group_detail_who_are_you_body)).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                FlowLayout {
                    ForEach(participants) { participant in
                        KokoChip(label: participant.name.firstName, selected: !isNew && selectedId == participant.id) {
                            selectedId = participant.id
                            isNew = false
                        } leading: {
                            ParticipantAvatar(participant, size: 24, borderWidth: 0)
                        }
                    }
                    KokoChip(label: L10n.t(.group_detail_who_are_you_new), selected: isNew) {
                        isNew = true
                        selectedId = nil
                        nameFocused = true
                    } leading: {
                        KIcon("person.badge.plus", size: 18)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if isNew {
                    TextField(L10n.t(.group_detail_who_are_you_name), text: $newName)
                        .focused($nameFocused)
                        .submitLabel(.done)
                        .onSubmit { if let choice { onConfirm(choice) } }
                        .padding(14)
                        .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(K.outline))
                }
                HStack {
                    Spacer()
                    Button(L10n.t(.group_detail_who_are_you_not_now), action: onDismiss).buttonStyle(.kokoText)
                    Button(L10n.t(.group_detail_who_are_you_confirm)) { if let choice { onConfirm(choice) } }
                        .buttonStyle(.kokoText)
                        .disabled(choice == nil)
                }
            }
            .padding(24)
        }
        .presentationDetents([.medium, .large])
        .presentationBackground(K.surfaceContainerHigh)
        .presentationCornerRadius(28)
    }
}

#Preview("Group detail") {
    NavigationStack {
        GroupDetailContent(summary: Samples.summaries[0], expenses: Samples.expenses, balances: Samples.balances, inPane: false)
    }
    .environment(Router())
}

#Preview("Group detail, dark") {
    NavigationStack {
        GroupDetailContent(summary: Samples.summaries[0], expenses: Samples.expenses, balances: Samples.balances, inPane: false)
    }
    .environment(Router())
    .preferredColorScheme(.dark)
}
