import { FirebaseError } from 'firebase/app';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { AuthError } from '../../services/Auth/AuthError';
import { getErrorMessage } from '../../utils/errorFunctions';
import { withTimeout, withWriteTimeout } from '../../utils/networking';

describe('getErrorMessage', () => {
  it('maps wrong credentials to a plain message', () => {
    const error = new FirebaseError(
      'auth/invalid-credential',
      'Firebase: Error (auth/invalid-credential).'
    );
    expect(getErrorMessage(error)).toBe('Incorrect email or password.');
  });

  it('maps rate limiting and network errors', () => {
    expect(
      getErrorMessage(new FirebaseError('auth/too-many-requests', 'x'))
    ).toMatch(/Too many attempts/);
    expect(
      getErrorMessage(new FirebaseError('auth/network-request-failed', 'x'))
    ).toMatch(/Check your connection/);
  });

  it('maps Firestore permission errors', () => {
    expect(getErrorMessage(new FirebaseError('permission-denied', 'x'))).toBe(
      "You don't have permission to do that."
    );
  });

  it('keeps the code of AuthErrors re-thrown by the auth provider', () => {
    const error = new AuthError(
      'Firebase: Error (auth/wrong-password).',
      'auth/wrong-password'
    );
    expect(getErrorMessage(error)).toBe('Incorrect email or password.');
  });

  it('hides raw Firebase wording for unknown codes but keeps the code', () => {
    const error = new FirebaseError(
      'auth/something-new',
      'Firebase: Error (auth/something-new).'
    );
    expect(getErrorMessage(error)).toBe(
      'Something went wrong (auth/something-new). Please try again.'
    );
  });

  it('passes through app errors and strings', () => {
    expect(getErrorMessage(new Error('Email is required'))).toBe(
      'Email is required'
    );
    expect(getErrorMessage('plain text')).toBe('plain text');
    expect(getErrorMessage(42)).toBe('An unexpected error occurred');
  });
});

describe('withTimeout', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('resolves with the value and clears its timer', async () => {
    vi.useFakeTimers();
    await expect(withTimeout(Promise.resolve('ok'), 5000)).resolves.toBe('ok');
    expect(vi.getTimerCount()).toBe(0);
  });

  it('clears its timer when the promise rejects', async () => {
    vi.useFakeTimers();
    await expect(
      withTimeout(Promise.reject(new Error('boom')), 5000)
    ).rejects.toThrow('boom');
    expect(vi.getTimerCount()).toBe(0);
  });

  it('rejects after the timeout', async () => {
    vi.useFakeTimers();
    const pending = withTimeout(new Promise(() => {}), 5000);
    const assertion = expect(pending).rejects.toThrow(/can't exceed 5s/);
    await vi.advanceTimersByTimeAsync(5000);
    await assertion;
  });
});

describe('withWriteTimeout', () => {
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('resolves when the server confirms in time', async () => {
    vi.useFakeTimers();
    await expect(
      withWriteTimeout(Promise.resolve('id'), 5000)
    ).resolves.toBeUndefined();
    expect(vi.getTimerCount()).toBe(0);
  });

  it('throws server errors that arrive before the timeout', async () => {
    vi.useFakeTimers();
    await expect(
      withWriteTimeout(Promise.reject(new Error('permission-denied')), 5000)
    ).rejects.toThrow('permission-denied');
  });

  it('treats a write still pending after the timeout as queued offline', async () => {
    vi.useFakeTimers();
    let done = false;
    const pending = withWriteTimeout(new Promise(() => {}), 5000).then(() => {
      done = true;
    });

    await vi.advanceTimersByTimeAsync(4999);
    expect(done).toBe(false);
    await vi.advanceTimersByTimeAsync(1);
    await pending;
    expect(done).toBe(true);
  });

  it('logs a sync failure that happens after the timeout', async () => {
    vi.useFakeTimers();
    const consoleError = vi
      .spyOn(console, 'error')
      .mockImplementation(() => {});
    let reject: (error: Error) => void = () => {};
    const write = new Promise((_, r) => {
      reject = r;
    });

    const result = withWriteTimeout(write, 5000);
    await vi.advanceTimersByTimeAsync(5000);
    await result;

    reject(new Error('rejected by server'));
    await Promise.resolve();
    await Promise.resolve();

    expect(consoleError).toHaveBeenCalled();
  });
});
