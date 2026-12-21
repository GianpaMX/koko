@file:OptIn(kotlin.js.ExperimentalJsExport::class)

package io.github.gianpamx.koko.bridge

import kotlin.js.JsExport

// The React app's API: KokoBridge's members as top-level functions, with JS numbers (Double) in
// place of Long. The logic is in KokoBridge (commonMain), shared with the SwiftUI app.

@JsExport
fun initialize() = KokoBridge.initialize()

@JsExport
fun isSignedIn(): Boolean = KokoBridge.isSignedIn()

@JsExport
suspend fun signIn(): String = KokoBridge.signIn()

@JsExport
suspend fun getGroup(groupId: String): String = KokoBridge.getGroup(groupId)

@JsExport
suspend fun getGroupForEdit(groupId: String): String = KokoBridge.getGroupForEdit(groupId)

@JsExport
suspend fun getExpenseForEdit(groupId: String, expenseId: String): String = KokoBridge.getExpenseForEdit(groupId, expenseId)

@JsExport
suspend fun createGroup(inputJson: String): String = KokoBridge.createGroup(inputJson)

@JsExport
suspend fun updateGroup(inputJson: String): String = KokoBridge.updateGroup(inputJson)

@JsExport
suspend fun deleteGroup(groupId: String) = KokoBridge.deleteGroup(groupId)

@JsExport
suspend fun createExpense(inputJson: String): String = KokoBridge.createExpense(inputJson)

@JsExport
suspend fun updateExpense(groupId: String, expenseId: String, inputJson: String): String = KokoBridge.updateExpense(groupId, expenseId, inputJson)

@JsExport
suspend fun deleteExpense(groupId: String, expenseId: String) = KokoBridge.deleteExpense(groupId, expenseId)

@JsExport
suspend fun recordSettlement(groupId: String, fromId: String, toId: String, minorUnits: Double): String =
  KokoBridge.recordSettlement(groupId, fromId, toId, minorUnits.toLong())

@JsExport
suspend fun deleteSettlement(groupId: String, settlementId: String) = KokoBridge.deleteSettlement(groupId, settlementId)

@JsExport
suspend fun setMeParticipant(groupId: String, participantId: String) = KokoBridge.setMeParticipant(groupId, participantId)

@JsExport
suspend fun addMeParticipant(groupId: String, name: String): String = KokoBridge.addMeParticipant(groupId, name)

@JsExport
suspend fun joinGroup(groupId: String, inviteToken: String): String = KokoBridge.joinGroup(groupId, inviteToken)

@JsExport
suspend fun removeMember(groupId: String, uid: String) = KokoBridge.removeMember(groupId, uid)

@JsExport
suspend fun resetInviteLink(groupId: String) = KokoBridge.resetInviteLink(groupId)

@JsExport
fun getDefaultCurrency(): String = KokoBridge.getDefaultCurrency()

@JsExport
suspend fun setDefaultCurrency(code: String) = KokoBridge.setDefaultCurrency(code)

@JsExport
fun getLastOpenedGroup(): String? = KokoBridge.getLastOpenedGroup()

@JsExport
suspend fun setLastOpenedGroup(groupId: String?) = KokoBridge.setLastOpenedGroup(groupId)

@JsExport
suspend fun isGroupListed(groupId: String): Boolean = KokoBridge.isGroupListed(groupId)

@JsExport
fun getThemePreference(): String = KokoBridge.getThemePreference()

@JsExport
suspend fun setThemePreference(preference: String) = KokoBridge.setThemePreference(preference)

@JsExport
fun getNumberLocales(): String = KokoBridge.getNumberLocales()

@JsExport
fun getNumberLocale(): String = KokoBridge.getNumberLocale()

@JsExport
suspend fun setNumberLocale(key: String) = KokoBridge.setNumberLocale(key)

@JsExport
fun splitEqually(minorUnits: Double, parts: Int): Array<Double> =
  KokoBridge.splitEqually(minorUnits.toLong(), parts).map { it.toDouble() }.toTypedArray()

@JsExport
fun initialsOf(name: String): String = KokoBridge.initialsOf(name)

@JsExport
fun parseMinorUnits(text: String, decimalMark: String): Double? =
  KokoBridge.parseMinorUnits(text, decimalMark)?.toDouble()

@JsExport
fun formatAmountInput(minorUnits: Double, decimalMark: String): String =
  KokoBridge.formatAmountInput(minorUnits.toLong(), decimalMark)

@JsExport
fun buildJoinLink(groupId: String, inviteToken: String): String = KokoBridge.buildJoinLink(groupId, inviteToken)

@JsExport
fun inviteIn(text: String): String = KokoBridge.inviteIn(text)

@JsExport
fun observeGroupSummaries(onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupSummaries(onData, onError)

@JsExport
fun observeGroupSummary(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupSummary(groupId, onData, onError)

@JsExport
fun observeGroupExpenses(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupExpenses(groupId, onData, onError)

@JsExport
fun observeGroupBalances(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupBalances(groupId, onData, onError)

@JsExport
fun observeBalanceDetails(groupId: String, participantId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeBalanceDetails(groupId, participantId, onData, onError)

@JsExport
fun observeGroupReceipt(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupReceipt(groupId, onData, onError)

@JsExport
fun observeExpenseDetails(groupId: String, expenseId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeExpenseDetails(groupId, expenseId, onData, onError)

@JsExport
fun observeGroupHistory(groupId: String, limit: Int, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupHistory(groupId, limit, onData, onError)

@JsExport
fun observeExpenseHistory(groupId: String, expenseId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeExpenseHistory(groupId, expenseId, onData, onError)

@JsExport
fun observeGroupMembers(groupId: String, onData: (String) -> Unit, onError: (String) -> Unit): Subscription = KokoBridge.observeGroupMembers(groupId, onData, onError)
