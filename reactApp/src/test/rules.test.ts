import { describe, expect, it } from 'vitest';
import { formatMoney, formatWeekdayMonthDay } from '../currencies';
import { filterAmountInput, initialsOf, parseMinorUnits, splitEqually } from '../kmp/bridge';
import { imageFileName } from '../shareImage';

// The rules themselves are tested in :domain; this checks what JavaScript gets from the bridge.
describe('rules from the bridge', () => {
  it('splits into shares that add up', () => {
    expect(splitEqually(1000, 3)).toEqual([334, 333, 333]);
  });

  it('reads amounts, with null for what is not one', () => {
    expect(parseMinorUnits('1,400.50')).toBe(140050);
    expect(parseMinorUnits('0')).toBe(0);
    expect(parseMinorUnits('')).toBeNull();
    expect(filterAmountInput('$12')).toBe('12');
    expect(filterAmountInput('1.234')).toBeNull();
  });

  it('keeps amounts beyond 32 bits exact', () => {
    expect(parseMinorUnits('999999999999.99')).toBe(99999999999999);
    expect(splitEqually(99999999999999, 2)).toEqual([50000000000000, 49999999999999]);
  });

  it('gets initials', () => {
    expect(initialsOf('Ana López')).toBe('AL');
  });
});

describe('formatting', () => {
  it('formats money', () => {
    expect(formatMoney(123456789, 'MXN')).toBe('$1,234,567.89');
    expect(formatMoney(-5, 'SEK')).toBe('−kr 0.05');
    expect(formatMoney(100, 'XYZ')).toBe('XYZ 1.00');
  });

  it('formats dates without shifting them by time zone', () => {
    expect(formatWeekdayMonthDay('2024-11-09')).toBe('Sat, Nov 9');
  });

  it('names shared images after the expense', () => {
    expect(imageFileName('Monte Albán tickets')).toBe('koko-monte-alban-tickets.png');
    expect(imageFileName('東京 ラーメン')).toBe('koko-東京-ラーメン.png');
    expect(imageFileName(`${'a'.repeat(39)} bcd`)).toBe(`koko-${'a'.repeat(39)}.png`);
    expect(imageFileName('!!!')).toBe('koko-ticket.png');
  });
});
