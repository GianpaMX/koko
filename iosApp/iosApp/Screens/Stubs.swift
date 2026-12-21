import SwiftUI
struct ExpenseDetailsScreen: View { var groupId: String; var expenseId: String; var body: some View { Text(expenseId) } }
struct BalanceDetailsScreen: View { var groupId: String; var participantId: String; var body: some View { Text(participantId) } }
struct GroupReceiptScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct BalancesReceiptScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct HistoryScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct SettingsScreen: View { var body: some View { Text("settings") } }
struct JoinGroupScreen: View { var invite: Invite; var body: some View { Text(invite.groupId) } }
