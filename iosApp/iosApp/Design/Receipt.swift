import SwiftUI
import UIKit

// The receipts' paper: torn zigzag edges, monospaced text, dashed lines, a double line above the
// total and the Koko logo at the foot. Compose's `designsystem/component/Receipt.kt` and React's
// `receipt.tsx` print the same: change them together.

private let pageMargin: CGFloat = 16
private let paperMaxWidth: CGFloat = 400
private let pageWidth = paperMaxWidth + pageMargin * 2
private let tooth: CGFloat = 8
/** Devices can't draw much taller images, so longer receipts are shared smaller. */
private let maxImageHeight: CGFloat = 16000

/// As a receipt printer would set it: every character as wide as the next.
private func printed(_ size: CGFloat, bold: Bool = false) -> Font {
    .system(size: size, weight: bold ? .bold : .regular, design: .monospaced)
}

/// The zigzag where the paper was torn off the roll.
private struct TornEdge: Shape {
    var bottom = false

    func path(in rect: CGRect) -> Path {
        let teeth = 25
        let width = rect.width / CGFloat(teeth)
        var path = Path()
        let base = bottom ? rect.minY : rect.maxY
        let tip = bottom ? rect.maxY : rect.minY
        path.move(to: CGPoint(x: rect.minX, y: base))
        for i in 0..<teeth {
            path.addLine(to: CGPoint(x: rect.minX + width * (CGFloat(i) + 0.5), y: tip))
            path.addLine(to: CGPoint(x: rect.minX + width * CGFloat(i + 1), y: base))
        }
        path.closeSubpath()
        return path
    }
}

/// The paper, with the Koko logo at its foot, on the page it lies on.
struct ReceiptPage<Content: View>: View {
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(spacing: 0) {
            TornEdge().fill(K.surface).frame(height: tooth).padding(.bottom, -0.5)
            VStack(alignment: .leading, spacing: 16) {
                content()
                KokoLogo().frame(maxWidth: .infinity).padding(.top, 8)
            }
            .padding(20)
            .background(K.surface)
            TornEdge(bottom: true).fill(K.surface).frame(height: tooth).padding(.top, -0.5)
        }
        .padding(pageMargin)
    }
}

/// `picture`, then what the receipt is for, centered.
struct ReceiptHeader<Picture: View>: View {
    var title: String
    var subtitle: String
    /// Between the title and the subtitle.
    var description: String? = nil
    @ViewBuilder var picture: () -> Picture

    var body: some View {
        VStack(spacing: 4) {
            picture()
            Text(title).font(printed(20, bold: true)).foregroundStyle(K.onSurface).padding(.top, 8)
            if let description { ReceiptNote(description) }
            ReceiptNote(subtitle)
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
    }
}

/// A dashed line between two parts of the receipt.
struct ReceiptDivider: View {
    var body: some View {
        Line().stroke(K.onSurfaceVariant, style: StrokeStyle(lineWidth: 1, dash: [3, 3])).frame(height: 1)
    }

    private struct Line: Shape {
        func path(in rect: CGRect) -> Path {
            Path { $0.move(to: CGPoint(x: rect.minX, y: rect.midY)); $0.addLine(to: CGPoint(x: rect.maxX, y: rect.midY)) }
        }
    }
}

/// The double line above the receipt's total.
struct ReceiptTotalDivider: View {
    var body: some View {
        VStack(spacing: 2) {
            K.onSurfaceVariant.frame(height: 1)
            K.onSurfaceVariant.frame(height: 1)
        }
    }
}

/// A remark in small print.
struct ReceiptNote: View {
    var text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text).font(printed(12)).foregroundStyle(K.onSurfaceVariant)
    }
}

/// A titled part of the receipt; `note` goes under the title.
struct ReceiptSection<Content: View>: View {
    var title: String
    var note: String? = nil
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title.uppercased()).font(printed(14, bold: true)).foregroundStyle(K.onSurface)
            if let note { ReceiptNote(note) }
            content()
        }
    }
}

/// A printed line: what it is, and its amount at the right edge. The label wraps; the amount never
/// does. `detail` is smaller text under the label, and `action` makes the line a button.
struct ReceiptLine: View {
    var label: String
    var amount: String
    var detail: String? = nil
    var participant: Participant? = nil
    var isSubtotal = false
    var amountColor: Color = K.onSurface
    var action: (() -> Void)? = nil

    var body: some View {
        if let action {
            Button(action: action) { content.padding(.vertical, 6).contentShape(Rectangle()) }.buttonStyle(.plain)
        } else {
            content
        }
    }

    private var content: some View {
        HStack(alignment: detail == nil ? .center : .top, spacing: 12) {
            if let participant { ParticipantAvatar(participant, size: 28, borderWidth: 0) }
            VStack(alignment: .leading, spacing: 0) {
                Text(label).font(printed(14, bold: isSubtotal)).foregroundStyle(K.onSurface)
                if let detail { ReceiptNote(detail) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Text(amount).font(printed(14, bold: isSubtotal)).foregroundStyle(amountColor).fixedSize()
        }
    }
}

/// What it all comes to, in large print.
struct ReceiptTotal: View {
    var label: String
    var amount: String
    var color: Color = K.onSurface

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Text(label.uppercased()).font(printed(16, bold: true)).foregroundStyle(K.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(amount).font(printed(20, bold: true)).foregroundStyle(color).fixedSize()
        }
    }
}

/// A screen that is one receipt: its top bar with share and `actions`, and the paper. `receipt`
/// draws what's printed on it; it's drawn a second time for the shared image, with `interactive`
/// false, in the light palette: nothing may be clickable there. `below` goes under the paper, on
/// screen only.
struct ReceiptScaffold<Receipt: View, Below: View, Actions: View>: View {
    var title: String
    var shareLabel: String
    /// Names the shared image.
    var shareName: String
    var isPending: Bool
    @ViewBuilder var actions: () -> Actions
    @ViewBuilder var below: () -> Below
    @ViewBuilder var receipt: (_ interactive: Bool) -> Receipt
    @Environment(\.money) private var money
    @State private var message: String?

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                ReceiptPage { receipt(true) }
                below()
            }
            .frame(maxWidth: pageWidth)
            .frame(maxWidth: .infinity)
            .padding(.bottom, 32)
        }
        .background(Color(.systemGroupedBackground))
        .errorAlert($message)
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                if isPending { SyncPendingIcon() }
                Button(action: share) { Image(systemName: "square.and.arrow.up") }.accessibilityLabel(shareLabel)
                actions()
            }
        }
    }

    @MainActor
    private func share() {
        let page = ReceiptPage { receipt(false) }
            .background(K.surfaceContainerHigh)
            .frame(width: pageWidth)
            .fixedSize(horizontal: false, vertical: true)
            .environment(\.money, money)
            .environment(\.colorScheme, .light)
        let renderer = ImageRenderer(content: page)
        renderer.proposedSize = ProposedViewSize(width: pageWidth, height: nil)
        let height = renderer.uiImage?.size.height ?? 1
        renderer.scale = min(3, maxImageHeight / max(height, 1))
        guard let data = renderer.uiImage?.pngData() else {
            message = L10n.t(.error_generic)
            return
        }
        do {
            let url = FileManager.default.temporaryDirectory.appendingPathComponent(imageFileName(shareName))
            try data.write(to: url)
            presentShareSheet([url])
        } catch {
            print("Could not share receipt image: \(error)")
            message = L10n.t(.error_generic)
        }
    }
}

extension ReceiptScaffold where Below == EmptyView {
    init(title: String, shareLabel: String, shareName: String, isPending: Bool,
         @ViewBuilder actions: @escaping () -> Actions, @ViewBuilder receipt: @escaping (Bool) -> Receipt) {
        self.init(title: title, shareLabel: shareLabel, shareName: shareName, isPending: isPending,
                  actions: actions, below: { EmptyView() }, receipt: receipt)
    }
}

extension ReceiptScaffold where Below == EmptyView, Actions == EmptyView {
    init(title: String, shareLabel: String, shareName: String, isPending: Bool, @ViewBuilder receipt: @escaping (Bool) -> Receipt) {
        self.init(title: title, shareLabel: shareLabel, shareName: shareName, isPending: isPending,
                  actions: { EmptyView() }, below: { EmptyView() }, receipt: receipt)
    }
}

/// `koko-<name>.png`, with the name reduced to lowercase letters and digits joined by dashes.
func imageFileName(_ name: String) -> String {
    let folded = name.folding(options: [.diacriticInsensitive, .caseInsensitive], locale: nil).lowercased()
    var slug = folded.replacing(/[^\p{L}\p{N}]+/, with: "-")
    if slug.hasPrefix("-") { slug.removeFirst() }
    slug = String(slug.prefix(40))
    if slug.hasSuffix("-") { slug.removeLast() }
    return "koko-\(slug.isEmpty ? "receipt" : slug).png"
}

/// The share sheet, over whatever is on top. iPad shows it as a popover from the window's middle.
@MainActor
func presentShareSheet(_ items: [Any]) {
    guard let scene = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).first,
          var top = scene.keyWindow?.rootViewController else { return }
    while let presented = top.presentedViewController { top = presented }
    let sheet = UIActivityViewController(activityItems: items, applicationActivities: nil)
    if let popover = sheet.popoverPresentationController {
        popover.sourceView = top.view
        popover.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 0, height: 0)
        popover.permittedArrowDirections = []
    }
    top.present(sheet, animated: true)
}
