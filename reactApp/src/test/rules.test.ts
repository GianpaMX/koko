import { describe, expect, it } from 'vitest';
import { decimalMark, formatMoney, formatWeekdayMonthDay } from '../currencies';
import { initialsOf, parseMinorUnits, splitEqually } from '../kmp/bridge';
import { imageFileName } from '../shareImage';

// The rules themselves are tested in :domain; this checks what JavaScript gets from the bridge.
describe('rules from the bridge', () => {
  it('splits into shares that add up', () => {
    expect(splitEqually(1000, 3)).toEqual([334, 333, 333]);
  });

  it('reads amounts, with null for what is not one', () => {
    expect(parseMinorUnits('1,400.50', '.')).toBe(140050);
    expect(parseMinorUnits('12,50', '.')).toBe(1250);
    expect(parseMinorUnits('0', '.')).toBe(0);
    expect(parseMinorUnits('', '.')).toBeNull();
    expect(parseMinorUnits('1,250', '.')).toBe(125000);
    expect(parseMinorUnits('1,250', ',')).toBeNull();
  });

  it('keeps amounts beyond 32 bits exact', () => {
    expect(parseMinorUnits('999999999999.99', '.')).toBe(99999999999999);
    expect(splitEqually(99999999999999, 2)).toEqual([50000000000000, 49999999999999]);
  });

  it('gets initials', () => {
    expect(initialsOf('Ana López')).toBe('AL');
  });
});

describe('formatting', () => {
  // With plain spaces instead of the no-break ones that keep an amount on one line.
  const money = (minorUnits: number, code: string, locale: string) =>
    formatMoney(minorUnits, code, locale).replace(/[\u00a0\u202f]/g, ' ');

  it('writes money as the region does, with our symbols', () => {
    expect(money(123456789, 'MXN', 'en-US')).toBe('$1,234,567.89');
    expect(money(123456789, 'MXN', 'es-MX')).toBe('$1,234,567.89');
    expect(money(123456789, 'MXN', 'de-DE')).toBe('1.234.567,89 $');
    expect(money(123456789, 'EUR', 'pt-BR')).toBe('€ 1.234.567,89');
    expect(money(1050, 'JPY', 'ja-JP')).toBe('¥10.50');
  });

  it('knows each decimal mark', () => {
    expect(['en-US', 'es-MX', 'de-CH', 'ar-EG'].map(decimalMark)).toEqual(['.', '.', '.', '.']);
    expect(['de-DE', 'es-ES', 'pt-BR', 'sv-SE'].map(decimalMark)).toEqual([',', ',', ',', ',']);
  });

  it('handles negatives, letter symbols, unknown currencies and large amounts', () => {
    expect(money(-5, 'EUR', 'de-DE')).toBe('-0,05 €');
    expect(money(-5, 'SEK', 'en-US')).toBe('-kr 0.05');
    expect(money(100, 'XYZ', 'en-US')).toBe('XYZ 1.00');
    expect(money(99999999999999, 'MXN', 'en-US')).toBe('$999,999,999,999.99');
  });

  it('formats dates without shifting them by time zone', () => {
    expect(formatWeekdayMonthDay('2024-11-09')).toBe('Sat, Nov 9');
  });

  it('names shared images after the expense', () => {
    expect(imageFileName('Monte Albán tickets')).toBe('koko-monte-alban-tickets.png');
    expect(imageFileName('東京 ラーメン')).toBe('koko-東京-ラーメン.png');
    expect(imageFileName(`${'a'.repeat(39)} bcd`)).toBe(`koko-${'a'.repeat(39)}.png`);
    expect(imageFileName('!!!')).toBe('koko-receipt.png');
  });
});
