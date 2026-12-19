import { useI18n } from '.';

export interface FormatDate {
  /** "Nov 9, 2024" */
  date: (iso: string) => string;
  /** "Sat, Nov 9, 2024" */
  weekdayDate: (iso: string) => string;
}

/**
 * Writes YYYY-MM-DD days in the app's language, with the same strings as Compose's `DateText.kt`,
 * which decide the order of the day and the month.
 */
export function useFormatDate(): FormatDate {
  const { t, ta } = useI18n();
  const partsOf = (iso: string) => {
    const [year, month, day] = iso.split('-').map(Number);
    // UTC on both ends, so no time zone can shift it.
    const weekday = (new Date(Date.UTC(year, month - 1, day)).getUTCDay() + 6) % 7;
    return { year, day, month: ta('months_short')[month - 1] ?? '', weekday: ta('weekdays_short')[weekday] ?? '' };
  };
  return {
    date: (iso) => {
      const { year, month, day } = partsOf(iso);
      return t('date_month_day_year', month, day, year);
    },
    weekdayDate: (iso) => {
      const { year, month, day, weekday } = partsOf(iso);
      return t('date_weekday_month_day_year', weekday, month, day, year);
    },
  };
}
