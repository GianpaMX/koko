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

private struct ExpenseFormContent: View {
    @Binding var values: ExpenseFormValues
    var focusNameOnOpen: Bool
    @Environment(\.money) private var money
    @FocusState private var nameFocused: Bool

    private var group: Group { values.group }

    var body: some View {
        let total = values.total
        let shares = values.shares()
        let checkedCount = group.participants.filter { values.checkedIds.contains($0.id) }.count
        let free = group.participants.filter { p in !values.payers.contains { $0.participantId == p.id } }
        FormColumn {
            HStack(alignment: .bottom, spacing: 12) {
                Menu {
                    Picker(L10n.t(.expense_form_change_icon), selection: $values.icon) {
                        ForEach(ExpenseIcon.allCases, id: \.self) { icon in
                            Label { Text(icon.label) } icon: { Image(icon.symbol) }.tag(icon)
                        }
                    }
                } label: {
                    IconTile(symbol: values.icon.symbol, container: K.secondaryContainer, content: K.onSecondaryContainer, size: 56, iconSize: 28)
                }
                .accessibilityLabel(L10n.t(.expense_form_change_icon))
                VStack(alignment: .leading, spacing: 4) {
                    Text(L10n.t(.expense_form_name)).font(.kokoCaption).foregroundStyle(nameFocused ? K.primary : K.onSurfaceVariant).padding(.horizontal, 4)
                    TextField(L10n.t(.expense_form_name_placeholder), text: $values.name)
                        .font(.kokoBody)
                        .focused($nameFocused)
                        .padding(.horizontal, 16)
                        .frame(minHeight: 56)
                        .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(nameFocused ? K.primary : K.outline, lineWidth: nameFocused ? 2 : 1))
                }
            }
            .onAppear { if focusNameOnOpen { nameFocused = true } }

            HStack(alignment: .bottom, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(L10n.t(.expense_form_date)).font(.kokoCaption).foregroundStyle(K.onSurfaceVariant).padding(.horizontal, 4)
                    HStack(spacing: 8) {
                        KIcon("calendar", size: 20).foregroundStyle(K.onSurfaceVariant)
                        DatePicker(L10n.t(.expense_form_date), selection: dateBinding, displayedComponents: .date)
                            .labelsHidden()
                            .datePickerStyle(.compact)
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, 12)
                    .frame(minHeight: 56)
                    .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(K.outline))
                }
                .frame(maxWidth: .infinity)
                VStack(alignment: .trailing, spacing: 0) {
                    Text(L10n.t(.expense_form_total, group.currency)).font(.kokoCaptionMedium)
                    Text(money.format(total, group.currency))
                        .font(.system(size: 20, weight: .semibold).monospacedDigit())
                        .lineLimit(1)
                        .minimumScaleFactor(0.6)
                }
                .foregroundStyle(K.onPrimaryContainer)
                .padding(.horizontal, 16)
                .frame(maxWidth: .infinity, minHeight: 56, alignment: .trailing)
                .background(K.primaryContainer, in: RoundedRectangle(cornerRadius: 12))
            }

            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text(L10n.t(.expense_form_paid_by)).font(.kokoTitleSmall).foregroundStyle(K.primary)
                    Spacer()
                    if let next = free.first {
                        Button {
                            values.payers.append(.init(key: (values.payers.map(\.key).max() ?? 0) + 1, participantId: next.id, amountText: ""))
                        } label: {
                            Label { Text(L10n.t(.expense_form_add_payer)) } icon: { KIcon("plus", size: 18) }
                        }
                        .buttonStyle(.koko(.text, small: true))
                    }
                }
                .frame(minHeight: 40)
                ForEach(Array(values.payers.enumerated()), id: \.element.key) { index, payer in
                    payerRow(index, payer)
                }
            }

            Divider().overlay(K.outlineVariant)

            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text(L10n.t(.expense_form_for_whom)).font(.kokoTitleSmall).foregroundStyle(K.primary)
                    Spacer()
                    let allChecked = checkedCount == group.participants.count
                    Button(allChecked ? L10n.t(.expense_form_clear_all) : L10n.t(.expense_form_select_all)) {
                        values.checkedIds = allChecked ? [] : group.participants.map(\.id)
                    }
                    .buttonStyle(.koko(.text, small: true))
                }
                .frame(minHeight: 40)
                .padding(.bottom, 4)
                ForEach(group.participants) { participant in
                    beneficiaryRow(participant, share: shares[participant.id])
                }
                Text(checkedCount == 0 ? L10n.t(.expense_form_nobody) : L10n.tn(.expense_form_split_between, checkedCount, checkedCount))
                    .font(.kokoCaption)
                    .foregroundStyle(checkedCount == 0 ? K.error : K.onSurfaceVariant)
                    .padding(.leading, 52)
                    .padding(.top, 4)
            }
        }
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
            VStack(alignment: .trailing, spacing: 4) {
                HStack(spacing: 10) {
                    ParticipantAvatar(participant, size: 40, borderWidth: 0)
                    Menu {
                        Picker(L10n.t(.expense_form_payer, index + 1), selection: $values.payers[i].participantId) {
                            ForEach(choices) { Text($0.name).tag($0.id) }
                        }
                    } label: {
                        HStack {
                            Text(participant.name).font(.kokoBody).foregroundStyle(K.onSurface).lineLimit(1)
                            Spacer(minLength: 0)
                            KIcon("chevron.up.chevron.down").foregroundStyle(K.onSurfaceVariant)
                        }
                        .padding(.leading, 16)
                        .padding(.trailing, 8)
                        .frame(minHeight: 56)
                        .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(K.outline))
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L10n.t(.expense_form_payer, index + 1))
                    HStack(spacing: 4) {
                        Text(Currency.symbol(group.currency)).font(.kokoBody).foregroundStyle(K.onSurfaceVariant)
                        TextField(Bridge.formatAmountInput(0, decimalMark: values.decimalMark), text: $values.payers[i].amountText)
                            .font(.kokoBody.monospacedDigit())
                            .keyboardType(.decimalPad)
                            .multilineTextAlignment(.trailing)
                            .accessibilityLabel(L10n.t(.expense_form_amount_paid_by, participant.name))
                    }
                    .padding(.horizontal, 12)
                    .frame(width: 112, height: 56)
                    .overlay(RoundedRectangle(cornerRadius: 4).strokeBorder(invalid ? K.error : K.outline))
                    if values.payers.count > 1 {
                        Button { values.payers.removeAll { $0.key == payer.key } } label: {
                            KIcon("minus.circle", size: 20).foregroundStyle(K.onSurfaceVariant).frame(width: 32, height: 40)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(L10n.t(.expense_form_remove_payer, participant.name))
                    }
                }
                if invalid {
                    Text(L10n.t(.expense_form_amount_invalid)).font(.kokoCaption).foregroundStyle(K.error)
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
                Image(systemName: checked ? "checkmark.square.fill" : "square")
                    .font(.system(size: 20))
                    .foregroundStyle(checked ? K.primary : K.onSurfaceVariant)
                    .frame(width: 40)
                ParticipantAvatar(participant, size: 36, borderWidth: 0)
                Text(participant.name).font(.kokoBody).foregroundStyle(K.onSurface).lineLimit(1)
                Spacer(minLength: 0)
                Text(share.map { money.format($0, group.currency) } ?? L10n.t(.expense_form_no_share))
                    .font(.kokoBodySmall.monospacedDigit())
                    .foregroundStyle(share != nil ? K.onSurface : K.onSurfaceVariant)
            }
            .frame(height: 56)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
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
                VStack(spacing: 0) {
                    if let error { Text(error).font(.kokoBodySmall).foregroundStyle(K.error) }
                    ExpenseFormContent(values: binding, focusNameOnOpen: true)
                }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.new_expense_title), actionLabel: L10n.t(.new_expense_save),
                        actionEnabled: (values?.canSave ?? false) && !saving,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
        }
        .kokoNavigationBar()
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
                VStack(spacing: 0) {
                    if let error { Text(error).font(.kokoBodySmall).foregroundStyle(K.error) }
                    ExpenseFormContent(values: binding, focusNameOnOpen: false)
                }
            } else {
                ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .toolbar {
            FormToolbar(title: L10n.t(.edit_expense_title), actionLabel: L10n.t(.edit_expense_save),
                        actionEnabled: (values?.canSave ?? false) && !saving,
                        onClose: { router.sheet = nil }, onAction: { Task { await save() } })
            ToolbarItem(placement: .topBarTrailing) {
                Button { deleteVisible = true } label: { Image(systemName: "trash") }
                    .disabled(saving)
                    .accessibilityLabel(L10n.t(.edit_expense_delete))
            }
        }
        .kokoNavigationBar()
        .confirmDelete($deleteVisible, title: L10n.t(.edit_expense_delete_title, expenseName), message: L10n.t(.edit_expense_delete_body),
                       confirm: L10n.t(.edit_expense_delete_confirm), dismiss: L10n.t(.edit_expense_delete_cancel)) {
            Task { await delete() }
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
    var body: some View { ExpenseFormContent(values: $values, focusNameOnOpen: false) }
}
