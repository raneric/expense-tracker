import dayjs from 'dayjs';
import { AuthError } from '../services/Auth/AuthError';
import type { LoginCredentials, ValidatorConfig } from '../type/AppType';

export const EMAIL_REGEX = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;

/**
 * Validates a string input against the provided validation rules
 * and updates the associated form state.
 *
 * Validation checks:
 * - Value must not be empty.
 * - Value must match the supplied regular expression.
 *
 * On success, clears any error, marks the input as valid,
 * and stores the validated value.
 *
 * @param value Input value to validate.
 * @param config Validation configuration and state setters.
 */
export function validateInput(value: string, config: ValidatorConfig<string>) {
  const { regex, emptyMessage, invalidMessage, setError, setValid, setData } =
    config;

  if (value === '') {
    setError(emptyMessage);
    setValid(false);
    return;
  }

  if (!regex.test(value)) {
    setError(invalidMessage);
    setValid(false);
    return;
  }

  setError('');
  setValid(true);
  setData(value);
}

/**
 * Removes duplicate entries from an array while preserving
 * the order of the first occurrence of each value.
 *
 * @param values Array containing potential duplicates.
 * @returns Array containing unique values only.
 */
export function removeDuplicateValues<T>(values: T[]): T[] {
  return Array.from(new Set(values));
}

/**
 * Determines whether a string value is either not a valid
 * number or represents a negative number.
 *
 * Useful for validating numeric form inputs before parsing.
 *
 * @param value String value to validate.
 * @returns True when the value is NaN or negative.
 */
export function isNanOrNegative(value: string): boolean {
  return isNaN(Number(value)) || Number(value) < 0;
}

/**
 * Validates login credentials before attempting authentication.
 *
 * Throws an AuthError when either the email or password
 * is missing.
 *
 * @param credentials User login credentials.
 * @throws AuthError If email or password is not provided.
 */
export function validateCredentials({
  email,
  password,
}: LoginCredentials): void {
  if (!email) {
    throw new AuthError('Email is required');
  }

  if (!password) {
    throw new AuthError('Password is required');
  }
}

/**
 * Formats a Date object into the YYYY-MM-DD format commonly
 * used by HTML date input fields.
 *
 * Uses the user's local time zone, so midnight on Dec 1 stays "2026-12-01"
 * (`toISOString()` would turn it into "2026-11-30" east of UTC).
 *
 * @param date Date to format.
 * @returns Date string in YYYY-MM-DD format, or '' when no date is given.
 */
export function formatDateForInput(date?: Date): string {
  if (!date) return '';
  return dayjs(date).format('YYYY-MM-DD');
}

/**
 * Parses the YYYY-MM-DD value of an HTML date input as a local date
 * (midnight in the user's time zone).
 *
 * `new Date('2026-12-01')` would instead parse it as midnight UTC, which is
 * a different calendar day for users west of UTC and 03:00 in Madagascar.
 *
 * @param value Date input value in YYYY-MM-DD format.
 * @returns Local date at the start of that day.
 */
export function parseDateInput(value: string): Date {
  return dayjs(value).startOf('day').toDate();
}

/**
 * Checks whether a given date occurs after today.
 *
 * The comparison ignores time values and evaluates dates
 * at day precision only.
 *
 * @param date Date to compare.
 * @returns True if the date is in the future.
 */
export function isFutureDate(date: Date): boolean {
  const today = new Date();

  today.setHours(0, 0, 0, 0);

  const selected = new Date(date);
  selected.setHours(0, 0, 0, 0);

  return selected > today;
}
