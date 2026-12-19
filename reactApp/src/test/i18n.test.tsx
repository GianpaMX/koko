import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, expect, it } from 'vitest';
import { I18nProvider, useI18n } from '../i18n';

function Sample() {
  const { t, tn } = useI18n();
  return (
    <>
      <p>{t('expense_details_share')}</p>
      <p>{t('group_detail_currency', 'MXN', 'Peso')}</p>
      <p>{tn('participants_count', 1, 1)}</p>
      <p>{tn('participants_count', 3, 3)}</p>
    </>
  );
}

afterEach(cleanup);

it.each([
  ['en', 'Share expense', '1 participant', '3 participants'],
  ['es', 'Compartir gasto', '1 participante', '3 participantes'],
] as const)('translates to %s', (language, text, one, many) => {
  render(
    <I18nProvider languageSetting={language}>
      <Sample />
    </I18nProvider>,
  );
  expect(screen.getByText(text)).toBeTruthy();
  expect(screen.getByText(one)).toBeTruthy();
  expect(screen.getByText(many)).toBeTruthy();
  expect(screen.getByText(/MXN.*Peso/)).toBeTruthy();
});
