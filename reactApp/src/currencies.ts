import type { AvatarColorName } from './types';
import type { MessageKey } from './i18n';

export interface Currency {
  code: string;
  symbol: string;
}

export const CURRENCIES: Currency[] = [
  { code: 'BRL', symbol: 'R$' },
  { code: 'CAD', symbol: '$' },
  { code: 'CHF', symbol: 'CHF' },
  { code: 'CNY', symbol: '¥' },
  { code: 'EUR', symbol: '€' },
  { code: 'GBP', symbol: '£' },
  { code: 'INR', symbol: '₹' },
  { code: 'JPY', symbol: '¥' },
  { code: 'KWD', symbol: 'KD' },
  { code: 'MAD', symbol: 'DH' },
  { code: 'MXN', symbol: '$' },
  { code: 'NGN', symbol: '₦' },
  { code: 'PLN', symbol: 'zł' },
  { code: 'SAR', symbol: 'SR' },
  { code: 'SEK', symbol: 'kr' },
  { code: 'USD', symbol: '$' },
  { code: 'XAF', symbol: 'FCFA' },
  { code: 'XCD', symbol: '$' },
  { code: 'XOF', symbol: 'CFA' },
  { code: 'ZAR', symbol: 'R' },
];

const CURRENCY_NAME_KEYS: Record<string, MessageKey> = {
  BRL: 'currency_brl',
  CAD: 'currency_cad',
  CHF: 'currency_chf',
  CNY: 'currency_cny',
  EUR: 'currency_eur',
  GBP: 'currency_gbp',
  INR: 'currency_inr',
  JPY: 'currency_jpy',
  KWD: 'currency_kwd',
  MAD: 'currency_mad',
  MXN: 'currency_mxn',
  NGN: 'currency_ngn',
  PLN: 'currency_pln',
  SAR: 'currency_sar',
  SEK: 'currency_sek',
  USD: 'currency_usd',
  XAF: 'currency_xaf',
  XCD: 'currency_xcd',
  XOF: 'currency_xof',
  ZAR: 'currency_zar',
};

export const DEFAULT_CURRENCY: Currency = CURRENCIES.find((c) => c.code === 'MXN')!;

export function currencyByCode(code: string): Currency | undefined {
  return CURRENCIES.find((c) => c.code === code);
}

export function currencySymbol(code: string): string {
  return currencyByCode(code)?.symbol ?? code;
}

export function currencyNameKey(code: string): MessageKey | undefined {
  return CURRENCY_NAME_KEYS[code];
}

export function formatMoney(minorUnits: number, currencyCode: string): string {
  const symbol = currencySymbol(currencyCode);
  const negative = minorUnits < 0;
  const digits = Math.abs(minorUnits).toString().padStart(3, '0');
  const major = digits
    .slice(0, -2)
    .split('')
    .reverse()
    .join('')
    .replace(/(\d{3})(?=\d)/g, '$1,')
    .split('')
    .reverse()
    .join('');
  const minor = digits.slice(-2);
  const separator = /[A-Za-z]$/.test(symbol) ? ' ' : '';
  return `${negative ? '−' : ''}${symbol}${separator}${major}.${minor}`;
}

const MAX_WHOLE_DIGITS = 12;
const AMOUNT_PATTERN = /^(\d{1,12}(\.\d{0,2})?|\.\d{1,2})$/;

export function filterAmountInput(text: string): string | null {
  const kept = text.replace(/[^0-9.]/g, '');
  if ((kept.match(/\./g)?.length ?? 0) > 1) return null;
  if (kept.slice(kept.indexOf('.') + 1).length > 2 && kept.includes('.')) return null;
  if (kept.split('.')[0].length > MAX_WHOLE_DIGITS) return null;
  return kept;
}

export function parseMinorUnits(text: string): number | null {
  const plain = text.replace(/,/g, '');
  if (!AMOUNT_PATTERN.test(plain)) return null;
  const whole = plain.includes('.') ? plain.slice(0, plain.indexOf('.')).trim() || '0' : plain;
  const decimals = (plain.split('.')[1] ?? '').padEnd(2, '0');
  return Number(whole) * 100 + Number(decimals);
}

export function formatAmountInput(minorUnits: number): string {
  return `${Math.floor(minorUnits / 100)}.${String(minorUnits % 100).padStart(2, '0')}`;
}

export function groupAmount(text: string): string {
  const dot = text.indexOf('.');
  const wholeLength = dot < 0 ? text.length : dot;
  let result = '';
  for (let i = 0; i < text.length; i++) {
    if (i > 0 && i < wholeLength && (wholeLength - i) % 3 === 0) result += ',';
    result += text[i];
  }
  return result;
}

export function todayIso(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

function dateParts(iso: string): { y: number; m: number; d: number } {
  const [y, m, d] = iso.split('-').map(Number);
  return { y, m, d };
}

export function formatWeekdayMonthDay(
  iso: string,
  weekdays: readonly string[] = WEEKDAYS,
  months: readonly string[] = MONTHS,
): string {
  const { y, m, d } = dateParts(iso);
  const date = new Date(Date.UTC(y, m - 1, d));
  const weekday = weekdays[(date.getUTCDay() + 6) % 7] ?? '';
  return `${weekday}, ${months[m - 1] ?? ''} ${d}`;
}

export function formatMonthDay(iso: string, months: readonly string[] = MONTHS): string {
  const { m, d } = dateParts(iso);
  return `${months[m - 1] ?? ''} ${d}`;
}

export const AVATAR_COLORS: Record<AvatarColorName, { container: string; content: string }> = {
  Pink: { container: '#FFD8E4', content: '#3E001D' },
  Blue: { container: '#D3E3FD', content: '#041E49' },
  Green: { container: '#C4EED0', content: '#0A3818' },
  Orange: { container: '#FFDDB3', content: '#3D2400' },
  Purple: { container: '#E8DEF8', content: '#21005D' },
  Sky: { container: '#C2E7FF', content: '#001D35' },
  Red: { container: '#FFDAD6', content: '#410002' },
  Gray: { container: '#E6E1E5', content: '#1D1B20' },
};

export const AVATAR_COLOR_ORDER: AvatarColorName[] = [
  'Pink',
  'Blue',
  'Green',
  'Orange',
  'Purple',
  'Sky',
  'Red',
  'Gray',
];

export function initialsOf(name: string): string {
  const words = name.trim().split(/\s+/).filter(Boolean);
  if (words.length === 0) return '';
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
  return `${words[0][0]}${words[1][0]}`.toUpperCase();
}

export function firstNameOf(name: string): string {
  return name.trim().split(/\s+/)[0] ?? '';
}
