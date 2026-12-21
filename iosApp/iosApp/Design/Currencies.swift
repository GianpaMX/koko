import Foundation

/// The currencies a group can use, with Koko's symbol for each: `reactApp/src/currencies.ts`.
struct Currency: Hashable, Identifiable {
    var code: String
    var symbol: String
    var id: String { code }

    var name: String {
        StringKey(rawValue: "currency_\(code.lowercased())").map { L10n.t($0) } ?? code
    }

    static let all: [Currency] = [
        Currency(code: "BRL", symbol: "R$"),
        Currency(code: "CAD", symbol: "$"),
        Currency(code: "CHF", symbol: "CHF"),
        Currency(code: "CNY", symbol: "¥"),
        Currency(code: "EUR", symbol: "€"),
        Currency(code: "GBP", symbol: "£"),
        Currency(code: "INR", symbol: "₹"),
        Currency(code: "JPY", symbol: "¥"),
        Currency(code: "KWD", symbol: "KD"),
        Currency(code: "MAD", symbol: "DH"),
        Currency(code: "MXN", symbol: "$"),
        Currency(code: "NGN", symbol: "₦"),
        Currency(code: "PLN", symbol: "zł"),
        Currency(code: "SAR", symbol: "SR"),
        Currency(code: "SEK", symbol: "kr"),
        Currency(code: "USD", symbol: "$"),
        Currency(code: "XAF", symbol: "FCFA"),
        Currency(code: "XCD", symbol: "$"),
        Currency(code: "XOF", symbol: "CFA"),
        Currency(code: "ZAR", symbol: "R"),
    ]

    static func byCode(_ code: String) -> Currency? { all.first { $0.code == code } }
    static func symbol(_ code: String) -> String { byCode(code)?.symbol ?? code }
}

/// How amounts are written: the region chosen in Settings, or the device's.
struct MoneyFormat: Equatable {
    var locale: Locale

    init(_ numberLocale: NumberLocale) {
        locale = numberLocale.tag.map(Locale.init(identifier:)) ?? .current
    }

    private func formatter(symbol: String) -> NumberFormatter {
        let formatter = NumberFormatter()
        formatter.locale = locale
        formatter.numberStyle = .currency
        formatter.currencyCode = "USD"
        formatter.currencySymbol = symbol
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        return formatter
    }

    /// The region's decimal mark: a comma, or a point for anything else.
    var decimalMark: DecimalMark {
        formatter(symbol: "$").decimalSeparator == "," ? .comma : .point
    }

    /// `minorUnits` as the region writes money ("$1,400.50", "1.400,50 $"), with Koko's symbol for
    /// the currency and always two decimals.
    func format(_ minorUnits: Int64, _ currency: String) -> String {
        let amount = Decimal(minorUnits) / 100
        let text = formatter(symbol: Currency.symbol(currency)).string(from: amount as NSDecimalNumber) ?? "\(amount)"
        // A letter symbol right before the digits gets a no-break space ("CHF 10.00").
        return text.replacing(/(\p{L})(?=\p{Nd})/) { "\($0.output.1)\u{00A0}" }
    }

    func format(_ money: Money) -> String { format(money.minorUnits, money.currency) }
}

extension String {
    /// The first word of a name.
    var firstName: String {
        split(whereSeparator: \.isWhitespace).first.map(String.init) ?? ""
    }
}
