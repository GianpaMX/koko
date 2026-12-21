import Foundation

/// One language's texts, as `Generated/Strings.swift` (from composeResources) has them.
struct StringCatalog {
    var strings: [String: String]
    var plurals: [String: [String: String]]
    var arrays: [String: [String]]
}

/// Koko's texts in the device's language, as Compose and React write them. `L10n.t(.key, args…)`.
enum L10n {
    /// The first of the device's languages there's a catalog for, else English.
    static let locale: String = {
        for language in Locale.preferredLanguages {
            let code = String(language.prefix { $0 != "-" && $0 != "_" }).lowercased()
            if stringCatalogs[code] != nil { return code }
        }
        return "en"
    }()

    private static let catalog = stringCatalogs[locale] ?? stringCatalogs["en"]!
    private static let english = stringCatalogs["en"]!

    static func t(_ key: StringKey, _ args: Any...) -> String {
        format(catalog.strings[key.rawValue] ?? english.strings[key.rawValue] ?? key.rawValue, args)
    }

    static func tn(_ key: PluralKey, _ count: Int, _ args: Any...) -> String {
        guard let items = catalog.plurals[key.rawValue] ?? english.plurals[key.rawValue] else { return key.rawValue }
        let template = items[pluralCategory(count)] ?? items["other"] ?? key.rawValue
        return format(template, args)
    }

    static func ta(_ key: ArrayKey) -> [String] {
        catalog.arrays[key.rawValue] ?? english.arrays[key.rawValue] ?? []
    }

    /// English's and Spanish's rule (the languages Koko has); "other" covers the rest.
    private static func pluralCategory(_ count: Int) -> String {
        count == 1 ? "one" : "other"
    }

    private static let placeholder = try! NSRegularExpression(pattern: "%(\\d+)\\$([sd])|%([sd])")

    /// Fills `%1$s`, `%2$d` and bare `%s`/`%d`, as Android's string resources do.
    private static func format(_ template: String, _ args: [Any]) -> String {
        let ns = template as NSString
        var result = ""
        var last = 0
        var next = 0
        for match in placeholder.matches(in: template, range: NSRange(location: 0, length: ns.length)) {
            result += ns.substring(with: NSRange(location: last, length: match.range.location - last))
            let index: Int
            if match.range(at: 1).location != NSNotFound, let position = Int(ns.substring(with: match.range(at: 1))) {
                index = position - 1
            } else {
                index = next
                next += 1
            }
            if args.indices.contains(index) { result += "\(args[index])" }
            last = match.range.location + match.range.length
        }
        return result + ns.substring(from: last)
    }
}

/// YYYY-MM-DD days in the app's language, with the same strings as Compose's `DateText.kt`.
enum DateText {
    private static func parts(_ iso: String) -> (year: Int, month: String, day: Int, weekday: String) {
        let numbers = iso.split(separator: "-").compactMap { Int($0) }
        guard numbers.count == 3 else { return (0, "", 0, "") }
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        let date = calendar.date(from: DateComponents(year: numbers[0], month: numbers[1], day: numbers[2])) ?? Date()
        // Monday first, as the catalog's weekdays are.
        let weekday = (calendar.component(.weekday, from: date) + 5) % 7
        let months = L10n.ta(.months_short)
        let weekdays = L10n.ta(.weekdays_short)
        return (
            numbers[0],
            months.indices.contains(numbers[1] - 1) ? months[numbers[1] - 1] : "",
            numbers[2],
            weekdays.indices.contains(weekday) ? weekdays[weekday] : ""
        )
    }

    /// "Nov 9, 2024"
    static func date(_ iso: String) -> String {
        let p = parts(iso)
        return L10n.t(.date_month_day_year, p.month, p.day, p.year)
    }

    /// "Sat, Nov 9, 2024"
    static func weekdayDate(_ iso: String) -> String {
        let p = parts(iso)
        return L10n.t(.date_weekday_month_day_year, p.weekday, p.month, p.day, p.year)
    }

    static func today() -> String { iso(Date()) }

    static func iso(_ date: Date) -> String {
        let c = Calendar.current.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 1, c.day ?? 1)
    }

    static func date(fromIso iso: String) -> Date {
        let n = iso.split(separator: "-").compactMap { Int($0) }
        guard n.count == 3 else { return Date() }
        return Calendar.current.date(from: DateComponents(year: n[0], month: n[1], day: n[2])) ?? Date()
    }
}
