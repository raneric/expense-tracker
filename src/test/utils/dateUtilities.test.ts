import dayjs from 'dayjs';
import { afterEach, describe, expect, it, vi } from 'vitest';

import type { Withdrawal } from '../../type/AppType';
import {
  calculateSaving,
  formatWeekLabel,
  getWeeklyAmounts,
} from '../../utils/computingFunction';
import {
  getCurrentWeekFilterRange,
  getDefaultDateFilterRange,
  getPreviousWeekFilterRange,
} from '../../utils/dataGeneratorUtilities';
import {
  formatDateForInput,
  parseDateInput,
} from '../../utils/validationUtilities';

afterEach(() => {
  vi.useRealTimers();
});

const ymd = (date?: Date) => dayjs(date).format('YYYY-MM-DD');

const makeWithdrawal = (date: string, amount: number): Withdrawal => ({
  reasons: [],
  date: parseDateInput(date),
  amount,
  location: '',
  isForecast: false,
  details: [],
});

describe('test time zone', () => {
  it('runs in Madagascar time (UTC+3)', () => {
    expect(new Date(2026, 11, 1).getTimezoneOffset()).toBe(-180);
  });
});

describe('formatDateForInput', () => {
  it('keeps the local calendar day at midnight', () => {
    expect(formatDateForInput(new Date(2026, 11, 1))).toBe('2026-12-01');
  });

  it('keeps the local calendar day at the end of the day', () => {
    expect(formatDateForInput(new Date(2026, 11, 31, 23, 59, 59))).toBe(
      '2026-12-31'
    );
  });

  it('returns an empty string without a date', () => {
    expect(formatDateForInput(undefined)).toBe('');
  });

  it('shows the start of the current month filter as the 1st', () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 11, 15, 10));

    expect(formatDateForInput(getDefaultDateFilterRange().startDate)).toBe(
      '2026-12-01'
    );
  });
});

describe('parseDateInput', () => {
  it('parses a date input value as local midnight', () => {
    const date = parseDateInput('2026-12-15');

    expect(date.getFullYear()).toBe(2026);
    expect(date.getMonth()).toBe(11);
    expect(date.getDate()).toBe(15);
    expect(date.getHours()).toBe(0);
  });

  it('round-trips with formatDateForInput', () => {
    expect(formatDateForInput(parseDateInput('2027-01-01'))).toBe(
      '2027-01-01'
    );
  });
});

describe('week filter ranges', () => {
  it.each([
    ['Monday', new Date(2026, 11, 7, 9)],
    ['Wednesday', new Date(2026, 11, 9, 9)],
    ['Sunday', new Date(2026, 11, 13, 20)],
  ])('current week on %s runs Monday Dec 7 to Sunday Dec 13', (_, now) => {
    vi.useFakeTimers();
    vi.setSystemTime(now);

    const range = getCurrentWeekFilterRange();

    expect(ymd(range.startDate)).toBe('2026-12-07');
    expect(ymd(range.endDate)).toBe('2026-12-13');
    expect(range.startDate!.getHours()).toBe(0);
    expect(range.endDate!.getHours()).toBe(23);
  });

  it('previous week on a Sunday is the week before', () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 11, 13, 20));

    const range = getPreviousWeekFilterRange();

    expect(ymd(range.startDate)).toBe('2026-11-30');
    expect(ymd(range.endDate)).toBe('2026-12-06');
  });
});

describe('week labels', () => {
  it('labels a week inside one month', () => {
    expect(formatWeekLabel(dayjs('2026-12-07'), dayjs('2026-12-13'))).toBe(
      'Dec 7 – 13'
    );
  });

  it('labels a week spanning two months with both months', () => {
    expect(formatWeekLabel(dayjs('2026-12-28'), dayjs('2027-01-03'))).toBe(
      'Dec 28 – Jan 3'
    );
  });

  it('groups withdrawals by ISO week with correct labels', () => {
    const weeks = getWeeklyAmounts([
      makeWithdrawal('2026-12-31', 1000),
      makeWithdrawal('2027-01-03', 500),
      makeWithdrawal('2027-01-04', 200),
    ]);

    expect(weeks).toEqual([
      { label: 'Dec 28 – Jan 3', amount: 1500 },
      { label: 'Jan 4 – 10', amount: 200 },
    ]);
  });
});

describe('calculateSaving', () => {
  it('returns the full salary when nothing was spent', () => {
    expect(calculateSaving(500000, [])).toBe(500000);
    expect(calculateSaving(500000, [0, 0])).toBe(500000);
  });

  it('subtracts spending from salary', () => {
    expect(calculateSaving(500000, [100000, 50000])).toBe(350000);
  });

  it('returns 0 when salary is unknown', () => {
    expect(calculateSaving(undefined, [100000])).toBe(0);
  });
});
