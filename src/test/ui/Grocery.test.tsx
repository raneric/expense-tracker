import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { GroceryItem } from '../../type/AppType';
import Grocery from '../../ui/features/grocery/Grocery';

const mocks = vi.hoisted(() => ({
  repository: {
    subscribe: vi.fn(),
    createOne: vi.fn(),
    updateOne: vi.fn(),
    deleteByUnique: vi.fn(),
    checkout: vi.fn(),
  },
  unsubscribe: vi.fn(),
  show: vi.fn(),
  load: vi.fn(),
  rememberReasons: vi.fn(),
  user: { id: 'user-1', email: 'user@example.com' },
  reasons: ['Milk'],
  isDesktop: false,
}));

vi.mock('firebase/firestore', () => ({ where: vi.fn() }));
vi.mock('../../contexts/auth/UserContext', () => ({
  useUserContext: () => ({ state: { user: mocks.user } }),
}));
vi.mock('../../contexts/snackbar/SnackbarContext', () => ({
  useSnackbarContext: () => ({ show: mocks.show }),
}));
vi.mock('../../contexts/withdrawalsRetrieval/WithdrawalContext', () => ({
  useWithdrawalContext: () => ({
    state: { reasons: mocks.reasons },
    load: mocks.load,
    rememberReasons: mocks.rememberReasons,
  }),
}));
vi.mock('../../hooks/useResponsive', () => ({
  useResponsive: () => ({ isDesktop: mocks.isDesktop }),
}));
vi.mock('../../repositories/RepositoryRegistry', () => ({
  RepositoryRegistry: { get: () => mocks.repository },
}));

const makeItem = (overrides: Partial<GroceryItem>): GroceryItem => ({
  id: 'milk',
  ownerId: 'user-1',
  name: 'Milk',
  isChecked: false,
  quantity: 1,
  unitPrice: 0,
  createdAt: new Date('2026-12-27'),
  ...overrides,
});

const milk = makeItem({});
const rice = makeItem({
  id: 'rice',
  name: 'Rice',
  isChecked: true,
  quantity: 2,
  unitPrice: 6000,
});

const renderWith = (items: GroceryItem[]) => {
  mocks.repository.subscribe.mockImplementation((_, onData) => {
    onData(items);
    return mocks.unsubscribe;
  });
  return render(<Grocery />);
};

describe('Grocery', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    mocks.isDesktop = false;
    mocks.repository.createOne.mockResolvedValue(undefined);
    mocks.repository.updateOne.mockResolvedValue(undefined);
    mocks.repository.deleteByUnique.mockResolvedValue(undefined);
    mocks.repository.checkout.mockResolvedValue(undefined);
  });

  it('adds a typed item with Enter and clears the field', async () => {
    const user = userEvent.setup();
    renderWith([]);
    const field = screen.getByLabelText('Add an item');

    await user.type(field, 'Eggs{Enter}');

    expect(mocks.repository.createOne).toHaveBeenCalledTimes(1);
    expect(mocks.repository.createOne).toHaveBeenCalledWith(
      expect.objectContaining({
        ownerId: 'user-1',
        name: 'Eggs',
        isChecked: false,
      })
    );
    expect(field).toHaveValue('');
  });

  it('does not add an item that is already on the list', async () => {
    const user = userEvent.setup();
    renderWith([milk]);

    await user.type(screen.getByLabelText('Add an item'), 'milk{Enter}');

    expect(mocks.repository.createOne).not.toHaveBeenCalled();
    expect(mocks.show).toHaveBeenCalledWith(
      'Milk is already on the list',
      'info'
    );
  });

  it('asks for quantity and unit price before checking an item', async () => {
    const user = userEvent.setup();
    renderWith([milk]);

    await user.click(screen.getByRole('checkbox', { name: /milk/i }));
    expect(mocks.repository.updateOne).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Save' })).toBeDisabled();

    await user.clear(screen.getByLabelText('Quantity'));
    await user.type(screen.getByLabelText('Quantity'), '3');
    await user.type(screen.getByLabelText('Unit price'), '1500');
    expect(screen.getByText(/Total: 4\s500 Ar/)).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(mocks.repository.updateOne).toHaveBeenCalledWith({
      ...milk,
      isChecked: true,
      quantity: 3,
      unitPrice: 1500,
    });
  });

  it('adds an unplanned item straight to the cart', async () => {
    const user = userEvent.setup();
    renderWith([milk]);

    await user.click(screen.getByRole('button', { name: 'Add to cart' }));
    const dialog = screen.getByRole('dialog');
    await user.type(within(dialog).getByLabelText('Unit price'), '900');
    expect(within(dialog).getByRole('button', { name: 'Save' })).toBeDisabled();
    await user.type(within(dialog).getByLabelText('Item'), 'Bread');
    await user.click(within(dialog).getByRole('button', { name: 'Save' }));

    expect(mocks.repository.createOne).toHaveBeenCalledWith(
      expect.objectContaining({
        name: 'Bread',
        isChecked: true,
        quantity: 1,
        unitPrice: 900,
      })
    );
  });

  it('checks the listed item when it is added to the cart by name', async () => {
    const user = userEvent.setup();
    renderWith([milk]);

    await user.click(screen.getByRole('button', { name: 'Add to cart' }));
    const dialog = screen.getByRole('dialog');
    await user.type(within(dialog).getByLabelText('Item'), 'milk');
    await user.type(within(dialog).getByLabelText('Unit price'), '1500');
    await user.click(within(dialog).getByRole('button', { name: 'Save' }));

    expect(mocks.repository.createOne).not.toHaveBeenCalled();
    expect(mocks.repository.updateOne).toHaveBeenCalledWith({
      ...milk,
      isChecked: true,
      unitPrice: 1500,
    });
  });

  it('unchecks and removes items', async () => {
    const user = userEvent.setup();
    renderWith([milk, rice]);

    await user.click(screen.getByRole('checkbox', { name: /rice/i }));
    expect(mocks.repository.updateOne).toHaveBeenCalledWith({
      ...rice,
      isChecked: false,
    });

    await user.click(screen.getByRole('button', { name: 'Remove Milk' }));
    expect(mocks.repository.deleteByUnique).toHaveBeenCalledWith('milk');
  });

  it('creates the withdrawal from the checked items only', async () => {
    const user = userEvent.setup();
    renderWith([milk, rice]);

    await user.click(screen.getByRole('button', { name: /finish/i }));
    const dialog = screen.getByRole('dialog');
    expect(within(dialog).queryByText('Milk')).not.toBeInTheDocument();
    await user.type(within(dialog).getByLabelText(/store/i), 'Market');
    await user.click(
      within(dialog).getByRole('button', { name: 'Create withdrawal' })
    );

    expect(mocks.repository.checkout).toHaveBeenCalledWith(
      expect.objectContaining({
        reasons: ['Rice'],
        details: [{ reason: 'Rice', price: 12000 }],
        amount: 12000,
        location: 'Market',
      }),
      [rice]
    );
    expect(mocks.load).toHaveBeenCalledTimes(1);
    await waitFor(() =>
      expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    );
  });

  it('keeps the summary open when saving fails', async () => {
    const user = userEvent.setup();
    mocks.repository.checkout.mockRejectedValue(new Error('No access'));
    renderWith([rice]);

    await user.click(screen.getByRole('button', { name: /finish/i }));
    await user.click(screen.getByRole('button', { name: 'Create withdrawal' }));

    expect(mocks.show).toHaveBeenCalledWith(
      expect.stringContaining('No access'),
      'error'
    );
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    expect(mocks.load).not.toHaveBeenCalled();
  });

  it('shows the cart above the list on phones, with Finish once it has items', () => {
    const { unmount } = renderWith([milk, rice]);
    expect(
      screen
        .getAllByRole('region')
        .map((region) => region.getAttribute('aria-label'))
    ).toEqual(['In the cart', 'To buy']);
    expect(screen.getByRole('button', { name: 'Finish' })).toBeEnabled();
    unmount();

    renderWith([milk]);
    expect(
      screen.queryByRole('button', { name: 'Finish' })
    ).not.toBeInTheDocument();
  });

  it('disables Finish on desktop while nothing is checked', () => {
    mocks.isDesktop = true;
    renderWith([milk]);
    expect(screen.getByRole('button', { name: 'Finish' })).toBeDisabled();
  });

  it('puts the add form and the total inside the two desktop columns', async () => {
    const user = userEvent.setup();
    mocks.isDesktop = true;
    renderWith([milk, rice]);

    const toBuy = screen.getByRole('region', { name: 'To buy' });
    const cart = screen.getByRole('region', { name: 'In the cart' });

    await user.type(within(toBuy).getByLabelText('Add an item'), 'Eggs{Enter}');
    expect(mocks.repository.createOne).toHaveBeenCalledTimes(1);

    const summary = within(cart).getByText('Total').parentElement;
    expect(summary).toHaveTextContent(/12\s000 Ar/);
    await user.click(within(cart).getByRole('button', { name: 'Finish' }));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });

  it('shows why the list could not load, and stops listening on leave', () => {
    let fail: (error: unknown) => void = () => {};
    mocks.repository.subscribe.mockImplementation((_, __, onError) => {
      fail = onError;
      return mocks.unsubscribe;
    });
    const { unmount } = render(<Grocery />);
    act(() => fail(new Error('Missing permissions')));

    expect(screen.getByRole('alert')).toHaveTextContent('Missing permissions');
    unmount();
    expect(mocks.unsubscribe).toHaveBeenCalledTimes(1);
  });
});
