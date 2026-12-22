import SwiftUI

/// The group list and the open group, in a split view (a stack on narrow windows, side by side on
/// wide ones), and the sheet on top: React's `GroupsLayout`, Compose's `KokoNavDisplay`.
struct RootView: View {
    @Environment(Router.self) private var router
    @Environment(AppModel.self) private var app
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var summaries = Live<[GroupSummary]>()
    @State private var joining = false
    @State private var reopened = false

    var body: some View {
        @Bindable var router = router
        content
            .live(summaries, Bridge.groupSummaries)
            .onChange(of: summaries.value) { selectFirstIfNone() }
            .onChange(of: sizeClass) { selectFirstIfNone() }
            .sheet(item: $router.sheet) { sheet in
                SheetView(sheet: sheet).environment(\.money, app.money).preferredColorScheme(app.theme.colorScheme)
            }
            .sheet(isPresented: $joining) {
                JoinDialog { groupId in
                    joining = false
                    router.openGroup(groupId)
                }
            }
            .task {
                guard !reopened else { return }
                reopened = true
                await router.reopenLastGroup()
            }
            .onChange(of: router.groupId) { _, groupId in
                Task { try? await Bridge.setLastOpenedGroup(groupId) }
            }
    }

    @ViewBuilder
    private var content: some View {
        let list = summaries.value
        // An open group doesn't wait for the list beside or under it.
        if list == nil && router.groupId == nil {
            LoadingState(failed: summaries.failed, retry: summaries.retry)
        } else if list?.isEmpty == true && router.groupId == nil {
            GeometryReader { proxy in
                NavigationStack {
                    WelcomeScreen(
                        layout: WindowLayout(proxy.size),
                        onTemplate: { router.sheet = .newGroup(template: $0) },
                        onBlankGroup: { router.sheet = .newGroup(template: nil) },
                        onJoin: { joining = true },
                        onSettings: { router.sheet = .settings }
                    )
                }
            }
        } else {
            split(list)
        }
    }

    private func split(_ list: [GroupSummary]?) -> some View {
        @Bindable var router = router
        return NavigationSplitView {
            GroupsScreen(
                summaries: list,
                selection: Binding(get: { router.groupId }, set: { router.openGroup($0) }),
                onNewGroup: { router.sheet = .newGroup(template: nil) },
                onJoin: { joining = true },
                onSettings: { router.sheet = .settings }
            )
            .navigationSplitViewColumnWidth(min: 300, ideal: 340, max: 400)
        } detail: {
            NavigationStack(path: $router.path) {
                SwiftUI.Group {
                    if let groupId = router.groupId {
                        GroupDetailScreen(groupId: groupId).id(groupId)
                    } else {
                        ContentUnavailableView(L10n.t(.groups_pick_group), systemImage: "person.3")
                    }
                }
                .navigationDestination(for: Route.self) { RouteScreen(route: $0) }
            }
        }
    }

    /// Side by side, a group is always open: the first one, the first time there's none.
    private func selectFirstIfNone() {
        guard sizeClass == .regular, router.groupId == nil, let first = summaries.value?.first else { return }
        router.openGroup(first.group.id)
    }
}

/// A screen pushed over the open group.
struct RouteScreen: View {
    var route: Route

    var body: some View {
        switch route {
        case .expense(let groupId, let expenseId): ExpenseDetailsScreen(groupId: groupId, expenseId: expenseId)
        case .balance(let groupId, let participantId): BalanceDetailsScreen(groupId: groupId, participantId: participantId)
        case .groupReceipt(let groupId): GroupReceiptScreen(groupId: groupId)
        case .balancesReceipt(let groupId): BalancesReceiptScreen(groupId: groupId)
        case .history(let groupId): HistoryScreen(groupId: groupId)
        }
    }
}

/// The forms, Settings and joining by link, each in its own navigation bar.
struct SheetView: View {
    var sheet: Sheet

    var body: some View {
        NavigationStack {
            switch sheet {
            case .newGroup(let template): NewGroupScreen(template: template)
            case .editGroup(let groupId): EditGroupScreen(groupId: groupId)
            case .newExpense(let groupId): NewExpenseScreen(groupId: groupId)
            case .editExpense(let groupId, let expenseId): EditExpenseScreen(groupId: groupId, expenseId: expenseId)
            case .settings: SettingsScreen()
            case .join(let invite): JoinGroupScreen(invite: invite)
            }
        }
        .interactiveDismissDisabled(sheet.isForm)
    }
}

extension Sheet {
    /// A swipe down doesn't throw a filled-in form away.
    var isForm: Bool {
        switch self {
        case .settings, .join: false
        default: true
        }
    }
}
