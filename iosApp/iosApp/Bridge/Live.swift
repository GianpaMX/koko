import KokoKit
import SwiftUI

/// A live query: `value` is nil until it first answers, or once it has failed. The counterpart of
/// React's `useLive`. A screen keeps one in `@State` and runs it with `.live(_:id:_:)`.
@MainActor
@Observable
final class Live<T: Decodable> {
    private(set) var value: T?
    private(set) var failed = false
    fileprivate(set) var attempt = 0

    init(_ value: T? = nil) {
        self.value = value
    }

    /// Starts it again after it failed.
    func retry() { attempt += 1 }

    /// Listens until the task is cancelled. A failure ends the subscription, as on the bridge.
    fileprivate func run(_ start: Bridge.Listener) async {
        value = nil
        failed = false
        let (updates, continuation) = AsyncStream<T?>.makeStream()
        // The bridge calls back on a background thread: decode there, apply on the main actor.
        let subscription = start(
            { json in
                do {
                    continuation.yield(try Bridge.decode(json, as: T.self))
                } catch {
                    print("Koko bridge: could not read \(T.self): \(error)")
                    continuation.yield(nil)
                    continuation.finish()
                }
            },
            { message in
                print("Koko bridge: a live query failed: \(message)")
                continuation.yield(nil)
                continuation.finish()
            }
        )
        await withTaskCancellationHandler {
            for await update in updates {
                if let update {
                    value = update
                } else {
                    value = nil
                    failed = true
                }
            }
        } onCancel: {
            continuation.finish()
        }
        subscription.cancel()
    }
}

private struct LiveID<ID: Equatable>: Equatable {
    var id: ID
    var attempt: Int
}

extension View {
    /// Keeps `live` subscribed while the view is on screen, and starts over when `id` changes.
    func live<T, ID: Equatable>(_ live: Live<T>, id: ID, _ start: @escaping () -> Bridge.Listener) -> some View {
        task(id: LiveID(id: id, attempt: live.attempt)) { await live.run(start()) }
    }

    func live<T>(_ live: Live<T>, _ start: @escaping () -> Bridge.Listener) -> some View {
        self.live(live, id: 0, start)
    }
}
