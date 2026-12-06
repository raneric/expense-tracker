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
