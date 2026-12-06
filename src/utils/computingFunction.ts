import dayjs, { type Dayjs } from 'dayjs';
import type { PeriodicAmount, Withdrawal } from '../type/AppType';
import isoWeek from 'dayjs/plugin/isoWeek';
dayjs.extend(isoWeek);

export const calculateSaving = (
  salary: number | undefined,
  dataset: number[]
): number => {
  const total =
    dataset.length > 0 ? dataset.reduce((acc, value) => acc + value, 0) : 0;
  return salary ? salary - total : 0;
};

/**
 * Builds a short label for a Monday-to-Sunday week, e.g. "Dec 1 – 7" or,
 * when the week spans two months, "Dec 29 – Jan 4".
 */
export function formatWeekLabel(start: Dayjs, end: Dayjs): string {
  const endFormat = start.isSame(end, 'month') ? 'D' : 'MMM D';
  return `${start.format('MMM D')} – ${end.format(endFormat)}`;
}

export function getWeeklyAmounts(withdrawals: Withdrawal[]): PeriodicAmount[] {
  const weeks = new Map<string, PeriodicAmount>();

  withdrawals.forEach((withdrawal) => {
    const date = dayjs(withdrawal.date);

    const startOfWeek = date.startOf('isoWeek');

    const endOfWeek = date.endOf('isoWeek');

    const key = startOfWeek.format('YYYY-MM-DD');

    if (!weeks.has(key)) {
      weeks.set(key, {
        label: formatWeekLabel(startOfWeek, endOfWeek),
        amount: 0,
      });
    }

    weeks.get(key)!.amount += withdrawal.amount;
  });

  return Array.from(weeks.entries())
    .sort(([a], [b]) => dayjs(a).valueOf() - dayjs(b).valueOf())
    .map(([, value]) => value);
}

export function getAmountsByReason(
  withdrawals: Withdrawal[]
): PeriodicAmount[] {
  const totals = new Map<string, number>();

  withdrawals.forEach((withdrawal) => {
    withdrawal.details.forEach(({ reason, price }) => {
      totals.set(reason, (totals.get(reason) ?? 0) + price);
    });
  });

  // Legacy withdrawals may carry zero-price details (rebuilt from the old
  // `reasons` field by the form), so drop reasons that sum to 0. Reasons are
  // grouped by exact match (case-sensitive).
  return Array.from(totals.entries())
    .map(([label, amount]) => ({ label, amount }))
    .filter(({ amount }) => amount > 0)
    .sort((a, b) => b.amount - a.amount);
}

export function calculateTrendRate(previous: number, current: number): string {
  if (previous === 0) {
    if (current === 0) return '0.00%';
    return '+100.00%';
  }

  const trend = ((current - previous) / previous) * 100;

  return `${trend >= 0 ? '+' : ''}${trend.toFixed(2)}%`;
}
