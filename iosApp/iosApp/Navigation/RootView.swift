import SwiftUI

/// The group list with the open group over it (narrow windows) or beside it (wide ones), and the
/// sheet on top: React's `GroupsLayout`, Compose's `KokoNavDisplay`.
struct RootView: View {
    @Environment(Router.self) private var router
    @Environment(AppModel.self) private var app
    @State private var summaries = Live<[GroupSummary]>()
    @State private var joining = false
    @State private var reopened = false

    var body: some View {
        @Bindable var router = router
        GeometryReader { proxy in
            let layout = WindowLayout(proxy.size)
            content(layout)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(K.surface)
                .onChange(of: summaries.value) { selectFirstIfNone(layout) }
                .onChange(of: layout) { selectFirstIfNone(layout) }
        }
        .live(summaries, Bridge.groupSummaries)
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
    private func content(_ layout: WindowLayout) -> some View {
        @Bindable var router = router
        let list = summaries.value
        // An open group fills a narrow window, so it doesn't wait for the list it hides.
        if list == nil && (layout == .wide || router.groupId == nil) {
            LoadingState(failed: summaries.failed, retry: summaries.retry)
        } else if list?.isEmpty == true && router.groupId == nil {
            WelcomeScreen(
                layout: layout,
                onTemplate: { router.sheet = .newGroup(template: $0) },
                onBlankGroup: { router.sheet = .newGroup(template: nil) },
                onJoin: { joining = true },
                onSettings: { router.sheet = .settings }
            )
        } else if layout == .wide {
            wide(list ?? [])
        } else {
            NavigationStack(path: $router.stack) {
                GroupsScreen(
                    layout: layout,
                    summaries: list ?? [],
                    onGroup: { router.openGroup($0) },
                    onNewGroup: { router.sheet = .newGroup(template: nil) },
                    onJoin: { joining = true },
                    onSettings: { router.sheet = .settings }
                )
                .navigationDestination(for: StackRoute.self) { route in
                    switch route {
                    case .group(let id): GroupDetailScreen(groupId: id, inPane: false)
                    case .route(let route): RouteScreen(route: route)
                    }
                }
            }
        }
    }

    private func wide(_ list: [GroupSummary]) -> some View {
        @Bindable var router = router
        return VStack(spacing: 0) {
            HStack {
                KokoLogo()
                Spacer()
                IconButton(symbol: "gearshape", label: L10n.t(.settings_title)) { router.sheet = .settings }
            }
            .padding(.leading, 24)
            .padding(.trailing, 12)
            .frame(height: 64)
            HStack(spacing: 16) {
                GroupsSidebar(
                    summaries: list,
                    selectedGroupId: router.groupId,
                    onGroup: { router.openGroup($0) },
                    onNewGroup: { router.sheet = .newGroup(template: nil) },
                    onJoin: { joining = true }
                )
                NavigationStack(path: $router.path) {
                    SwiftUI.Group {
                        if let groupId = router.groupId {
                            GroupDetailScreen(groupId: groupId, inPane: true).id(groupId)
                        } else {
                            Text(L10n.t(.groups_pick_group))
                                .font(.kokoBody)
                                .foregroundStyle(K.onSurfaceVariant)
                                .multilineTextAlignment(.center)
                                .padding(32)
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                                .background(K.surface)
                        }
                    }
                    .navigationDestination(for: Route.self) { RouteScreen(route: $0) }
                }
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).strokeBorder(K.outlineVariant))
            }
            .padding([.horizontal, .bottom], 16)
        }
    }

    /// List-detail always has a group selected: the first one, the first time there's none.
    private func selectFirstIfNone(_ layout: WindowLayout) {
        guard layout == .wide, router.groupId == nil, let first = summaries.value?.first else { return }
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
