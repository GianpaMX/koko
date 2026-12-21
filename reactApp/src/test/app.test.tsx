import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import App from '../App';
import * as bridge from '../kmp/bridge';
import type { BalanceDetails, Expense, Group, GroupBalances, GroupReceipt, GroupSummary, HistoryItem } from '../types';

const ana = { id: 'ana', name: 'Ana López', color: 'Pink' as const, initials: 'AL' };
const luis = { id: 'luis', name: 'Luis Méndez', color: 'Blue' as const, initials: 'LM' };
const mxn = (minorUnits: number) => ({ minorUnits, currency: 'MXN' });
const group: Group = {
  id: 'oaxaca',
  name: 'Oaxaca trip',
  description: '',
  icon: 'Landscape',
  currency: 'MXN',
  participants: [ana, luis],
  meParticipantId: 'ana',
  syncStatus: 'Synced',
  isOwner: false,
  inviteToken: 'token',
};
const summary: GroupSummary = { group, totalSpent: mxn(1001), syncStatus: 'Synced' };
const expense: Expense = {
  id: 'mezcal',
  groupId: 'oaxaca',
  name: 'Mezcal',
  icon: 'Drinks',
  date: '2024-11-09',
  payers: [{ participantId: 'ana', amount: mxn(1001) }],
  beneficiaryIds: ['ana', 'luis'],
  total: mxn(1001),
  syncStatus: 'Synced',
};
const balances: GroupBalances = {
  group,
  balances: [{ participantId: 'ana', paid: mxn(1001), spent: mxn(501), net: mxn(300) }],
  settleUp: [{ fromId: 'luis', toId: 'ana', amount: mxn(500), settlementId: null, isSettled: false }],
  total: mxn(1001),
  syncStatus: 'Synced',
};

const balanceDetails: BalanceDetails = {
  group,
  participant: ana,
  balance: balances.balances[0],
  paid: [{ expense, amount: mxn(1001) }],
  shares: [{ expense, amount: mxn(501) }],
  payments: [{ settlementId: 's1', otherId: 'luis', amount: mxn(-200) }],
  settled: mxn(-200),
  syncStatus: 'Synced',
};

const receipt: GroupReceipt = {
  group: { ...group, description: 'Long weekend' },
  expenses: [
    { ...expense, payers: [...expense.payers, { participantId: 'luis', amount: mxn(0) }] },
    { ...expense, id: 'taxi', name: 'Taxi', date: '2024-11-10', beneficiaryIds: ['luis'], total: mxn(500) },
  ],
  total: mxn(1501),
  syncStatus: 'Synced',
};

const at = (hour: number, minute: number, daysAgo = 0) => {
  const date = new Date();
  date.setDate(date.getDate() - daysAgo);
  return date.setHours(hour, minute, 0, 0);
};
const historyItem = (item: Partial<HistoryItem> & Pick<HistoryItem, 'id' | 'type' | 'at'>): HistoryItem => ({
  actor: ana,
  expenseId: null,
  hasExpense: false,
  name: null,
  amount: null,
  from: null,
  to: null,
  changes: [],
  recordedAt: item.at,
  ...item,
});
const change = { person: null, from: null, to: null, fromAmount: null, toAmount: null };
const aboutMezcal = { expenseId: 'mezcal', hasExpense: true, name: 'Mezcal' };
const changed = historyItem({
  id: 'changed',
  type: 'ExpenseChanged',
  at: at(0, 2),
  recordedAt: null,
  ...aboutMezcal,
  changes: [
    { ...change, kind: 'Total', fromAmount: mxn(900), toAmount: mxn(1001) },
    { ...change, kind: 'SplitAdded', person: 'Luis Méndez' },
  ],
});
// Done offline the day before, and synced today.
const deleted = historyItem({
  id: 'deleted',
  type: 'ExpenseDeleted',
  actor: luis,
  at: at(9, 15, 1),
  recordedAt: at(0, 1),
  expenseId: 'taxi',
  name: 'Taxi',
  amount: mxn(12000),
});
const added = historyItem({ id: 'added', type: 'ExpenseAdded', at: at(8, 0, 1), ...aboutMezcal, amount: mxn(900) });
const joined = historyItem({ id: 'joined', type: 'Joined', actor: null, at: at(7, 0, 1) });

/** Newest first, as many as asked for. */
function serveHistory(items: HistoryItem[]) {
  vi.mocked(bridge.observeGroupHistory).mockImplementation(
    (_, limit, onValue) => (
      onValue({
        items: items.slice(0, limit),
        hasMore: items.length >= limit,
        isUpToDate: true,
        isLate: false,
        isOlderThanHistory: items.length < limit,
      }),
      subscription
    ),
  );
}

// The bridge's rules are real; everything that needs Firebase is faked.
vi.mock('../kmp/bridge', async (importActual) => ({
  ...(await importActual<typeof bridge>()),
  initializeBridge: vi.fn(),
  isSignedIn: () => true,
  getDefaultCurrency: () => 'MXN',
  getThemePreference: () => 'Light',
  getLastOpenedGroup: vi.fn(),
  setLastOpenedGroup: vi.fn(),
  isGroupListed: vi.fn(),
  buildJoinLink: () => 'https://koko.example/join/oaxaca/token',
  getNumberLocale: vi.fn(),
  setNumberLocale: vi.fn(),
  createExpense: vi.fn(),
  deleteExpense: vi.fn(),
  getExpenseForEdit: vi.fn(),
  getGroup: vi.fn(),
  recordSettlement: vi.fn(),
  observeGroupSummaries: vi.fn(),
  observeGroupSummary: vi.fn(),
  observeGroupExpenses: vi.fn(),
  observeGroupBalances: vi.fn(),
  observeBalanceDetails: vi.fn(),
  observeGroupReceipt: vi.fn(),
  observeExpenseDetails: vi.fn(),
  observeExpenseHistory: vi.fn(),
  observeGroupHistory: vi.fn(),
}));

const subscription = { cancel: () => {} };

beforeEach(() => {
  vi.clearAllMocks();
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('en-US');
  vi.spyOn(console, 'error').mockImplementation(() => {});
  vi.mocked(bridge.getNumberLocale).mockReturnValue('System');
  vi.mocked(bridge.getLastOpenedGroup).mockReturnValue(null);
  vi.mocked(bridge.setLastOpenedGroup).mockResolvedValue();
  vi.mocked(bridge.isGroupListed).mockResolvedValue(true);
  vi.mocked(bridge.getGroup).mockResolvedValue(group);
  vi.mocked(bridge.observeGroupSummaries).mockImplementation((onValue) => (onValue([summary]), subscription));
  vi.mocked(bridge.observeGroupSummary).mockImplementation((_, onValue) => (onValue(summary), subscription));
  vi.mocked(bridge.observeGroupExpenses).mockImplementation((_, onValue) => (onValue([expense]), subscription));
  vi.mocked(bridge.observeGroupBalances).mockImplementation((_, onValue) => (onValue(balances), subscription));
  vi.mocked(bridge.observeBalanceDetails).mockImplementation(
    (_, __, onValue) => (onValue(balanceDetails), subscription),
  );
  vi.mocked(bridge.observeGroupReceipt).mockImplementation((_, onValue) => (onValue(receipt), subscription));
  vi.mocked(bridge.observeExpenseDetails).mockImplementation(
    (_, __, onValue) => (onValue({ group, expense }), subscription),
  );
  vi.mocked(bridge.observeExpenseHistory).mockImplementation(
    (_, __, onValue) => (onValue([changed, added]), subscription),
  );
  serveHistory([changed, deleted, added, joined]);
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

function open(path: string, width = 1280, height = 800, language = 'en') {
  window.innerWidth = width;
  window.innerHeight = height;
  window.history.replaceState(null, '', path);
  localStorage.setItem('koko.language', language);
  render(<App />);
  return userEvent.setup();
}

const tab = (name: string) => screen.getByRole('tab', { name, hidden: true });
const backdrop = () => document.querySelector('.MuiDialog-container')!;
function clickOutside() {
  fireEvent.mouseDown(backdrop());
  fireEvent.click(backdrop());
}

it('keeps the open group, its tab and its listeners behind Settings', async () => {
  const user = open('/groups/oaxaca');
  await user.click(await screen.findByRole('tab', { name: 'Balances' }));
  await user.click(screen.getByRole('button', { name: 'Settings' }));
  expect(window.location.pathname).toBe('/settings');
  expect(tab('Balances').getAttribute('aria-selected')).toBe('true');

  clickOutside();
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
  expect(tab('Balances').getAttribute('aria-selected')).toBe('true');
  expect(bridge.observeGroupSummaries).toHaveBeenCalledTimes(1);
  expect(bridge.observeGroupSummary).toHaveBeenCalledTimes(1);
});

it('applies a number format to the amounts behind Settings at once', async () => {
  const user = open('/groups/oaxaca');
  expect((await screen.findAllByText('$10.01')).length).toBeGreaterThan(0);
  await user.click(screen.getByRole('button', { name: 'Settings' }));

  await user.click(screen.getByRole('combobox', { name: /Number format/ }));
  await user.click(await screen.findByRole('option', { name: /Deutschland/ }));
  await waitFor(() => expect(screen.getAllByText('10,01 $').length).toBeGreaterThan(0));
  expect(bridge.setNumberLocale).toHaveBeenCalledWith('German');
  expect(screen.queryByText('$10.01')).toBeNull();

  await user.click(screen.getByRole('combobox', { name: /Number format/ }));
  await user.click(await screen.findByRole('option', { name: /System default/ }));
  await waitFor(() => expect(screen.getAllByText('$10.01').length).toBeGreaterThan(0));
});

it('keeps a form open on a click outside, and closes it with Escape', async () => {
  const user = open('/groups/oaxaca');
  await user.click(await screen.findByRole('button', { name: 'Add expense' }));
  const name = await screen.findByRole('textbox', { name: 'Expense name' });
  await user.type(name, 'Tacos');
  clickOutside();
  // Closing goes back in history, which takes effect a moment later.
  await new Promise((resolve) => setTimeout(resolve, 100));
  expect(window.location.pathname).toBe('/groups/oaxaca/expenses/new');
  expect((name as HTMLInputElement).value).toBe('Tacos');

  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
});

it('changes the icon and opens the date picker from the keyboard', async () => {
  const showPicker = vi.fn();
  HTMLInputElement.prototype.showPicker = showPicker;
  const user = open('/groups/oaxaca/expenses/new');
  (await screen.findByRole('button', { name: 'Change expense icon' })).focus();
  await user.keyboard('{Enter}');
  await user.click(await screen.findByRole('menuitem', { name: 'Drinks' }));
  await waitFor(() => expect(screen.queryByRole('menu')).toBeNull());

  screen.getByRole('button', { name: /^Date: / }).focus();
  await user.keyboard(' ');
  expect(showPicker).toHaveBeenCalledTimes(1);
});

const amountField = () => screen.findByRole('textbox', { name: /^Amount paid by/ });

it('reads a decimal comma and saves it', async () => {
  const user = open('/groups/oaxaca/expenses/new');
  await user.type(await amountField(), '12,50');
  expect(((await amountField()) as HTMLInputElement).value).toBe('12,50');
  expect(screen.getAllByText('$12.50').length).toBe(1);
  await user.type(screen.getByRole('textbox', { name: 'Expense name' }), 'Tacos');
  await user.click(screen.getByRole('button', { name: 'Save' }));
  expect(vi.mocked(bridge.createExpense).mock.calls[0][0].payers).toEqual([{ participantId: 'ana', minorUnits: 1250 }]);
});

it('saves the icon picked from the menu', async () => {
  const user = open('/groups/oaxaca/expenses/new');
  await user.type(await amountField(), '80');
  await user.type(screen.getByRole('textbox', { name: 'Expense name' }), 'Ride home');
  await user.click(screen.getByRole('button', { name: 'Change expense icon' }));
  expect(screen.getAllByRole('menuitem').length).toBe(17);
  await user.click(screen.getByRole('menuitem', { name: 'Taxi' }));
  await user.click(screen.getByRole('button', { name: 'Save' }));
  expect(vi.mocked(bridge.createExpense).mock.calls.at(-1)?.[0].icon).toBe('Taxi');
});

it('marks an amount it cannot read and blocks saving until it is fixed', async () => {
  vi.mocked(bridge.getNumberLocale).mockReturnValue('German');
  const user = open('/groups/oaxaca/expenses/new');
  const field = await amountField();
  expect(field.getAttribute('placeholder')).toBe('0,00');
  await user.type(screen.getByRole('textbox', { name: 'Expense name' }), 'Tacos');
  await user.type(field, '1,250');
  const save = screen.getByRole('button', { name: 'Save' }) as HTMLButtonElement;
  expect(screen.getByText('Check this amount')).toBeTruthy();
  expect(field.getAttribute('aria-invalid')).toBe('true');
  expect(save.disabled).toBe(true);

  await user.clear(field);
  await user.type(field, '1.250');
  expect(screen.queryByText('Check this amount')).toBeNull();
  expect(save.disabled).toBe(false);
  expect(screen.getAllByText(/^1\.250,00/).length).toBe(1);
});

it('fills an existing amount in the number format', async () => {
  vi.mocked(bridge.getNumberLocale).mockReturnValue('German');
  vi.mocked(bridge.getExpenseForEdit).mockResolvedValue({ group, expense });
  open('/groups/oaxaca/expenses/mezcal/edit');
  expect(((await amountField()) as HTMLInputElement).value).toBe('10,01');
});

it('shows each share of an expense', async () => {
  open('/groups/oaxaca/expenses/mezcal');
  expect((await screen.findAllByText('$5.01')).length).toBeGreaterThan(0);
  expect(screen.getAllByText('$5.00').length).toBeGreaterThan(0);
});

it('offers a retry when a live query fails', async () => {
  vi.mocked(bridge.observeGroupSummaries).mockImplementationOnce((_, onError) => (onError('boom'), subscription));
  const user = open('/', 390, 844);
  await user.click(await screen.findByRole('button', { name: 'Try again' }));
  expect(await screen.findByText('Oaxaca trip')).toBeTruthy();
});

it('says when a payment could not be recorded', async () => {
  vi.mocked(bridge.recordSettlement).mockRejectedValue(new Error('boom'));
  const user = open('/groups/oaxaca');
  await user.click(await screen.findByRole('tab', { name: 'Balances' }));
  await user.click(screen.getByRole('button', { name: 'Mark paid' }));
  expect(await screen.findByText('Something went wrong. Try again.')).toBeTruthy();
});

it('only says the link was copied when it was', async () => {
  const user = open('/groups/oaxaca');
  const share = await screen.findByRole('button', { name: 'Share link to join' });
  const write = vi.spyOn(navigator.clipboard, 'writeText').mockRejectedValueOnce(new Error('denied'));
  await user.click(share);
  expect(await screen.findByText('Something went wrong. Try again.')).toBeTruthy();
  expect(screen.queryByText(/copied/i)).toBeNull();

  write.mockResolvedValueOnce();
  await user.click(share);
  expect(await screen.findByText(/copied/i)).toBeTruthy();
});

const heading = (name: string) => screen.queryByRole('heading', { name, hidden: true });
/** The receipt on screen, not its copy for the shared image. */
const receiptLine = (name: RegExp) => screen.getByRole('button', { name });

it.each(['click', 'keyboard'])('shows what a balance is made of, by %s', async (how) => {
  const user = open('/groups/oaxaca');
  await user.click(tab('Balances'));
  const row = screen.getByRole('button', { name: /Ana López/ });
  if (how === 'click') {
    await user.click(row);
  } else {
    row.focus();
    await user.keyboard('{Enter}');
  }

  expect(window.location.pathname).toBe('/groups/oaxaca/balances/ana');
  expect(bridge.observeBalanceDetails).toHaveBeenCalledWith('oaxaca', 'ana', expect.anything(), expect.anything());
  expect(heading('Balance details')).toBeTruthy();
  const receipt = screen.getByRole('dialog').textContent;
  expect(receipt).toContain('Total paid$10.01');
  expect(receipt).toContain('Total share$5.01');
  expect(receipt).toContain('1 of 2 · Sat, Nov 9, 2024');
  expect(receipt).toContain('Received from Luis Méndez-$2.00');
  expect(receipt).toContain('gets back+$3.00');

  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
  expect(tab('Balances').getAttribute('aria-selected')).toBe('true');
});

it('opens an expense over the balance receipt and returns to it', async () => {
  const user = open('/groups/oaxaca');
  await user.click(tab('Balances'));
  await user.click(screen.getByRole('button', { name: /Ana López/ }));
  await user.click(receiptLine(/Mezcal.*5\.01/));
  expect(window.location.pathname).toBe('/groups/oaxaca/balances/ana/expenses/mezcal');
  expect(heading('Expense details')).toBeTruthy();

  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/balances/ana'));
  await waitFor(() => expect(heading('Expense details')).toBeNull());
  expect(heading('Balance details')).toBeTruthy();
  expect(bridge.observeBalanceDetails).toHaveBeenCalledTimes(1);
});

it('returns to the balance receipt after deleting an expense', async () => {
  vi.mocked(bridge.getExpenseForEdit).mockResolvedValue({ group, expense });
  vi.mocked(bridge.deleteExpense).mockResolvedValue(undefined);
  const user = open('/groups/oaxaca/balances/ana/expenses/mezcal/edit');
  await user.click(await screen.findByRole('button', { name: 'Delete expense' }));
  await user.click(await screen.findByRole('button', { name: 'Delete' }));

  expect(bridge.deleteExpense).toHaveBeenCalled();
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/balances/ana'));
});

it('closes a balance opened from a direct link to its group', async () => {
  const user = open('/groups/oaxaca/balances/ana');
  await user.click(screen.getByRole('button', { name: 'Back to groups' }));
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
});

it('shows everything a group spent as a receipt', async () => {
  const user = open('/groups/oaxaca');
  await user.click(await screen.findByRole('button', { name: 'Group receipt' }));
  expect(window.location.pathname).toBe('/groups/oaxaca/receipt');
  const text = screen.getByRole('dialog').textContent;
  expect(text).toContain('Oaxaca tripLong weekend2 participantsExpensesMezcalSat, Nov 9, 2024 · AL, LM → all$10.01');
  expect(text).toContain('TaxiSun, Nov 10, 2024 · AL → LM$5.00Total$15.01');
  expect(screen.getByRole('button', { name: 'Share receipt' })).toBeTruthy();
  // Once on screen, and once in the shared image, where it isn't a button.
  expect(screen.getAllByText('Taxi').length).toBe(2);
  expect(screen.getAllByRole('button', { name: /Taxi/ }).length).toBe(1);

  await user.click(receiptLine(/Mezcal/));
  expect(window.location.pathname).toBe('/groups/oaxaca/receipt/expenses/mezcal');
  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/receipt'));
  await waitFor(() => expect(heading('Expense details')).toBeNull());
  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
});

it('returns to the group receipt after deleting an expense', async () => {
  vi.mocked(bridge.getExpenseForEdit).mockResolvedValue({ group, expense });
  vi.mocked(bridge.deleteExpense).mockResolvedValue(undefined);
  const user = open('/groups/oaxaca/receipt/expenses/mezcal/edit');
  await user.click(await screen.findByRole('button', { name: 'Delete expense' }));
  await user.click(await screen.findByRole('button', { name: 'Delete' }));
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/receipt'));
});

it('shows the receipt of a group without a description or expenses', () => {
  vi.mocked(bridge.observeGroupReceipt).mockImplementation(
    (_, onValue) => (onValue({ ...receipt, group, expenses: [], total: mxn(0) }), subscription),
  );
  open('/groups/oaxaca/receipt');
  expect(screen.getByRole('dialog').textContent).toContain('Oaxaca trip2 participantsNo expenses yetTotal$0.00');
});

it('shows the balances as a receipt, from the Balances tab', async () => {
  vi.mocked(bridge.observeGroupBalances).mockImplementation((_, onValue) => {
    onValue({
      ...balances,
      balances: [...balances.balances, { participantId: 'luis', paid: mxn(0), spent: mxn(500), net: mxn(-300) }],
      settleUp: [
        { fromId: 'luis', toId: 'ana', amount: mxn(200), settlementId: 's1', isSettled: true },
        { fromId: 'luis', toId: 'ana', amount: mxn(300), settlementId: null, isSettled: false },
      ],
    });
    return subscription;
  });
  const user = open('/groups/oaxaca');
  await screen.findByRole('button', { name: 'Add expense' });
  expect(screen.queryByRole('button', { name: 'Receipt' })).toBeNull();
  await user.click(tab('Balances'));
  expect(screen.queryByRole('button', { name: 'Add expense' })).toBeNull();
  await user.click(screen.getByRole('button', { name: 'Receipt' }));

  expect(window.location.pathname).toBe('/groups/oaxaca/balances/receipt');
  const text = screen.getByRole('dialog').textContent;
  expect(text).toContain('Oaxaca trip2 participantsWho paid whatALAna LópezPaid $10.01 · Spent $5.01+$3.00');
  expect(text).toContain('LMLuis MéndezPaid $0.00 · Spent $5.00-$3.00How to settle up1 of 2 settled');
  expect(text).toContain('Luis pays AnaSettled$2.00Luis pays Ana$3.00Total spent$10.01');
  expect(screen.getByRole('button', { name: 'Share balances' })).toBeTruthy();

  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
  await waitFor(() => expect(tab('Balances').getAttribute('aria-selected')).toBe('true'));
});

it('says on the receipt that everyone is settled up', () => {
  vi.mocked(bridge.observeGroupBalances).mockImplementation(
    (_, onValue) => (onValue({ ...balances, settleUp: [] }), subscription),
  );
  open('/groups/oaxaca/balances/receipt');
  expect(screen.getByRole('dialog').textContent).toContain('How to settle upEveryone is settled up.Total spent');
});

it('lists who did what, by day', async () => {
  const user = open('/groups/oaxaca');
  (await screen.findByRole('button', { name: 'More options' })).focus();
  await user.keyboard('{Enter}');
  expect(screen.getAllByRole('menuitem').map((item) => item.textContent)).toEqual(['Group history', 'Edit group']);
  await user.keyboard('{Enter}');
  await waitFor(() => expect(screen.queryByRole('menu')).toBeNull());
  expect(window.location.pathname).toBe('/groups/oaxaca/history');

  const [today, yesterday] = [...screen.getByRole('dialog').querySelectorAll('section')].map((day) => day.textContent!);
  expect(today).toMatch(/^Today.*Ana López changed Mezcal12:02\sAMTotal: \$9\.00 → \$10\.01Added to the split: Luis Méndez/);
  expect(today).toMatch(/Luis Méndez deleted Taxi · \$120\.00Yesterday, 9:15\sAM · Synced 12:01\sAM/);
  expect(yesterday).toMatch(/^Yesterday.*Ana López added Mezcal · \$9\.00.*Someone joined/);
  expect(screen.getAllByLabelText('Waiting to sync').length).toBe(1);
  expect(screen.getByText('Changes made before Koko kept a history aren’t shown.')).toBeTruthy();
  // It's gone, so there's nothing to open.
  expect(screen.queryByRole('button', { name: /deleted Taxi/ })).toBeNull();

  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca'));
});

it('opens an expense over the history and returns to it, also after deleting it', async () => {
  vi.mocked(bridge.getExpenseForEdit).mockResolvedValue({ group, expense });
  vi.mocked(bridge.deleteExpense).mockResolvedValue(undefined);
  const user = open('/groups/oaxaca/history');
  await user.click(await screen.findByRole('button', { name: /changed Mezcal/ }));
  expect(window.location.pathname).toBe('/groups/oaxaca/history/expenses/mezcal');
  await user.keyboard('{Escape}');
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/history'));

  await waitFor(() => expect(heading('Expense details')).toBeNull());
  await user.click(await screen.findByRole('button', { name: /changed Mezcal/ }));
  await user.click(screen.getByRole('button', { name: 'Edit expense' }));
  await user.click(await screen.findByRole('button', { name: 'Delete expense' }));
  await user.click(await screen.findByRole('button', { name: 'Delete' }));
  await waitFor(() => expect(window.location.pathname).toBe('/groups/oaxaca/history'));
});

it('writes dates with their year, in the order of the language', async () => {
  const moved = historyItem({
    id: 'moved',
    type: 'ExpenseChanged',
    at: new Date(2023, 10, 8, 12).getTime(),
    ...aboutMezcal,
    changes: [
      { ...change, kind: 'Date', from: '2023-11-09', to: '2024-11-09' },
      { ...change, kind: 'Date', from: 'someday', to: null },
    ],
  });
  serveHistory([moved]);
  open('/groups/oaxaca/history');
  const english = screen.getByRole('dialog').textContent;
  expect(english).toContain('Wed, Nov 8, 2023');
  expect(english).toContain('Date: Thu, Nov 9, 2023 → Sat, Nov 9, 2024');
  expect(english).toContain('Date: someday → ');
  expect(screen.getAllByText('Sat, Nov 9, 2024').length).toBeGreaterThan(0);
  cleanup();

  open('/groups/oaxaca/history', 1280, 800, 'es');
  expect(screen.getByRole('dialog').textContent).toContain('Jue, 9 Nov 2023 → Sáb, 9 Nov 2024');
  cleanup();

  vi.mocked(bridge.getExpenseForEdit).mockResolvedValue({ group, expense });
  open('/groups/oaxaca/expenses/mezcal/edit');
  expect(await screen.findByRole('button', { name: 'Date: Nov 9, 2024' })).toBeTruthy();
});

it('shows older history on demand', async () => {
  serveHistory(Array.from({ length: 70 }, (_, i) => ({ ...joined, id: `joined${i}` })));
  const user = open('/groups/oaxaca/history');
  expect((await screen.findAllByText('Someone joined')).length).toBe(50);
  await user.click(screen.getByRole('button', { name: 'Show more' }));
  await waitFor(() => expect(screen.getAllByText('Someone joined').length).toBe(70));
  expect(screen.queryByRole('button', { name: 'Show more' })).toBeNull();
});

it('only says it is waiting for the server when that takes long', async () => {
  const NOTE = /^Getting the latest changes/;
  const answer = { items: [added], hasMore: false, isUpToDate: false, isLate: false, isOlderThanHistory: false };
  vi.mocked(bridge.observeGroupHistory).mockImplementation((_, __, onValue) => (onValue(answer), subscription));
  open('/groups/oaxaca/history');
  expect(await screen.findByText(/added Mezcal/)).toBeTruthy();
  expect(screen.queryByText(NOTE)).toBeNull();
  cleanup();

  vi.mocked(bridge.observeGroupHistory).mockImplementation(
    (_, __, onValue) => (onValue({ ...answer, isLate: true }), subscription),
  );
  open('/groups/oaxaca/history');
  expect(await screen.findByText(NOTE)).toBeTruthy();
});

it("shows an expense's own history under its receipt, and not in its image", async () => {
  open('/groups/oaxaca/expenses/mezcal');
  expect(await screen.findByText('Ana López changed it')).toBeTruthy();
  expect(screen.getByText('Ana López added it')).toBeTruthy();
  expect(screen.getByText(/^Yesterday, 8:00\sAM$/)).toBeTruthy();
  // The receipt is drawn twice, once for the image. Its history is only there once.
  expect(screen.getAllByText('History').length).toBe(1);
});

it('reopens the group that was open when the app was last left', async () => {
  vi.mocked(bridge.getLastOpenedGroup).mockReturnValue('oaxaca');
  open('/', 390, 844);
  expect(await screen.findByRole('tab', { name: 'Balances' })).toBeTruthy();
  expect(window.location.pathname).toBe('/groups/oaxaca');
  expect(bridge.isGroupListed).toHaveBeenCalledWith('oaxaca');
});

it('takes a reopened group off again when this device no longer lists it', async () => {
  vi.mocked(bridge.getLastOpenedGroup).mockReturnValue('oaxaca');
  vi.mocked(bridge.isGroupListed).mockResolvedValue(false);
  open('/', 390, 844);
  await waitFor(() => expect(window.location.pathname).toBe('/'));
  await waitFor(() => expect(bridge.setLastOpenedGroup).toHaveBeenLastCalledWith(null));
});

it('opens a link it was opened with instead of the last group', async () => {
  vi.mocked(bridge.getLastOpenedGroup).mockReturnValue('flat');
  open('/settings', 390, 844);
  expect(await screen.findByRole('heading', { name: 'Settings' })).toBeTruthy();
  expect(window.location.pathname).toBe('/settings');
  expect(bridge.isGroupListed).not.toHaveBeenCalled();
});

it('remembers the open group, and none once back on the list', async () => {
  const user = open('/groups/oaxaca', 390, 844);
  await screen.findByRole('tab', { name: 'Balances' });
  expect(bridge.setLastOpenedGroup).toHaveBeenLastCalledWith('oaxaca');
  await user.click(screen.getByRole('button', { name: 'Back to groups' }));
  await waitFor(() => expect(bridge.setLastOpenedGroup).toHaveBeenLastCalledWith(null));
});

it('links Settings to the privacy policy in the language shown', async () => {
  open('/settings', 390, 844);
  const link = await screen.findByRole('link', { name: 'Privacy policy' });
  expect(link.getAttribute('href')).toBe('https://gianpamx.github.io/koko/privacy/');
  cleanup();
  open('/settings', 390, 844, 'es');
  const enlace = await screen.findByRole('link', { name: 'Política de privacidad' });
  expect(enlace.getAttribute('href')).toBe('https://gianpamx.github.io/koko/privacy/es/');
});
