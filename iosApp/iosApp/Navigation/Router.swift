import SwiftUI

/// A screen pushed over the open group: the routes nested under `/groups/:groupId` in React.
enum Route: Hashable {
    case expense(groupId: String, expenseId: String)
    case balance(groupId: String, participantId: String)
    case groupReceipt(groupId: String)
    case balancesReceipt(groupId: String)
    case history(groupId: String)
}

/// A form or Settings: a sheet over whatever is open.
enum Sheet: Hashable, Identifiable {
    case newGroup(template: GroupTemplate?)
    case editGroup(groupId: String)
    case newExpense(groupId: String)
    case editExpense(groupId: String, expenseId: String)
    case settings
    case join(Invite)

    var id: Self { self }
}

/// Where the app is: the open group, what's pushed over it, and the sheet on top. The same state
/// is drawn as a stack on narrow windows and as list-detail on wide ones, so resizing keeps it.
@MainActor
@Observable
final class Router {
    /// The open group: beside the list on wide windows, pushed over it on narrow ones.
    var groupId: String?
    /// What's open over the group, in order.
    var path: [Route] = []
    var sheet: Sheet?

    func openGroup(_ id: String?) {
        if groupId != id { path = [] }
        groupId = id
    }

    func push(_ route: Route) { path.append(route) }

    func pop() {
        if !path.isEmpty { path.removeLast() }
    }

    /// Back to the list (or, on wide windows, no group selected).
    func closeGroup() {
        path = []
        groupId = nil
    }

    /// Takes an expense's screens off after it's deleted.
    func expenseDeleted(_ expenseId: String) {
        path.removeAll { if case .expense(_, expenseId) = $0 { true } else { false } }
    }

    /// The narrow layout's stack: the group, then what's over it.
    var stack: [StackRoute] {
        get { (groupId.map { [StackRoute.group($0)] } ?? []) + path.map(StackRoute.route) }
        set {
            guard case .group(let id) = newValue.first else {
                closeGroup()
                return
            }
            groupId = id
            path = newValue.dropFirst().compactMap { if case .route(let r) = $0 { r } else { nil } }
        }
    }

    /// Opening the app reopens the group that was open when it was last left, and takes it off
    /// again if this device no longer lists it (no "me" there, e.g. left from elsewhere).
    func reopenLastGroup() async {
        guard groupId == nil, let last = Bridge.getLastOpenedGroup() else { return }
        groupId = last
        if (try? await Bridge.isGroupListed(last)) == false, groupId == last { closeGroup() }
    }
}

enum StackRoute: Hashable {
    case group(String)
    case route(Route)
}
