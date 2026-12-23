import SwiftUI

@main
struct KokoApp: App {
    @State private var app = AppModel()
    @State private var router = Router()

    var body: some Scene {
        WindowGroup {
            SignInGate(onReady: { app.load() }) {
                RootView()
            }
            .environment(app)
            .environment(router)
            .environment(\.money, app.money)
            .tint(K.primary)
            .onChange(of: app.theme, initial: true) { app.theme.apply() }
            // Group links, as Universal Links (needs the Associated Domains capability).
            .onOpenURL { url in
                if let invite = Bridge.inviteIn(url.absoluteString) { router.sheet = .join(invite) }
            }
        }
    }
}

/// Waits for this install's account the first time it runs (that needs the network; the SDK
/// keeps it after that), and offers a retry.
struct SignInGate<Content: View>: View {
    var onReady: () -> Void
    @ViewBuilder var content: () -> Content
    @State private var status = Status.connecting

    enum Status { case connecting, failed, ready }

    var body: some View {
        switch status {
        case .ready:
            content()
        case .connecting, .failed:
            SwiftUI.Group {
                if status == .failed {
                    ContentUnavailableView {
                        Label(L10n.t(.sign_in_failed), systemImage: "wifi.exclamationmark")
                    } actions: {
                        Button(L10n.t(.sign_in_retry)) { Task { await start() } }.buttonStyle(.borderedProminent)
                    }
                } else {
                    VStack(spacing: 12) {
                        ProgressView()
                        Text(L10n.t(.sign_in_connecting)).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .task { if status == .connecting { await start() } }
        }
    }

    private func start() async {
        status = .connecting
        do {
            try Bridge.initialize()
            // Firebase is up: apply the stored choice before anything else can crash.
            CrashReporter.setEnabled(Bridge.getCrashReportsEnabled())
            CrashReporter.recordKotlinExceptions()
            onReady()
            if try !Bridge.isSignedIn() { try await Bridge.signIn() }
            status = .ready
        } catch {
            print("Sign-in failed: \(error)")
            status = .failed
        }
    }
}
