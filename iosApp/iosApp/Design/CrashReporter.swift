import FirebaseCrashlytics
import KokoKit

/// Crash reports, through Firebase Crashlytics, as Android's `CrashReporter`: off until Settings'
/// "Send crash reports" turns them on (Info.plist's `FirebaseCrashlyticsCollectionEnabled` starts it
/// off), never from Debug builds. Crashlytics keeps the choice across launches. Firebase must be up
/// (`Bridge.initialize()`) before any of this is called.
enum CrashReporter {
    #if DEBUG
    private static let isDebug = true
    #else
    private static let isDebug = false
    #endif

    /// Turns reporting on or off. While it's off, Crashlytics still keeps crashes on the device to
    /// send later: those are deleted, so turning it on never sends a crash from before.
    static func setEnabled(_ enabled: Bool) {
        let on = enabled && !isDebug
        let crashlytics = Crashlytics.crashlytics()
        crashlytics.setCrashlyticsCollectionEnabled(on)
        if !on { crashlytics.deleteUnsentReports() }
    }

    /// Records the Kotlin exceptions nobody catches, with their Kotlin stack trace, before the app
    /// ends: the crash itself would only show an abort inside the Kotlin runtime.
    static func recordKotlinExceptions() {
        UnhandledKotlinExceptions.shared.install { name, message, frames in
            let model = ExceptionModel(name: name, reason: message)
            // A frame reads "3   Koko   0x1037599ff   kfun:…#function(){} + 103": keep the symbol.
            model.stackTrace = frames.map {
                StackFrame(symbol: $0.replacing(/^\d+\s+\S+\s+0x[0-9a-fA-F]+\s+/, with: ""), file: "", line: 0)
            }
            Crashlytics.crashlytics().record(exceptionModel: model)
        }
    }
}
