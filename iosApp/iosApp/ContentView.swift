import KokoBridge
import SwiftUI

struct ContentView: View {
    var body: some View {
        Text("Koko")
            .task { KokoBridge.shared.initialize() }
    }
}
