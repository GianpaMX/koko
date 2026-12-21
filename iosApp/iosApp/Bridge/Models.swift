import Foundation

// The bridge's JSON DTOs (`bridge/.../BridgeDtos.kt`), as `reactApp/src/types.ts` reads them.

/// An enum read from the bridge as its Kotlin name, with a value for a name it doesn't know.
protocol BridgeEnum: RawRepresentable, Codable, Hashable, CaseIterable where RawValue == String {
    static var fallback: Self { get }
}

extension BridgeEnum {
    init(from decoder: Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = Self(rawValue: raw) ?? Self.fallback
    }
}

enum ThemePreference: String, BridgeEnum {
    case system = "System", light = "Light", dark = "Dark"
    static let fallback = ThemePreference.system
}

enum SyncStatus: String, BridgeEnum {
    case synced = "Synced", pending = "Pending"
    static let fallback = SyncStatus.synced
}

enum GroupIcon: String, BridgeEnum {
    case landscape = "Landscape", home = "Home", flight = "Flight", restaurant = "Restaurant"
    case sportsTennis = "SportsTennis", celebration = "Celebration", directionsCar = "DirectionsCar"
    case shoppingCart = "ShoppingCart"
    static let fallback = GroupIcon.landscape
}

enum ExpenseIcon: String, BridgeEnum {
    case receipt = "Receipt", restaurant = "Restaurant", coffee = "Coffee", drinks = "Drinks"
    case groceries = "Groceries", lodging = "Lodging", travel = "Travel", transit = "Transit"
    case taxi = "Taxi", car = "Car", gas = "Gas", parking = "Parking", ticket = "Ticket"
    case movies = "Movies", music = "Music", party = "Party", sports = "Sports"
    static let fallback = ExpenseIcon.receipt
}

enum AvatarColorName: String, BridgeEnum {
    case pink = "Pink", blue = "Blue", green = "Green", orange = "Orange", purple = "Purple"
    case sky = "Sky", red = "Red", gray = "Gray"
    static let fallback = AvatarColorName.pink
}

enum ActivityType: String, BridgeEnum {
    case expenseAdded = "ExpenseAdded", expenseChanged = "ExpenseChanged", expenseDeleted = "ExpenseDeleted"
    case paymentRecorded = "PaymentRecorded", paymentUndone = "PaymentUndone"
    case groupCreated = "GroupCreated", groupChanged = "GroupChanged", joined = "Joined"
    case identityChanged = "IdentityChanged", left = "Left", memberRemoved = "MemberRemoved"
    case linkReset = "LinkReset", unknown = "Unknown"
    static let fallback = ActivityType.unknown
}

enum ActivityChangeKind: String, BridgeEnum {
    case name = "Name", description = "Description", icon = "Icon", currency = "Currency", date = "Date"
    case total = "Total", payer = "Payer", splitAdded = "SplitAdded", splitRemoved = "SplitRemoved"
    case participantAdded = "ParticipantAdded", participantRemoved = "ParticipantRemoved"
    case participantRenamed = "ParticipantRenamed", unknown = "Unknown"
    static let fallback = ActivityChangeKind.unknown
}

enum JoinResult: String, BridgeEnum {
    case joined = "Joined", invalidInvite = "InvalidInvite", offline = "Offline"
    static let fallback = JoinResult.invalidInvite
}

struct Money: Codable, Hashable {
    var minorUnits: Int64
    var currency: String
}

struct Participant: Codable, Hashable, Identifiable {
    var id: String
    var name: String
    var color: AvatarColorName
    var initials: String
}

struct Group: Codable, Hashable, Identifiable {
    var id: String
    var name: String
    var description: String
    var icon: GroupIcon
    var currency: String
    var participants: [Participant]
    var meParticipantId: String?
    var syncStatus: SyncStatus
    var isOwner: Bool
    var inviteToken: String

    func participant(_ id: String) -> Participant? { participants.first { $0.id == id } }
}

struct GroupSummary: Codable, Hashable, Identifiable {
    var group: Group
    var totalSpent: Money
    var syncStatus: SyncStatus
    var id: String { group.id }
}

struct Payer: Codable, Hashable {
    var participantId: String
    var amount: Money
}

struct Expense: Codable, Hashable, Identifiable {
    var id: String
    var groupId: String
    var name: String
    var icon: ExpenseIcon
    /// YYYY-MM-DD.
    var date: String
    var payers: [Payer]
    var beneficiaryIds: [String]
    var total: Money
    var syncStatus: SyncStatus
}

struct Balance: Codable, Hashable {
    var participantId: String
    var paid: Money
    var spent: Money
    var net: Money
}

struct SettleUpItem: Codable, Hashable {
    var fromId: String
    var toId: String
    var amount: Money
    var settlementId: String?
    var isSettled: Bool
}

struct GroupBalances: Codable, Hashable {
    var group: Group
    var balances: [Balance]
    var settleUp: [SettleUpItem]
    /// What the group has spent.
    var total: Money
    var syncStatus: SyncStatus
}

/// The amount of an expense that counts towards someone's balance.
struct BalanceExpense: Codable, Hashable {
    var expense: Expense
    var amount: Money
}

/// A settlement with `otherId`: positive if they sent it, negative if they got it.
struct BalancePayment: Codable, Hashable {
    var settlementId: String
    var otherId: String
    var amount: Money
}

/// What a participant's balance is made of.
struct BalanceDetails: Codable, Hashable {
    var group: Group
    var participant: Participant
    var balance: Balance
    var paid: [BalanceExpense]
    var shares: [BalanceExpense]
    var payments: [BalancePayment]
    /// What the payments add to their net.
    var settled: Money
    var syncStatus: SyncStatus
}

/// Everything a group has spent, oldest first.
struct GroupReceipt: Codable, Hashable {
    var group: Group
    var expenses: [Expense]
    var total: Money
    var syncStatus: SyncStatus
}

struct Member: Codable, Hashable {
    var uid: String
    var participantId: String?
    var isMe: Bool
}

struct GroupMember: Codable, Hashable {
    var member: Member
    var participant: Participant?
}

struct EditableGroup: Codable, Hashable {
    var group: Group
    var lockedParticipantIds: [String]
}

struct EditableExpense: Codable, Hashable {
    var group: Group
    var expense: Expense
}

struct ExpenseDetails: Codable, Hashable {
    var group: Group
    var expense: Expense
}

struct HistoryChange: Codable, Hashable {
    var kind: ActivityChangeKind
    var person: String?
    var from: String?
    var to: String?
    var fromAmount: Money?
    var toAmount: Money?
}

/// Something someone did in a group. The domain's `ActivityEvent` says what each type uses.
struct HistoryItem: Codable, Hashable, Identifiable {
    var id: String
    /// Who did it, or nil if it isn't known.
    var actor: Participant?
    var type: ActivityType
    var expenseId: String?
    /// Whether that expense is still there.
    var hasExpense: Bool
    var name: String?
    var amount: Money?
    var from: String?
    var to: String?
    var changes: [HistoryChange]
    /// When it was done, in epoch milliseconds by the clock of the device that did it.
    var at: Int64
    /// When the server got it, by its clock; nil until it has.
    var recordedAt: Int64?
}

struct GroupHistory: Codable, Hashable {
    /// Newest first.
    var items: [HistoryItem]
    var hasMore: Bool
    /// False while these are only what this device has stored, which may be missing some.
    var isUpToDate: Bool
    /// The server is taking long to answer, so it's worth saying they may be out of date.
    var isLate: Bool
    /// Nothing was recorded at first: the group is older than histories.
    var isOlderThanHistory: Bool
}

struct Settlement: Codable, Hashable, Identifiable {
    var id: String
    var groupId: String
    var fromId: String
    var toId: String
    var amount: Money
    var syncStatus: SyncStatus
}

struct Invite: Codable, Hashable, Identifiable {
    var groupId: String
    var token: String
    var id: String { "\(groupId)/\(token)" }
}

struct NewParticipantInput: Codable, Hashable {
    var name: String
    var color: AvatarColorName
}

struct NewGroupInput: Codable, Hashable {
    var name: String
    var description: String
    var icon: GroupIcon
    var currency: String
    var participants: [NewParticipantInput]
    var meIndex: Int
}

struct EditedParticipantInput: Codable, Hashable {
    var id: String?
    var name: String
    var color: AvatarColorName
}

struct GroupEditInput: Codable, Hashable {
    var id: String
    var name: String
    var description: String
    var icon: GroupIcon
    var currency: String
    var participants: [EditedParticipantInput]
    var meIndex: Int
}

struct DraftPayerInput: Codable, Hashable {
    var participantId: String
    var minorUnits: Int64
}

struct ExpenseDraftInput: Codable, Hashable {
    var groupId: String
    var name: String
    var icon: ExpenseIcon
    /// YYYY-MM-DD.
    var date: String
    var payers: [DraftPayerInput]
    var beneficiaryIds: [String]
}

/// A choice for how numbers are written; no tag or name means the device's region.
struct NumberLocale: Codable, Hashable, Identifiable {
    var key: String
    var tag: String?
    var name: String?
    var id: String { key }

    static let device = NumberLocale(key: "System", tag: nil, name: nil)
}

enum DecimalMark: String {
    case comma = ",", point = "."
}
