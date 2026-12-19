import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import App from '../App';
import * as bridge from '../kmp/bridge';
import type { BalanceDetails, Expense, Group, GroupBalances, GroupSummary } from '../types';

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

// The bridge's rules are real; everything that needs Firebase is faked.
vi.mock('../kmp/bridge', async (importActual) => ({
  ...(await importActual<typeof bridge>()),
  initializeBridge: vi.fn(),
  isSignedIn: () => true,
  getDefaultCurrency: () => 'MXN',
  getThemePreference: () => 'Light',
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
  observeExpenseDetails: vi.fn(),
}));

const subscription = { cancel: () => {} };

beforeEach(() => {
  vi.clearAllMocks();
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('en-US');
  vi.spyOn(console, 'error').mockImplementation(() => {});
  vi.mocked(bridge.getNumberLocale).mockReturnValue('System');
  vi.mocked(bridge.getGroup).mockResolvedValue(group);
  vi.mocked(bridge.observeGroupSummaries).mockImplementation((onValue) => (onValue([summary]), subscription));
  vi.mocked(bridge.observeGroupSummary).mockImplementation((_, onValue) => (onValue(summary), subscription));
  vi.mocked(bridge.observeGroupExpenses).mockImplementation((_, onValue) => (onValue([expense]), subscription));
  vi.mocked(bridge.observeGroupBalances).mockImplementation((_, onValue) => (onValue(balances), subscription));
  vi.mocked(bridge.observeBalanceDetails).mockImplementation(
    (_, __, onValue) => (onValue(balanceDetails), subscription),
  );
  vi.mocked(bridge.observeExpenseDetails).mockImplementation(
    (_, __, onValue) => (onValue({ group, expense }), subscription),
  );
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

function open(path: string, width = 1280, height = 800) {
  window.innerWidth = width;
  window.innerHeight = height;
  window.history.replaceState(null, '', path);
  localStorage.setItem('koko.language', 'en');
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
  const share = await screen.findByRole('button', { name: /^Share/ });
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
  expect(receipt).toContain('1 of 2 · Sat, Nov 9');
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
