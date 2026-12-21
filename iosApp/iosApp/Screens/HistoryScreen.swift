import SwiftUI

// Who did what in a group, and when. The texts are put together as React's `history.tsx` and
// Compose's `HistoryMapper` do: change them together.

/// Apart by more than this, an entry says both when it was done and when it was synced.
private let syncedLater: Int64 = 60 * 60 * 1000

private func date(_ millis: Int64) -> Date { Date(timeIntervalSince1970: TimeInterval(millis) / 1000) }

/// When the others got it, if that was much later than when it was done: it was done offline.
private func syncedAt(_ item: HistoryItem) -> Int64? {
    guard let recordedAt = item.recordedAt, abs(recordedAt - item.at) > syncedLater else { return nil }
    return recordedAt
}

/// The day it's listed under: the one the others got it, so nothing turns up unseen further down.
private func dayOf(_ item: HistoryItem) -> String { DateText.iso(date(syncedAt(item) ?? item.at)) }

/// "Today", "Yesterday" or "Fri, Nov 8, 2024".
private func formatDay(_ day: String) -> String {
    let now = Date()
    if day == DateText.iso(now) { return L10n.t(.history_today) }
    if let yesterday = Calendar.current.date(byAdding: .day, value: -1, to: now), day == DateText.iso(yesterday) {
        return L10n.t(.history_yesterday)
    }
    return DateText.weekdayDate(day)
}

private struct Describe {
    var money: MoneyFormat

    func text(_ value: String?) -> String { (value?.isEmpty ?? true) ? L10n.t(.history_nothing) : value! }
    func person(_ name: String?) -> String { name ?? L10n.t(.history_someone) }
    func amount(_ value: Money?) -> String { value.map(money.format) ?? text(nil) }

    /// As it's stored if it can't be read.
    func day(_ value: String?) -> String {
        guard let value, value.wholeMatch(of: /\d{4}-\d{2}-\d{2}/) != nil else { return text(value) }
        return DateText.weekdayDate(value)
    }

    func change(_ change: HistoryChange) -> String {
        let from = change.from, to = change.to
        switch change.kind {
        case .name: return L10n.t(.history_change_name, text(from), text(to))
        case .description: return L10n.t(.history_change_description, text(from), text(to))
        case .icon: return L10n.t(.history_change_icon)
        case .currency: return L10n.t(.history_change_currency, text(from), text(to))
        case .date: return L10n.t(.history_change_date, day(from), day(to))
        case .total: return L10n.t(.history_change_total, amount(change.fromAmount), amount(change.toAmount))
        case .payer: return L10n.t(.history_change_payer, person(change.person), amount(change.fromAmount), amount(change.toAmount))
        case .splitAdded: return L10n.t(.history_change_split_added, person(change.person))
        case .splitRemoved: return L10n.t(.history_change_split_removed, person(change.person))
        case .participantAdded: return L10n.t(.history_change_participant_added, person(change.person))
        case .participantRemoved: return L10n.t(.history_change_participant_removed, person(change.person))
        case .participantRenamed: return L10n.t(.history_change_participant_renamed, text(from), text(to))
        case .unknown: return L10n.t(.history_change_unknown)
        }
    }

    func title(_ item: HistoryItem, who: String, ofExpense: Bool) -> String {
        switch item.type {
        case .expenseAdded:
            ofExpense ? L10n.t(.history_this_added, who) : L10n.t(.history_expense_added, who, text(item.name), amount(item.amount))
        case .expenseChanged:
            ofExpense ? L10n.t(.history_this_changed, who) : L10n.t(.history_expense_changed, who, text(item.name))
        case .expenseDeleted:
            ofExpense ? L10n.t(.history_this_deleted, who) : L10n.t(.history_expense_deleted, who, text(item.name), amount(item.amount))
        case .paymentRecorded: L10n.t(.history_payment_recorded, who)
        case .paymentUndone: L10n.t(.history_payment_undone, who)
        case .groupCreated: L10n.t(.history_group_created, who)
        case .groupChanged: L10n.t(.history_group_changed, who)
        case .joined: L10n.t(.history_joined, who)
        case .identityChanged: L10n.t(.history_identity_changed, who)
        case .left: L10n.t(.history_left, who)
        case .memberRemoved:
            item.name == nil ? L10n.t(.history_member_removed_unknown, who) : L10n.t(.history_member_removed, who, item.name!)
        case .linkReset: L10n.t(.history_link_reset, who)
        case .unknown: L10n.t(.history_unknown, who)
        }
    }

    func details(_ item: HistoryItem, who: String) -> [String] {
        switch item.type {
        case .paymentRecorded, .paymentUndone:
            [L10n.t(.history_payment, person(item.from), person(item.to), amount(item.amount))]
        case .identityChanged:
            [L10n.t(.history_change_who, person(item.from), who)]
        default:
            item.changes.map(change)
        }
    }
}

/// One entry of a history. `listedUnder` is the day in the heading above it, which its times then
/// leave out; `ofExpense` is for the history of one expense, which it then doesn't name.
struct HistoryEntryRow: View {
    var item: HistoryItem
    var listedUnder: String? = nil
    var ofExpense = false
    var action: (() -> Void)? = nil
    @Environment(\.money) private var money

    var body: some View {
        if let action {
            Button(action: action) { content.contentShape(Rectangle()) }.buttonStyle(.plain)
        } else {
            content
        }
    }

    private func time(_ millis: Int64) -> String {
        let when = date(millis)
        let time = when.formatted(date: .omitted, time: .shortened)
        let day = DateText.iso(when)
        return day == listedUnder ? time : L10n.t(.history_day_time, formatDay(day), time)
    }

    private var content: some View {
        let describe = Describe(money: money)
        let who = describe.person(item.actor?.name)
        let synced = syncedAt(item)
        let done = time(item.at)
        let when = HStack(spacing: 6) {
            if item.recordedAt == nil { SyncPendingIcon() }
            Text(synced.map { "\(done) · \(L10n.t(.history_synced, time($0)))" } ?? done)
                .font(.kokoCaption.monospacedDigit())
                .foregroundStyle(K.onSurfaceVariant)
        }
        .fixedSize()
        return HStack(alignment: .top, spacing: 12) {
            if let actor = item.actor {
                ParticipantAvatar(actor, size: 36, borderWidth: 0)
            } else {
                Text("?")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(K.onSurfaceVariant)
                    .frame(width: 36, height: 36)
                    .background(K.surfaceContainerHighest, in: Circle())
            }
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .firstTextBaseline, spacing: 12) {
                    Text(describe.title(item, who: who, ofExpense: ofExpense)).font(.kokoBody).foregroundStyle(K.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    // With when it was synced it's too long to go beside the title.
                    if synced == nil { when }
                }
                ForEach(Array(describe.details(item, who: who).enumerated()), id: \.offset) { _, detail in
                    Text(detail).font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant)
                }
                if synced != nil { when.padding(.top, 2) }
            }
            .padding(.top, 6)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
    }
}

/// Who did what in a group, and when, a day at a time.
struct HistoryScreen: View {
    var groupId: String
    @Environment(Router.self) private var router
    @State private var limit = 50
    @State private var history = Live<GroupHistory?>()
    /// Asking for more starts a new query; what was there stays until it answers.
    @State private var shown: GroupHistory?

    var body: some View {
        SwiftUI.Group {
            if let shown, !history.failed {
                list(shown)
            } else {
                LoadingState(failed: history.failed, retry: history.retry)
            }
        }
        .background(K.surface)
        .navigationTitle(L10n.t(.history_title))
        .kokoNavigationBar()
        .live(history, id: limit) { Bridge.groupHistory(groupId, limit: limit) }
        .onChange(of: history.value) { _, value in
            if case .some(.some(let value)) = value { shown = value }
            if case .some(.none) = value { router.pop() }
        }
    }

    private func list(_ history: GroupHistory) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 0) {
                ForEach(byDay(history.items), id: \.items[0].id) { day in
                    Text(formatDay(day.day)).font(.kokoTitleSmall).foregroundStyle(K.primary)
                        .padding(.horizontal, 16).padding(.top, 16).padding(.bottom, 4)
                    ForEach(day.items) { item in
                        HistoryEntryRow(
                            item: item,
                            listedUnder: day.day,
                            action: item.expenseId.flatMap { id in item.hasExpense ? { router.push(.expense(groupId: groupId, expenseId: id)) } : nil }
                        )
                    }
                }
                if history.hasMore {
                    Button(L10n.t(.history_show_more)) { limit += 50 }.buttonStyle(.kokoText).frame(maxWidth: .infinity).padding(8)
                }
                if history.items.isEmpty && history.isUpToDate {
                    Text(L10n.t(.history_empty)).font(.kokoTitleMedium).multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity).padding(.horizontal, 32).padding(.top, 48)
                }
                if history.isOlderThanHistory || history.isLate {
                    Text(L10n.t(history.isLate ? .history_not_up_to_date : .history_incomplete))
                        .font(.kokoBodySmall).foregroundStyle(K.onSurfaceVariant).multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity).padding(.horizontal, 32).padding(.top, 16)
                }
            }
            .frame(maxWidth: 600)
            .frame(maxWidth: .infinity)
            .padding(.bottom, 16)
        }
    }

    /// Keeps the order: entries waiting to sync come first, even if that puts an older day on top.
    private func byDay(_ items: [HistoryItem]) -> [(day: String, items: [HistoryItem])] {
        var days: [(day: String, items: [HistoryItem])] = []
        for item in items {
            let day = dayOf(item)
            if days.last?.day == day { days[days.count - 1].items.append(item) } else { days.append((day, [item])) }
        }
        return days
    }
}
