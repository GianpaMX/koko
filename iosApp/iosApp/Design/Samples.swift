import Foundation

/// Preview fixtures, after `shared/.../data/SampleData.kt`. Firestore starts empty.
enum Samples {
    static let ana = Participant(id: "ana", name: "Ana López", color: .pink, initials: "AL")
    static let luis = Participant(id: "luis", name: "Luis Méndez", color: .blue, initials: "LM")
    static let sofia = Participant(id: "sofia", name: "Sofía Ruiz", color: .green, initials: "SR")
    static let diego = Participant(id: "diego", name: "Diego Paredes", color: .orange, initials: "DP")
    static let marta = Participant(id: "marta", name: "Marta Gil", color: .purple, initials: "MG")

    static let oaxaca = Group(
        id: "oaxaca", name: "Oaxaca road trip", description: "Long weekend in the valley · mezcal, ruins, tlayudas",
        icon: .landscape, currency: "MXN", participants: [ana, luis, sofia, diego], meParticipantId: "ana",
        syncStatus: .synced, isOwner: true, inviteToken: "token"
    )
    static let flat = Group(
        id: "flat", name: "Flat 4B", description: "Rent, groceries and utilities", icon: .home, currency: "MXN",
        participants: [luis, sofia, marta], meParticipantId: "luis", syncStatus: .synced, isOwner: false, inviteToken: "token"
    )
    static let berlin = Group(
        id: "berlin", name: "Berlin conference", description: "Flights, hotel and dinners", icon: .flight, currency: "EUR",
        participants: [ana, diego], meParticipantId: "ana", syncStatus: .pending, isOwner: true, inviteToken: "token"
    )

    static let summaries = [
        GroupSummary(group: oaxaca, totalSpent: Money(minorUnits: 1_174_000, currency: "MXN"), syncStatus: .synced),
        GroupSummary(group: flat, totalSpent: Money(minorUnits: 2_150_000, currency: "MXN"), syncStatus: .synced),
        GroupSummary(group: berlin, totalSpent: Money(minorUnits: 184_050, currency: "EUR"), syncStatus: .pending),
    ]

    private static func mxn(_ pesos: Int64) -> Money { Money(minorUnits: pesos * 100, currency: "MXN") }

    static let expenses = [
        Expense(id: "monte-alban", groupId: "oaxaca", name: "Monte Albán tickets", icon: .ticket, date: "2024-11-09",
                payers: [Payer(participantId: "sofia", amount: mxn(380))], beneficiaryIds: ["ana", "luis", "sofia", "diego"],
                total: mxn(380), syncStatus: .synced),
        Expense(id: "mezcal", groupId: "oaxaca", name: "Mezcal tasting", icon: .drinks, date: "2024-11-08",
                payers: [Payer(participantId: "ana", amount: mxn(1_400)), Payer(participantId: "sofia", amount: mxn(1_000))],
                beneficiaryIds: ["ana", "luis", "sofia", "diego"], total: mxn(2_400), syncStatus: .synced),
        Expense(id: "gas", groupId: "oaxaca", name: "Gas", icon: .gas, date: "2024-11-08",
                payers: [Payer(participantId: "luis", amount: mxn(1_200))], beneficiaryIds: ["ana", "luis", "sofia", "diego"],
                total: mxn(1_200), syncStatus: .pending),
        Expense(id: "tlayudas", groupId: "oaxaca", name: "Tlayudas dinner", icon: .restaurant, date: "2024-11-07",
                payers: [Payer(participantId: "luis", amount: mxn(960))], beneficiaryIds: ["ana", "luis", "sofia"],
                total: mxn(960), syncStatus: .synced),
    ]

    static let balances = GroupBalances(
        group: oaxaca,
        balances: [
            Balance(participantId: "ana", paid: mxn(1_400), spent: mxn(1_235), net: mxn(165)),
            Balance(participantId: "luis", paid: mxn(2_160), spent: mxn(1_235), net: mxn(925)),
            Balance(participantId: "sofia", paid: mxn(1_380), spent: mxn(1_235), net: mxn(145)),
            Balance(participantId: "diego", paid: mxn(0), spent: mxn(1_235), net: mxn(-1_235)),
        ],
        settleUp: [
            SettleUpItem(fromId: "diego", toId: "luis", amount: mxn(925), settlementId: nil, isSettled: false),
            SettleUpItem(fromId: "diego", toId: "ana", amount: mxn(165), settlementId: "s1", isSettled: true),
            SettleUpItem(fromId: "diego", toId: "sofia", amount: mxn(145), settlementId: nil, isSettled: false),
        ],
        total: mxn(4_940),
        syncStatus: .synced
    )
}
