import SwiftUI

/// An expense as a receipt: who paid, whom it's split between, its total; and its history below.
struct ExpenseDetailsScreen: View {
    var groupId: String
    var expenseId: String
    @Environment(Router.self) private var router
    @State private var details = Live<ExpenseDetails?>()

    var body: some View {
        details.view { value in
            if let value {
                ReceiptScaffold(
                    title: L10n.t(.expense_details_title),
                    shareLabel: L10n.t(.expense_details_share),
                    shareName: value.expense.name,
                    isPending: value.expense.syncStatus == .pending,
                    actions: {
                        Button(L10n.t(.form_edit)) { router.sheet = .editExpense(groupId: groupId, expenseId: expenseId) }
                            .accessibilityLabel(L10n.t(.edit_expense_title))
                    },
                    below: { ExpenseHistory(groupId: groupId, expenseId: expenseId) },
                    receipt: { _ in ExpenseReceipt(details: value) }
                )
            }
        }
        .live(details, id: expenseId) { Bridge.expenseDetails(groupId, expenseId) }
        .onChange(of: details.value) { _, value in if case .some(.none) = value { router.expenseDeleted(expenseId) } }
    }
}

struct ExpenseReceipt: View {
    var details: ExpenseDetails
    @Environment(\.money) private var money

    var body: some View {
        let expense = details.expense
        let currency = expense.total.currency
        let shares = Bridge.splitEqually(expense.total.minorUnits, parts: expense.beneficiaryIds.count)
        ReceiptHeader(title: expense.name, subtitle: DateText.weekdayDate(expense.date)) {
            IconTile(symbol: expense.icon.symbol, container: K.secondaryContainer, content: K.onSecondaryContainer, size: 52, iconSize: 28)
        }
        ReceiptDivider()
        ReceiptSection(title: L10n.t(.expense_form_paid_by)) {
            ForEach(expense.payers, id: \.participantId) { payer in
                line(payer.participantId, payer.amount.minorUnits, currency)
            }
        }
        ReceiptDivider()
        ReceiptSection(title: L10n.t(.expense_details_split_between), note: L10n.tn(.expense_form_split_between, shares.count, shares.count)) {
            ForEach(Array(zip(expense.beneficiaryIds, shares)), id: \.0) { id, share in
                line(id, share, currency)
            }
        }
        ReceiptTotalDivider()
        ReceiptTotal(label: L10n.t(.expense_details_total), amount: money.format(expense.total))
    }

    /// An expense can arrive before a participant who just joined, so one may be missing a moment.
    @ViewBuilder
    private func line(_ participantId: String, _ minorUnits: Int64, _ currency: String) -> some View {
        if let participant = details.group.participant(participantId) {
            ReceiptLine(label: participant.name, amount: money.format(minorUnits, currency), participant: participant)
        }
    }
}

/// Who added and changed the expense. Nothing until it loads, or if it's all from before histories.
private struct ExpenseHistory: View {
    var groupId: String
    var expenseId: String
    @State private var items = Live<[HistoryItem]>()

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let items = items.value, !items.isEmpty {
                Text(L10n.t(.history_title)).font(.footnote).foregroundStyle(.secondary).textCase(.uppercase)
                    .padding(.horizontal, 20).padding(.top, 8).padding(.bottom, 6)
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                        if index > 0 { Divider().padding(.leading, 60) }
                        HistoryEntryRow(item: item, ofExpense: true).padding(.horizontal, 16).padding(.vertical, 8)
                    }
                }
                .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                .padding(.horizontal, 16)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .live(items, id: expenseId) { Bridge.expenseHistory(groupId, expenseId) }
    }
}

/// Where someone's balance comes from, as a receipt.
struct BalanceDetailsScreen: View {
    var groupId: String
    var participantId: String
    @Environment(Router.self) private var router
    @State private var details = Live<BalanceDetails?>()

    var body: some View {
        details.view { value in
            if let value {
                ReceiptScaffold(
                    title: L10n.t(.balance_details_title),
                    shareLabel: L10n.t(.balance_details_share_receipt),
                    shareName: value.participant.name,
                    isPending: value.syncStatus == .pending
                ) { interactive in
                    BalanceReceipt(details: value, onExpense: interactive ? { router.push(.expense(groupId: groupId, expenseId: $0)) } : nil)
                }
            }
        }
        .live(details, id: participantId) { Bridge.balanceDetails(groupId, participantId) }
        .onChange(of: details.value) { _, value in if case .some(.none) = value { router.pop() } }
    }
}

struct BalanceReceipt: View {
    var details: BalanceDetails
    /// Nil in the shared image, where nothing can be clicked.
    var onExpense: ((String) -> Void)?
    @Environment(\.money) private var money

    var body: some View {
        let group = details.group
        let balance = details.balance
        let net = balance.net.minorUnits
        // A payment can arrive before a participant who just joined, so one may be missing a moment.
        let payments = details.payments.compactMap { payment in group.participant(payment.otherId).map { (payment, $0) } }
        ReceiptHeader(title: details.participant.name, subtitle: group.name) {
            ParticipantAvatar(details.participant, size: 52, borderWidth: 0)
        }
        if !details.paid.isEmpty {
            ReceiptDivider()
            ReceiptSection(title: L10n.t(.balance_details_paid)) {
                ForEach(details.paid, id: \.expense.id) { expenseLine($0, detail: DateText.weekdayDate($0.expense.date)) }
                ReceiptLine(label: L10n.t(.balance_details_total_paid), amount: format(balance.paid.minorUnits), isSubtotal: true)
            }
        }
        if !details.shares.isEmpty {
            ReceiptDivider()
            ReceiptSection(title: L10n.t(.balance_details_their_share)) {
                ForEach(details.shares, id: \.expense.id) { line in
                    expenseLine(line, detail: L10n.t(.balance_details_one_of, line.expense.beneficiaryIds.count, DateText.weekdayDate(line.expense.date)))
                }
                ReceiptLine(label: L10n.t(.balance_details_total_share), amount: format(balance.spent.minorUnits), isSubtotal: true)
            }
        }
        if !payments.isEmpty {
            ReceiptDivider()
            ReceiptSection(title: L10n.t(.balance_details_payments)) {
                ForEach(payments, id: \.0.settlementId) { payment, other in
                    ReceiptLine(
                        label: L10n.t(payment.amount.minorUnits > 0 ? .balance_details_paid_to : .balance_details_received_from, other.name),
                        amount: format(payment.amount.minorUnits)
                    )
                }
            }
        }
        if details.paid.isEmpty && details.shares.isEmpty && payments.isEmpty {
            ReceiptDivider()
            ReceiptNote(L10n.t(.balance_details_empty))
        }
        ReceiptTotalDivider()
        VStack(spacing: 8) {
            ReceiptLine(label: L10n.t(.balance_details_paid), amount: format(balance.paid.minorUnits))
            // 0 - x rather than -x, which would be "-0" for nothing.
            ReceiptLine(label: L10n.t(.balance_details_share), amount: format(0 - balance.spent.minorUnits))
            if !payments.isEmpty {
                ReceiptLine(label: L10n.t(.balance_details_payments), amount: format(details.settled.minorUnits))
            }
            ReceiptTotal(
                label: L10n.t(net > 0 ? .balances_gets_back : net < 0 ? .balances_owes : .balances_settled),
                amount: net > 0 ? L10n.t(.balances_net_positive, format(net)) : format(net),
                color: net < 0 ? K.error : K.onSurface
            )
        }
    }

    private func format(_ minorUnits: Int64) -> String { money.format(minorUnits, details.group.currency) }

    private func expenseLine(_ line: BalanceExpense, detail: String) -> ReceiptLine {
        ReceiptLine(label: line.expense.name, amount: format(line.amount.minorUnits), detail: detail,
                    action: onExpense.map { open in { open(line.expense.id) } })
    }
}

/// Everything a group has spent, as a receipt.
struct GroupReceiptScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @State private var receipt = Live<GroupReceipt?>()

    var body: some View {
        receipt.view { value in
            if let value {
                ReceiptScaffold(
                    title: L10n.t(.group_receipt_title),
                    shareLabel: L10n.t(.group_receipt_share),
                    shareName: value.group.name,
                    isPending: value.syncStatus == .pending
                ) { interactive in
                    GroupReceiptContent(receipt: value, onExpense: interactive ? { router.push(.expense(groupId: groupId, expenseId: $0)) } : nil)
                }
            }
        }
        .live(receipt, id: groupId) { Bridge.groupReceipt(groupId) }
        .onChange(of: receipt.value) { _, value in if case .some(.none) = value { router.pop() } }
    }
}

struct GroupReceiptContent: View {
    var receipt: GroupReceipt
    var onExpense: ((String) -> Void)?
    @Environment(\.money) private var money

    var body: some View {
        let group = receipt.group
        GroupReceiptHeader(group: group)
        ReceiptDivider()
        if receipt.expenses.isEmpty {
            ReceiptNote(L10n.t(.group_detail_no_expenses))
        } else {
            ReceiptSection(title: L10n.t(.group_detail_tab_expenses)) {
                ForEach(receipt.expenses) { expense in
                    let everyone = group.participants.allSatisfy { expense.beneficiaryIds.contains($0.id) }
                    ReceiptLine(
                        label: expense.name,
                        amount: money.format(expense.total),
                        detail: L10n.t(.group_receipt_expense, DateText.weekdayDate(expense.date),
                                       initials(expense.payers.map(\.participantId)),
                                       everyone ? L10n.t(.group_receipt_for_all) : initials(expense.beneficiaryIds)),
                        action: onExpense.map { open in { open(expense.id) } }
                    )
                }
            }
        }
        ReceiptTotalDivider()
        ReceiptTotal(label: L10n.t(.expense_details_total), amount: money.format(receipt.total))
    }

    /// An expense can arrive before a participant who just joined, so one may be missing a moment.
    private func initials(_ ids: [String]) -> String {
        ids.compactMap { receipt.group.participant($0)?.initials }.joined(separator: L10n.t(.list_separator))
    }
}

private struct GroupReceiptHeader: View {
    var group: Group

    var body: some View {
        let description = group.description.trimmingCharacters(in: .whitespaces)
        ReceiptHeader(
            title: group.name,
            subtitle: L10n.tn(.participants_count, group.participants.count, group.participants.count),
            description: description.isEmpty ? nil : description
        ) {
            IconTile(symbol: group.icon.symbol, size: 52, iconSize: 28)
        }
    }
}

/// Where everyone in a group stands and the payments that even it out, as a receipt.
struct BalancesReceiptScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @State private var balances = Live<GroupBalances?>()

    var body: some View {
        balances.view { value in
            if let value {
                ReceiptScaffold(
                    title: L10n.t(.balances_receipt_title),
                    shareLabel: L10n.t(.balances_receipt_share),
                    shareName: value.group.name,
                    isPending: value.syncStatus == .pending
                ) { _ in
                    BalancesReceiptContent(balances: value)
                }
            }
        }
        .live(balances, id: groupId) { Bridge.groupBalances(groupId) }
        .onChange(of: balances.value) { _, value in if case .some(.none) = value { router.pop() } }
    }
}

struct BalancesReceiptContent: View {
    var balances: GroupBalances
    @Environment(\.money) private var money

    var body: some View {
        let group = balances.group
        let settled = balances.settleUp.filter(\.isSettled).count
        GroupReceiptHeader(group: group)
        ReceiptDivider()
        ReceiptSection(title: L10n.t(.balances_who_paid_what)) {
            ForEach(balances.balances, id: \.participantId) { balance in
                if let participant = group.participant(balance.participantId) {
                    let net = balance.net
                    ReceiptLine(
                        label: participant.name,
                        amount: net.minorUnits > 0 ? L10n.t(.balances_net_positive, money.format(net)) : money.format(net),
                        detail: L10n.t(.balances_paid_spent, money.format(balance.paid), money.format(balance.spent)),
                        participant: participant,
                        amountColor: net.minorUnits < 0 ? K.error : K.onSurface
                    )
                }
            }
        }
        ReceiptDivider()
        ReceiptSection(
            title: L10n.t(.balances_how_to_settle_up),
            note: balances.settleUp.isEmpty ? L10n.t(.balances_all_settled) : L10n.t(.balances_settled_count, settled, balances.settleUp.count)
        ) {
            ForEach(Array(balances.settleUp.enumerated()), id: \.offset) { _, item in
                if let from = group.participant(item.fromId), let to = group.participant(item.toId) {
                    ReceiptLine(
                        label: L10n.t(.balances_pays, from.name.firstName, to.name.firstName),
                        amount: money.format(item.amount),
                        detail: item.isSettled ? L10n.t(.balances_settled_button) : nil
                    )
                }
            }
        }
        ReceiptTotalDivider()
        ReceiptTotal(label: L10n.t(.group_total_spent), amount: money.format(balances.total))
    }
}

#Preview("Balances receipt") {
    NavigationStack {
        ReceiptScaffold(title: "Balances", shareLabel: "Share", shareName: "Oaxaca", isPending: false) { _ in
            BalancesReceiptContent(balances: Samples.balances)
        }
    }
}

#Preview("Expense receipt, dark") {
    NavigationStack {
        ReceiptScaffold(title: "Expense", shareLabel: "Share", shareName: "Mezcal", isPending: true) { _ in
            ExpenseReceipt(details: ExpenseDetails(group: Samples.oaxaca, expense: Samples.expenses[1]))
        }
    }
    .preferredColorScheme(.dark)
}
