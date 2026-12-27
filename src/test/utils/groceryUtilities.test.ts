import { describe, expect, it } from 'vitest';
import type { GroceryItem } from '../../type/AppType';
import {
  buildGroceryWithdrawal,
  getLineTotal,
  normalizeItemName,
} from '../../utils/groceryUtilities';

const user = { id: 'user-1', email: 'user@example.com' };
const date = new Date('2026-12-27T10:00:00');

const makeItem = (
  name: string,
  quantity: number,
  unitPrice: number
): GroceryItem => ({
  id: name,
  ownerId: user.id,
  name,
  isChecked: true,
  quantity,
  unitPrice,
  createdAt: date,
});

describe('getLineTotal', () => {
  it('multiplies and rounds away floating point noise', () => {
    expect(getLineTotal({ quantity: 3, unitPrice: 1500 })).toBe(4500);
    expect(getLineTotal({ quantity: 3, unitPrice: 0.1 })).toBe(0.3);
  });
});

describe('normalizeItemName', () => {
  it('trims and reuses the spelling of a known reason', () => {
    expect(normalizeItemName('  milk ', ['Milk'])).toBe('Milk');
    expect(normalizeItemName('brown   rice', ['Rice'])).toBe('brown rice');
  });
});

describe('buildGroceryWithdrawal', () => {
  it('makes one withdrawal with a reason and a line total per item', () => {
    const withdrawal = buildGroceryWithdrawal(
      [makeItem('Rice', 1, 12000), makeItem('Milk', 3, 1500)],
      user,
      ' Market ',
      date
    );

    expect(withdrawal).toEqual({
      ownerId: 'user-1',
      email: 'user@example.com',
      reasons: ['Rice', 'Milk'],
      details: [
        { reason: 'Rice', price: 12000 },
        { reason: 'Milk', price: 4500 },
      ],
      amount: 16500,
      date,
      location: 'Market',
      isForecast: false,
      comments: expect.stringMatching(/^Milk: 3 × 1\s500 Ar$/),
    });
  });

  it('lists a repeated product once in the reasons but keeps both details', () => {
    const withdrawal = buildGroceryWithdrawal(
      [makeItem('Milk', 1, 1500), makeItem('Milk', 1, 2000)],
      user,
      '',
      date
    );

    expect(withdrawal.reasons).toEqual(['Milk']);
    expect(withdrawal.details).toHaveLength(2);
    expect(withdrawal.amount).toBe(3500);
  });

  it('falls back to a default location and leaves out empty comments', () => {
    const withdrawal = buildGroceryWithdrawal(
      [makeItem('Rice', 1, 12000)],
      user,
      '  ',
      date
    );

    expect(withdrawal.location).toBe('Groceries');
    expect(withdrawal).not.toHaveProperty('comments');
  });
});
