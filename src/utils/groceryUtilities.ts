import type {
  GroceryItem,
  GroceryPurchase,
  User,
  Withdrawal,
} from '../type/AppType';
import { toLocalMgCurrency } from './formatterUtilities';
import { removeDuplicateValues } from './validationUtilities';

const DEFAULT_LOCATION = 'Groceries';

const roundToCents = (amount: number) => Math.round(amount * 100) / 100;

/** Price paid for an item: quantity × unit price. */
export function getLineTotal({ quantity, unitPrice }: GroceryPurchase): number {
  return roundToCents(quantity * unitPrice);
}

/** Total paid for a list of items. */
export function getItemsTotal(items: GroceryItem[]): number {
  return roundToCents(
    items.reduce((total, item) => total + getLineTotal(item), 0)
  );
}

/** Describes how a line total was reached, e.g. "3 × 1 500 Ar". */
export function formatPurchase({
  quantity,
  unitPrice,
}: GroceryPurchase): string {
  return `${quantity.toLocaleString('fr-FR')} × ${toLocalMgCurrency(unitPrice)}`;
}

/**
 * Cleans up a typed item name. When a known reason differs only by case, its
 * spelling is reused: the dashboard groups reasons by exact match, so "milk"
 * and "Milk" would otherwise be counted separately.
 */
export function normalizeItemName(name: string, reasons: string[]): string {
  const trimmed = name.trim().replace(/\s+/g, ' ');
  const known = reasons.find(
    (reason) => reason.toLowerCase() === trimmed.toLowerCase()
  );
  return known ?? trimmed;
}

/**
 * Builds the withdrawal for a finished shopping trip. Each item becomes a
 * reason and a detail holding its line total, which is what the dashboard
 * adds up. Quantities other than 1 are kept in the comments.
 */
export function buildGroceryWithdrawal(
  items: GroceryItem[],
  user: User,
  location: string,
  date: Date
): Withdrawal {
  const comments = items
    .filter(({ quantity }) => quantity !== 1)
    .map((item) => `${item.name}: ${formatPurchase(item)}`)
    .join(' · ');

  return {
    ownerId: user.id,
    email: user.email,
    reasons: removeDuplicateValues(items.map(({ name }) => name)),
    details: items.map((item) => ({
      reason: item.name,
      price: getLineTotal(item),
    })),
    amount: getItemsTotal(items),
    date,
    location: location.trim() || DEFAULT_LOCATION,
    isForecast: false,
    // Firestore refuses undefined values, so leave the field out when empty
    ...(comments && { comments }),
  };
}
