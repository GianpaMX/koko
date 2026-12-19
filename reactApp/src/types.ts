export type LanguageSetting = 'system' | 'en' | 'es';

export type ThemePreference = 'System' | 'Light' | 'Dark';

export type SyncStatus = 'Synced' | 'Pending';

export type GroupIcon =
  | 'Landscape'
  | 'Home'
  | 'Flight'
  | 'Restaurant'
  | 'SportsTennis'
  | 'Celebration'
  | 'DirectionsCar'
  | 'ShoppingCart';

export type ExpenseIcon =
  | 'Receipt'
  | 'Restaurant'
  | 'Coffee'
  | 'Drinks'
  | 'Groceries'
  | 'Lodging'
  | 'Travel'
  | 'Transit'
  | 'Taxi'
  | 'Car'
  | 'Gas'
  | 'Parking'
  | 'Ticket'
  | 'Movies'
  | 'Music'
  | 'Party'
  | 'Sports';

export type AvatarColorName =
  | 'Pink'
  | 'Blue'
  | 'Green'
  | 'Orange'
  | 'Purple'
  | 'Sky'
  | 'Red'
  | 'Gray';

export interface Money {
  minorUnits: number;
  currency: string;
}

export interface Participant {
  id: string;
  name: string;
  color: AvatarColorName;
  initials: string;
}

export interface Group {
  id: string;
  name: string;
  description: string;
  icon: GroupIcon;
  currency: string;
  participants: Participant[];
  meParticipantId: string | null;
  syncStatus: SyncStatus;
  isOwner: boolean;
  inviteToken: string;
}

export interface GroupSummary {
  group: Group;
  totalSpent: Money;
  syncStatus: SyncStatus;
}

export interface Payer {
  participantId: string;
  amount: Money;
}

export interface Expense {
  id: string;
  groupId: string;
  name: string;
  icon: ExpenseIcon;
  date: string;
  payers: Payer[];
  beneficiaryIds: string[];
  total: Money;
  syncStatus: SyncStatus;
}

export interface Balance {
  participantId: string;
  paid: Money;
  spent: Money;
  net: Money;
}

export interface SettleUpItem {
  fromId: string;
  toId: string;
  amount: Money;
  settlementId: string | null;
  isSettled: boolean;
}

export interface GroupBalances {
  group: Group;
  balances: Balance[];
  settleUp: SettleUpItem[];
  /** What the group has spent. */
  total: Money;
  syncStatus: SyncStatus;
}

/** The amount of an expense that counts towards someone's balance. */
export interface BalanceExpense {
  expense: Expense;
  amount: Money;
}

/** A settlement with [otherId]: positive if they sent it, negative if they got it. */
export interface BalancePayment {
  settlementId: string;
  otherId: string;
  amount: Money;
}

/** What a participant's balance is made of. */
export interface BalanceDetails {
  group: Group;
  participant: Participant;
  balance: Balance;
  paid: BalanceExpense[];
  shares: BalanceExpense[];
  payments: BalancePayment[];
  /** What the payments add to their net. */
  settled: Money;
  syncStatus: SyncStatus;
}

/** Everything a group has spent, oldest first. */
export interface GroupReceipt {
  group: Group;
  expenses: Expense[];
  total: Money;
  syncStatus: SyncStatus;
}

export interface Member {
  uid: string;
  participantId: string | null;
  isMe: boolean;
}

export interface GroupMember {
  member: Member;
  participant: Participant | null;
}

export interface EditableGroup {
  group: Group;
  lockedParticipantIds: string[];
}

export interface EditableExpense {
  group: Group;
  expense: Expense;
}

export interface ExpenseDetails {
  group: Group;
  expense: Expense;
}

export type ActivityType =
  | 'ExpenseAdded'
  | 'ExpenseChanged'
  | 'ExpenseDeleted'
  | 'PaymentRecorded'
  | 'PaymentUndone'
  | 'GroupCreated'
  | 'GroupChanged'
  | 'Joined'
  | 'IdentityChanged'
  | 'Left'
  | 'MemberRemoved'
  | 'LinkReset'
  | 'Unknown';

export type ActivityChangeKind =
  | 'Name'
  | 'Description'
  | 'Icon'
  | 'Currency'
  | 'Date'
  | 'Total'
  | 'Payer'
  | 'SplitAdded'
  | 'SplitRemoved'
  | 'ParticipantAdded'
  | 'ParticipantRemoved'
  | 'ParticipantRenamed'
  | 'Unknown';

export interface HistoryChange {
  kind: ActivityChangeKind;
  person: string | null;
  from: string | null;
  to: string | null;
  fromAmount: Money | null;
  toAmount: Money | null;
}

/** Something someone did in a group. The domain's `ActivityEvent` says what each type uses. */
export interface HistoryItem {
  id: string;
  /** Who did it, or null if it isn't known. */
  actor: Participant | null;
  type: ActivityType;
  expenseId: string | null;
  /** Whether that expense is still there. */
  hasExpense: boolean;
  name: string | null;
  amount: Money | null;
  from: string | null;
  to: string | null;
  changes: HistoryChange[];
  /** When it was done, in epoch milliseconds by the clock of the device that did it. */
  at: number;
  /** When the server got it, by its clock; null until it has. */
  recordedAt: number | null;
}

export interface GroupHistory {
  /** Newest first. */
  items: HistoryItem[];
  hasMore: boolean;
  /** False while these are only what this device has stored, which may be missing some. */
  isUpToDate: boolean;
  /** The server is taking long to answer, so it's worth saying they may be out of date. */
  isLate: boolean;
  /** Nothing was recorded at first: the group is older than histories. */
  isOlderThanHistory: boolean;
}

export interface Settlement {
  id: string;
  groupId: string;
  fromId: string;
  toId: string;
  amount: Money;
  syncStatus: SyncStatus;
}

export interface Invite {
  groupId: string;
  token: string;
}

export type JoinResult = 'Joined' | 'InvalidInvite' | 'Offline';

export interface NewParticipantInput {
  name: string;
  color: AvatarColorName;
}

export interface NewGroupInput {
  name: string;
  description: string;
  icon: GroupIcon;
  currency: string;
  participants: NewParticipantInput[];
  meIndex: number;
}

export interface EditedParticipantInput {
  id: string | null;
  name: string;
  color: AvatarColorName;
}

export interface GroupEditInput {
  id: string;
  name: string;
  description: string;
  icon: GroupIcon;
  currency: string;
  participants: EditedParticipantInput[];
  meIndex: number;
}

export interface DraftPayerInput {
  participantId: string;
  minorUnits: number;
}

export interface ExpenseDraftInput {
  groupId: string;
  name: string;
  icon: ExpenseIcon;
  date: string;
  payers: DraftPayerInput[];
  beneficiaryIds: string[];
}

/** A choice for how numbers are written; no tag or name means the browser's region. */
export interface NumberLocale {
  key: string;
  tag: string | null;
  name: string | null;
}

export type DecimalMark = ',' | '.';
