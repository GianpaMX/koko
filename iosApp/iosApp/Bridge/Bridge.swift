import Foundation
import KokoKit

/// Koko's use cases, typed: the counterpart of `reactApp/src/kmp/bridge.ts`. Entities cross as
/// JSON (`BridgeDtos.kt`); nothing here holds a business rule.
enum Bridge {
    private static var kotlin: KokoBridge { KokoBridge.shared }
    private static let encoder = JSONEncoder()
    private static let decoder = JSONDecoder()

    static func decode<T: Decodable>(_ json: String, as type: T.Type = T.self) throws -> T {
        try decoder.decode(T.self, from: Data(json.utf8))
    }

    private static func encode<T: Encodable>(_ value: T) throws -> String {
        String(decoding: try encoder.encode(value), as: UTF8.self)
    }

    private static func decodeResult<T: Decodable>(_ json: String?) throws -> T {
        try decode(json ?? "null")
    }

    // MARK: Start-up

    static func initialize() throws { try kotlin.initialize() }
    static func isSignedIn() throws -> Bool { try kotlin.isSignedIn() }
    static func signIn() async throws { _ = try await kotlin.signIn() }

    // MARK: One-off use cases

    static func getGroup(_ groupId: String) async throws -> Group? {
        try decodeResult(try await kotlin.getGroup(groupId: groupId))
    }

    static func getGroupForEdit(_ groupId: String) async throws -> EditableGroup? {
        try decodeResult(try await kotlin.getGroupForEdit(groupId: groupId))
    }

    static func getExpenseForEdit(_ groupId: String, _ expenseId: String) async throws -> EditableExpense? {
        try decodeResult(try await kotlin.getExpenseForEdit(groupId: groupId, expenseId: expenseId))
    }

    static func createGroup(_ input: NewGroupInput) async throws -> Group {
        try decodeResult(try await kotlin.createGroup(inputJson: encode(input)))
    }

    static func updateGroup(_ input: GroupEditInput) async throws -> Group {
        try decodeResult(try await kotlin.updateGroup(inputJson: encode(input)))
    }

    static func deleteGroup(_ groupId: String) async throws {
        try await kotlin.deleteGroup(groupId: groupId)
    }

    static func createExpense(_ input: ExpenseDraftInput) async throws -> Expense {
        try decodeResult(try await kotlin.createExpense(inputJson: encode(input)))
    }

    static func updateExpense(_ groupId: String, _ expenseId: String, _ input: ExpenseDraftInput) async throws -> Expense {
        try decodeResult(try await kotlin.updateExpense(groupId: groupId, expenseId: expenseId, inputJson: encode(input)))
    }

    static func deleteExpense(_ groupId: String, _ expenseId: String) async throws {
        try await kotlin.deleteExpense(groupId: groupId, expenseId: expenseId)
    }

    /// `minorUnits` are of the group's currency.
    static func recordSettlement(_ groupId: String, from: String, to: String, minorUnits: Int64) async throws -> Settlement {
        try decodeResult(try await kotlin.recordSettlement(groupId: groupId, fromId: from, toId: to, minorUnits: minorUnits))
    }

    static func deleteSettlement(_ groupId: String, _ settlementId: String) async throws {
        try await kotlin.deleteSettlement(groupId: groupId, settlementId: settlementId)
    }

    static func setMeParticipant(_ groupId: String, _ participantId: String) async throws {
        try await kotlin.setMeParticipant(groupId: groupId, participantId: participantId)
    }

    static func addMeParticipant(_ groupId: String, name: String) async throws -> Participant {
        try decodeResult(try await kotlin.addMeParticipant(groupId: groupId, name: name))
    }

    static func joinGroup(_ groupId: String, inviteToken: String) async throws -> JoinResult {
        try decodeResult(try await kotlin.joinGroup(groupId: groupId, inviteToken: inviteToken))
    }

    static func removeMember(_ groupId: String, uid: String) async throws {
        try await kotlin.removeMember(groupId: groupId, uid: uid)
    }

    static func resetInviteLink(_ groupId: String) async throws {
        try await kotlin.resetInviteLink(groupId: groupId)
    }

    // MARK: Links

    static func buildJoinLink(_ groupId: String, inviteToken: String) -> String {
        kotlin.buildJoinLink(groupId: groupId, inviteToken: inviteToken)
    }

    /// The join link in `text`, if it has one.
    static func inviteIn(_ text: String) -> Invite? {
        (try? decode(kotlin.inviteIn(text: text), as: Invite?.self)) ?? nil
    }

    // MARK: Settings

    static func getDefaultCurrency() -> String { (try? kotlin.getDefaultCurrency()) ?? "MXN" }
    static func setDefaultCurrency(_ code: String) async throws { try await kotlin.setDefaultCurrency(code: code) }

    /// The group that was open when the app was last left, to reopen it; nil if it was on the list.
    static func getLastOpenedGroup() -> String? { (try? kotlin.getLastOpenedGroup()) ?? nil }

    /// Remembers the open group (nil: none is), for the next launch to reopen.
    static func setLastOpenedGroup(_ groupId: String?) async throws { try await kotlin.setLastOpenedGroup(groupId: groupId) }

    /// Whether this device lists the group (it has a "me" there): only a listed group is reopened.
    static func isGroupListed(_ groupId: String) async throws -> Bool {
        try await kotlin.isGroupListed(groupId: groupId).boolValue
    }

    static func getThemePreference() -> ThemePreference {
        (try? kotlin.getThemePreference()).flatMap(ThemePreference.init(rawValue:)) ?? .system
    }

    static func setThemePreference(_ preference: ThemePreference) async throws {
        try await kotlin.setThemePreference(preference: preference.rawValue)
    }

    /// Whether this device may send crash reports (off until turned on in Settings).
    static func getCrashReportsEnabled() -> Bool { (try? kotlin.getCrashReportsEnabled()) ?? false }

    static func setCrashReportsEnabled(_ enabled: Bool) async throws {
        try await kotlin.setCrashReportsEnabled(enabled: enabled)
    }

    static func getNumberLocales() -> [NumberLocale] {
        (try? kotlin.getNumberLocales()).flatMap { try? decode($0, as: [NumberLocale].self) } ?? [.device]
    }

    /// The chosen one's key.
    static func getNumberLocale() -> String { (try? kotlin.getNumberLocale()) ?? NumberLocale.device.key }
    static func setNumberLocale(_ key: String) async throws { try await kotlin.setNumberLocale(key: key) }

    // MARK: Rules the forms apply as the user types

    /// Equal shares of `minorUnits` in order; cents left over go one each to the first shares.
    static func splitEqually(_ minorUnits: Int64, parts: Int) -> [Int64] {
        kotlin.splitEqually(minorUnits: minorUnits, parts: Int32(parts)).map { $0.int64Value }
    }

    static func initialsOf(_ name: String) -> String { kotlin.initialsOf(name: name) }

    /// Nil if `text` can't be read as an amount. `decimalMark` is the number format's own.
    static func parseMinorUnits(_ text: String, decimalMark: DecimalMark) -> Int64? {
        kotlin.parseMinorUnits(text: text, decimalMark: decimalMark.rawValue)?.int64Value
    }

    /// What an amount field starts with for a stored amount.
    static func formatAmountInput(_ minorUnits: Int64, decimalMark: DecimalMark) -> String {
        kotlin.formatAmountInput(minorUnits: minorUnits, decimalMark: decimalMark.rawValue)
    }

    // MARK: Live queries

    typealias Listener = (@escaping (String) -> Void, @escaping (String) -> Void) -> Subscription

    static func groupSummaries() -> Listener { { kotlin.observeGroupSummaries(onData: $0, onError: $1) } }

    static func groupSummary(_ groupId: String) -> Listener {
        { kotlin.observeGroupSummary(groupId: groupId, onData: $0, onError: $1) }
    }

    static func groupExpenses(_ groupId: String) -> Listener {
        { kotlin.observeGroupExpenses(groupId: groupId, onData: $0, onError: $1) }
    }

    static func groupBalances(_ groupId: String) -> Listener {
        { kotlin.observeGroupBalances(groupId: groupId, onData: $0, onError: $1) }
    }

    static func balanceDetails(_ groupId: String, _ participantId: String) -> Listener {
        { kotlin.observeBalanceDetails(groupId: groupId, participantId: participantId, onData: $0, onError: $1) }
    }

    static func groupReceipt(_ groupId: String) -> Listener {
        { kotlin.observeGroupReceipt(groupId: groupId, onData: $0, onError: $1) }
    }

    static func expenseDetails(_ groupId: String, _ expenseId: String) -> Listener {
        { kotlin.observeExpenseDetails(groupId: groupId, expenseId: expenseId, onData: $0, onError: $1) }
    }

    /// The latest `limit` entries of the group's history; nil if there's no such group.
    static func groupHistory(_ groupId: String, limit: Int) -> Listener {
        { kotlin.observeGroupHistory(groupId: groupId, limit: Int32(limit), onData: $0, onError: $1) }
    }

    static func expenseHistory(_ groupId: String, _ expenseId: String) -> Listener {
        { kotlin.observeExpenseHistory(groupId: groupId, expenseId: expenseId, onData: $0, onError: $1) }
    }

    static func groupMembers(_ groupId: String) -> Listener {
        { kotlin.observeGroupMembers(groupId: groupId, onData: $0, onError: $1) }
    }
}
