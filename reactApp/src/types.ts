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
  | 'Ticket'
  | 'Drinks'
  | 'Gas'
  | 'Restaurant'
  | 'Lodging'
  | 'Groceries'
  | 'Travel';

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
