import SwiftUI

/// New expense and Edit expense share this form: icon and name, date and total, who paid what, and
/// whom it's split between, equally. React's `ExpenseForms.tsx`, Compose's `expenseform/`. The
/// amounts are read by `:domain`'s rules through the bridge, never here.
struct ExpenseFormValues {
    struct FormPayer: Identifiable, Hashable {
        var key: Int
        var participantId: String
        var amountText: String
        var id: Int { key }
    }

    var group: Group
    /// The number format's own, to read and fill in amounts.
    var decimalMark: DecimalMark
    var icon: ExpenseIcon = .receipt
    var name = ""
    var date = DateText.today()
    var payers: [FormPayer]
    var checkedIds: [String]

    init(group: Group, decimalMark: DecimalMark) {
        let me = group.participants.first { $0.id == group.meParticipantId } ?? group.participants.first
        self.group = group
        self.decimalMark = decimalMark
        payers = [FormPayer(key: 1, participantId: me?.id ?? "", amountText: "")]
        checkedIds = group.participants.map(\.id)
    }

    init(group: Group, expense: Expense, decimalMark: DecimalMark) {
        self.group = group
        self.decimalMark = decimalMark
        icon = expense.icon
        name = expense.name
        date = expense.date
        payers = expense.payers.enumerated().map { index, payer in
            FormPayer(key: index + 1, participantId: payer.participantId,
                      amountText: Bridge.formatAmountInput(payer.amount.minorUnits, decimalMark: decimalMark))
        }
        checkedIds = expense.beneficiaryIds
    }

    var total: Int64 {
        payers.reduce(0) { $0 + (Bridge.parseMinorUnits($1.amountText, decimalMark: decimalMark) ?? 0) }
    }

    /// Something is typed, but it can't be read as an amount.
    func isInvalid(_ payer: FormPayer) -> Bool {
        !payer.amountText.trimmingCharacters(in: .whitespaces).isEmpty
            && Bridge.parseMinorUnits(payer.amountText, decimalMark: decimalMark) == nil
    }

    func shares() -> [String: Int64] {
        let checked = group.participants.filter { checkedIds.contains($0.id) }
        guard !checked.isEmpty else { return [:] }
        return Dictionary(uniqueKeysWithValues: zip(checked.map(\.id), Bridge.splitEqually(total, parts: checked.count)))
    }

    var canSave: Bool {
        !name.trimmingCharacters(in: .whitespaces).isEmpty && !payers.contains(where: isInvalid) && total > 0 && !checkedIds.isEmpty
    }

    var draft: ExpenseDraftInput {
        ExpenseDraftInput(
            groupId: group.id, name: name, icon: icon, date: date,
            payers: payers.map { DraftPayerInput(participantId: $0.participantId, minorUnits: Bridge.parseMinorUnits($0.amountText, decimalMark: decimalMark) ?? 0) },
            beneficiaryIds: checkedIds
        )
    }
}

private struct ExpenseFormContent<Footer: View>: View {
    @Binding var values: ExpenseFormValues
    var focusNameOnOpen: Bool
    var error: String?
    @ViewBuilder var footer: () -> Footer
    @Environment(\.money) private var money
    @FocusState private var nameFocused: Bool

    private var group: Group { values.group }

    var body: some View {
        let total = values.total
        let shares = values.shares()
        let checkedCount = group.participants.filter { values.checkedIds.contains($0.id) }.count
        let free = group.participants.filter { p in !values.payers.contains { $0.participantId == p.id } }
        Form {
            Section {
                HStack(spacing: 12) {
                    Menu {
                        Picker(L10n.t(.expense_form_change_icon), selection: $values.icon) {
                            ForEach(ExpenseIcon.allCases, id: \.self) { icon in
                                Label(icon.label, systemImage: icon.symbol).tag(icon)
                            }
                        }
                    } label: {
                        IconTile(symbol: values.icon.symbol, container: K.secondaryContainer, content: K.onSecondaryContainer, size: 40, iconSize: 22, cornerRadius: 10)
                    }
                    .accessibilityLabel(L10n.t(.expense_form_change_icon))
                    TextField(L10n.t(.expense_form_name), text: $values.name, prompt: Text(L10n.t(.expense_form_name_placeholder)))
                        .focused($nameFocused)
                }
                DatePicker(L10n.t(.expense_form_date), selection: dateBinding, displayedComponents: .date)
                LabeledContent(L10n.t(.expense_form_total, group.currency)) {
                    Text(money.format(total, group.currency))
                        .font(.body.weight(.semibold).monospacedDigit())
                        .foregroundStyle(Color.primary)
                }
            } footer: {
                if let error { Text(error).foregroundStyle(.red) }
            }
            .onAppear { if focusNameOnOpen { nameFocused = true } }

            Section(L10n.t(.expense_form_paid_by)) {
                ForEach(Array(values.payers.enumerated()), id: \.element.key) { index, payer in
                    payerRow(index, payer)
                }
                .onDelete { offsets in
                    guard values.payers.count > 1 else { return }
                    values.payers.remove(atOffsets: offsets)
                }
                .deleteDisabled(values.payers.count < 2)
                if let next = free.first {
                    Button {
                        values.payers.append(.init(key: (values.payers.map(\.key).max() ?? 0) + 1, participantId: next.id, amountText: ""))
                    } label: {
                        Label(L10n.t(.expense_form_add_payer), systemImage: "plus.circle.fill")
                    }
                }
            }

            Section {
                ForEach(group.participants) { participant in
                    beneficiaryRow(participant, share: shares[participant.id])
                }
            } header: {
                HStack {
                    Text(L10n.t(.expense_form_for_whom))
                    Spacer()
                    let allChecked = checkedCount == group.participants.count
                    Button(allChecked ? L10n.t(.expense_form_clear_all) : L10n.t(.expense_form_select_all)) {
                        values.checkedIds = allChecked ? [] : group.participants.map(\.id)
                    }
                    .font(.footnote)
                    .textCase(nil)
                }
            } footer: {
                Text(checkedCount == 0 ? L10n.t(.expense_form_nobody) : L10n.tn(.expense_form_split_between, checkedCount, checkedCount))
                    .foregroundStyle(checkedCount == 0 ? Color.red : Color.secondary)
            }

            footer()
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var dateBinding: Binding<Date> {
        Binding(get: { DateText.date(fromIso: values.date) }, set: { values.date = DateText.iso($0) })
    }

    @ViewBuilder
    private func payerRow(_ index: Int, _ payer: ExpenseFormValues.FormPayer) -> some View {
        if let participant = group.participant(payer.participantId), let i = values.payers.firstIndex(where: { $0.key == payer.key }) {
            let takenElsewhere = Set(values.payers.filter { $0.key != payer.key }.map(\.participantId))
            let choices = group.participants.filter { !takenElsewhere.contains($0.id) }
            let invalid = values.isInvalid(payer)
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 10) {
                    ParticipantAvatar(participant, size: 28, borderWidth: 0)
                    Menu {
                        Picker(L10n.t(.expense_form_payer, index + 1), selection: $values.payers[i].participantId) {
                            ForEach(choices) { Text($0.name).tag($0.id) }
                        }
                    } label: {
                        HStack(spacing: 4) {
                            Text(participant.name).foregroundStyle(Color.primary).lineLimit(1)
                            Image(systemName: "chevron.up.chevron.down").font(.caption).foregroundStyle(.secondary)
                        }
                    }
                    .accessibilityLabel(L10n.t(.expense_form_payer, index + 1))
                    Spacer(minLength: 8)
                    HStack(spacing: 4) {
                        Text(Currency.symbol(group.currency)).foregroundStyle(.secondary)
                        TextField(Bridge.formatAmountInput(0, decimalMark: values.decimalMark), text: $values.payers[i].amountText)
                            .font(.body.monospacedDigit())
                            .keyboardType(.decimalPad)
                            .multilineTextAlignment(.trailing)
                            .foregroundStyle(invalid ? Color.red : Color.primary)
                            .accessibilityLabel(L10n.t(.expense_form_amount_paid_by, participant.name))
                    }
                    .frame(maxWidth: 140)
                }
                if invalid {
                    Text(L10n.t(.expense_form_amount_invalid)).font(.footnote).foregroundStyle(.red)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
        }
    }

    private func beneficiaryRow(_ participant: Participant, share: Int64?) -> some View {
        let checked = values.checkedIds.contains(participant.id)
        return Button {
            if checked { values.checkedIds.removeAll { $0 == participant.id } } else { values.checkedIds.append(participant.id) }
        } label: {
            HStack(spacing: 12) {
                ParticipantAvatar(participant, size: 28, borderWidth: 0)
                Text(participant.name).foregroundStyle(Color.primary).lineLimit(1)
                Spacer(minLength: 0)
                Text(share.map { money.format($0, group.currency) } ?? L10n.t(.expense_form_no_share))
                    .font(.subheadline.monospacedDigit())
                    .foregroundStyle(.secondary)
                Checkmark(shown: checked)
            }
        }
        .accessibilityAddTraits(checked ? .isSelected : [])
    }
}

struct NewExpenseScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @Environment(\.money) private var money
    @State private var values: ExpenseFormValues?
    @State private var saving = false
    @State private var error: String?

    var body: some View {
        SwiftUI.Group {
            if let binding = Binding($values) {
                ExpenseFormContent(values: binding, focusNameOnOpen: true, error: error) { EmptyView() }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.new_expense_title), actionLabel: L10n.t(.new_expense_save),
                        actionEnabled: (values?.canSave ?? false) && !saving,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
        }
        .navigationBarTitleDisplayMode(.inline)
        .task {
            guard values == nil else { return }
            do {
                guard let group = try await Bridge.getGroup(groupId) else {
                    router.sheet = nil
                    return
                }
                values = ExpenseFormValues(group: group, decimalMark: money.decimalMark)
            } catch {
                print("Could not load group: \(error)")
                router.sheet = nil
            }
        }
    }

    private func save() async {
        guard let values, values.canSave, !saving else { return }
        saving = true
        error = nil
        do {
            _ = try await Bridge.createExpense(values.draft)
            router.sheet = nil
        } catch {
            print("Could not create expense: \(error)")
            saving = false
            self.error = L10n.t(.error_generic)
        }
    }
}

struct EditExpenseScreen: View {
    var groupId: String
    var expenseId: String
    @Environment(Router.self) private var router
    @Environment(\.money) private var money
    @State private var values: ExpenseFormValues?
    @State private var expenseName = ""
    @State private var saving = false
    @State private var error: String?
    @State private var deleteVisible = false

    var body: some View {
        SwiftUI.Group {
            if let binding = Binding($values) {
                ExpenseFormContent(values: binding, focusNameOnOpen: false, error: error) {
                    Section {
                        Button(L10n.t(.edit_expense_delete), role: .destructive) { deleteVisible = true }
                            .frame(maxWidth: .infinity)
                            .disabled(saving)
                    }
                }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.edit_expense_title), actionLabel: L10n.t(.edit_expense_save),
                        actionEnabled: (values?.canSave ?? false) && !saving,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
        }
        .navigationBarTitleDisplayMode(.inline)
        .confirmationDialog(L10n.t(.edit_expense_delete_title, expenseName), isPresented: $deleteVisible, titleVisibility: .visible) {
            Button(L10n.t(.edit_expense_delete_confirm), role: .destructive) { Task { await delete() } }
            Button(L10n.t(.edit_expense_delete_cancel), role: .cancel) {}
        } message: {
            Text(L10n.t(.edit_expense_delete_body))
        }
        .task {
            guard values == nil else { return }
            do {
                guard let editable = try await Bridge.getExpenseForEdit(groupId, expenseId) else {
                    router.sheet = nil
                    return
                }
                expenseName = editable.expense.name
                values = ExpenseFormValues(group: editable.group, expense: editable.expense, decimalMark: money.decimalMark)
            } catch {
                print("Could not load expense: \(error)")
                router.sheet = nil
            }
        }
    }

    private func save() async {
        guard let values, values.canSave, !saving else { return }
        saving = true
        error = nil
        do {
            _ = try await Bridge.updateExpense(groupId, expenseId, values.draft)
            router.sheet = nil
        } catch {
            print("Could not update expense: \(error)")
            saving = false
            self.error = L10n.t(.error_generic)
        }
    }

    private func delete() async {
        saving = true
        do {
            try await Bridge.deleteExpense(groupId, expenseId)
            router.sheet = nil
            // Deleting from there returns to where the expense was opened from.
            router.expenseDeleted(expenseId)
        } catch {
            print("Could not delete expense: \(error)")
            saving = false
            self.error = L10n.t(.error_generic)
        }
    }
}

#Preview("New expense") {
    NavigationStack {
        ExpenseFormPreview()
    }
}

#Preview("New expense, dark") {
    NavigationStack {
        ExpenseFormPreview()
    }
    .preferredColorScheme(.dark)
}

private struct ExpenseFormPreview: View {
    @State var values = ExpenseFormValues(group: Samples.oaxaca, expense: Samples.expenses[1], decimalMark: .point)
    var body: some View { ExpenseFormContent(values: $values, focusNameOnOpen: false, error: nil) { EmptyView() } }
}
