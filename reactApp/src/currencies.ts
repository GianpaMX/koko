import type { AvatarColorName, DecimalMark } from './types';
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

/** The decimal mark of the region in [locale]: a comma, or a point for anything else. */
export function decimalMark(locale: string): DecimalMark {
  const parts = new Intl.NumberFormat(locale, { style: 'currency', currency: 'USD' }).formatToParts(0.5);
  return parts.find((part) => part.type === 'decimal')?.value === ',' ? ',' : '.';
}

/**
 * [minorUnits] as the region in [locale] writes money ("$1,400.50", "1.400,50 $"), with Koko's symbol
 * for the currency. Always shows two decimals. Components get it from useFormatMoney, which knows the
 * region to use.
 */
export function formatMoney(minorUnits: number, currencyCode: string, locale: string): string {
  const symbol = currencySymbol(currencyCode);
  // Any currency with a plain symbol does: only its place in the pattern is used.
  const format = new Intl.NumberFormat(locale, {
    style: 'currency',
    currency: 'USD',
    currencyDisplay: 'narrowSymbol',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
  // A decimal string, so a large amount isn't rounded by dividing it. TypeScript's ES2022 types only
  // know numbers here; a browser that doesn't read strings exactly converts them to one.
  const digits = Math.abs(minorUnits).toString().padStart(3, '0');
  const amount = `${minorUnits < 0 ? '-' : ''}${digits.slice(0, -2)}.${digits.slice(-2)}` as unknown as number;
  return format
    .formatToParts(amount)
    .map((part) => (part.type === 'currency' ? symbol : part.value))
    .join('')
    .replace(/(\p{L})(?=\p{Nd})/gu, '$1\u00a0');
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

export function firstNameOf(name: string): string {
  return name.trim().split(/\s+/)[0] ?? '';
}
