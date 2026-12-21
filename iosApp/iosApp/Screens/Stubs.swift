import SwiftUI
struct GroupDetailScreen: View { var groupId: String; var inPane: Bool; var body: some View { Text(groupId) } }
struct ExpenseDetailsScreen: View { var groupId: String; var expenseId: String; var body: some View { Text(expenseId) } }
struct BalanceDetailsScreen: View { var groupId: String; var participantId: String; var body: some View { Text(participantId) } }
struct GroupReceiptScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct BalancesReceiptScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct HistoryScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct NewGroupScreen: View { var template: GroupTemplate?; var body: some View { Text("new") } }
struct EditGroupScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct NewExpenseScreen: View { var groupId: String; var body: some View { Text(groupId) } }
struct EditExpenseScreen: View { var groupId: String; var expenseId: String; var body: some View { Text(expenseId) } }
struct SettingsScreen: View { var body: some View { Text("settings") } }
struct JoinGroupScreen: View { var invite: Invite; var body: some View { Text(invite.groupId) } }
