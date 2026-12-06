import { describe, expect, it } from 'vitest';

import { withdrawalReducer } from '../../contexts/withdrawalsRetrieval/withdrawalReducer';
import type { WithdrawalRetrievalState } from '../../type/StateContextType';
import { getDefaultDateFilterRange } from '../../utils/dataGeneratorUtilities';

const baseState: WithdrawalRetrievalState = {
  data: [],
  reasons: ['Food', 'Rent'],
  isLoading: false,
  filter: getDefaultDateFilterRange(),
};

describe('withdrawalReducer MERGE_REASONS', () => {
  it('adds new reasons and keeps the list sorted and unique', () => {
    const next = withdrawalReducer(baseState, {
      type: 'MERGE_REASONS',
      payload: ['Gas', 'Food'],
    });

    expect(next.reasons).toEqual(['Food', 'Gas', 'Rent']);
  });

  it('returns the same state when nothing is new', () => {
    const next = withdrawalReducer(baseState, {
      type: 'MERGE_REASONS',
      payload: ['Rent'],
    });

    expect(next).toBe(baseState);
  });
});
