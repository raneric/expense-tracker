/**
 * Rejects if `promise` hasn't settled within `timeoutMs`. The timer is
 * cleared as soon as the promise settles, so finished requests don't leave
 * timers running.
 */
export function withTimeout<T>(
  promise: Promise<T>,
  timeoutMs: number
): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined;

  const timeout = new Promise<never>((_, reject) => {
    timer = setTimeout(
      () =>
        reject(
          new Error(`Timeout error, request can't exceed ${timeoutMs / 1000}s`)
        ),
      timeoutMs
    );
  });

  return Promise.race([promise, timeout]).finally(() => clearTimeout(timer));
}

/**
 * Waits for a Firestore write to be confirmed by the server, but no longer
 * than `timeoutMs`.
 *
 * With the offline cache enabled, Firestore saves a write on the device as
 * soon as it is made and syncs it when the connection allows. Its promise
 * only settles once the server confirms, which never happens while offline.
 * So after the timeout the write is treated as done: it is already applied
 * locally (reads show it) and will be sent when the device is back online.
 *
 * Errors the server returns before the timeout (for example a permission
 * error) are still thrown. A failure after the timeout is logged.
 */
export function withWriteTimeout(
  write: Promise<unknown>,
  timeoutMs: number
): Promise<void> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  let timedOut = false;

  const queued = new Promise<void>((resolve) => {
    timer = setTimeout(() => {
      timedOut = true;
      resolve();
    }, timeoutMs);
  });

  write.catch((error: unknown) => {
    if (timedOut) {
      console.error('A saved change could not be synced:', error);
    }
  });

  return Promise.race([write.then(() => undefined), queued]).finally(() =>
    clearTimeout(timer)
  );
}
