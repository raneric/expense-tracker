import { act, renderHook } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { useGasEventSubmit } from '../../hooks/useGasEventSubmit';
import type { GasEvent } from '../../type/AppType';

const { commitTransition, show, userState } = vi.hoisted(() => ({
  commitTransition: vi.fn(),
  show: vi.fn(),
  userState: {
    user: { id: 'user-1', email: 'user@example.com' } as {
      id: string;
      email: string;
    } | null,
  },
}));

vi.mock('../../contexts/auth/UserContext', () => ({
  useUserContext: () => ({ state: userState }),
}));

vi.mock('../../contexts/snackbar/SnackbarContext', () => ({
  useSnackbarContext: () => ({ show }),
}));

vi.mock('../../repositories/RepositoryRegistry', () => ({
  RepositoryRegistry: {
    get: vi.fn(() => ({ commitTransition })),
  },
}));

const previous: GasEvent = {
  id: 'prev',
  ownerId: 'user-1',
  startDate: new Date(2026, 9, 1),
  endDate: new Date(2026, 10, 1),
  type: 'previous',
  totalDays: 31,
  price: 50000,
};

const current: GasEvent = {
  id: 'curr',
  ownerId: 'user-1',
  startDate: new Date(2026, 10, 1),
  endDate: null,
  type: 'current',
  totalDays: 0,
  price: 52000,
};

describe('useGasEventSubmit', () => {
  beforeEach(() => {
    commitTransition.mockReset();
    commitTransition.mockResolvedValue(undefined);
    show.mockReset();
    userState.user = { id: 'user-1', email: 'user@example.com' };
  });

  it('commits the whole bottle transition in one batch', async () => {
    const { result } = renderHook(() => useGasEventSubmit());
    const newDate = new Date(2026, 11, 6);

    let ok = false;
    await act(async () => {
      ok = await result.current({ date: newDate, price: 55000 }, [
        previous,
        current,
      ]);
    });

    expect(ok).toBe(true);
    expect(commitTransition).toHaveBeenCalledTimes(1);

    const [creates, updates] = commitTransition.mock.calls[0];
    expect(creates).toEqual([
      expect.objectContaining({
        type: 'current',
        startDate: newDate,
        ownerId: 'user-1',
        price: 55000,
      }),
    ]);
    expect(updates).toEqual([
      expect.objectContaining({ id: 'prev', type: 'done' }),
      expect.objectContaining({
        id: 'curr',
        type: 'previous',
        endDate: newDate,
        totalDays: 35,
      }),
    ]);
    expect(show).toHaveBeenCalledWith(
      'Gas event created successfully',
      'success'
    );
  });

  it('reports failure when the batch fails', async () => {
    commitTransition.mockRejectedValue(new Error('network down'));
    const { result } = renderHook(() => useGasEventSubmit());

    let ok = true;
    await act(async () => {
      ok = await result.current({ date: new Date(), price: 1 }, [current]);
    });

    expect(ok).toBe(false);
    expect(show).toHaveBeenCalledWith('network down', 'error');
  });

  it('writes nothing when no user is signed in', async () => {
    userState.user = null;
    const { result } = renderHook(() => useGasEventSubmit());

    let ok = true;
    await act(async () => {
      ok = await result.current({ date: new Date(), price: 1 }, [current]);
    });

    expect(ok).toBe(false);
    expect(commitTransition).not.toHaveBeenCalled();
  });
});
