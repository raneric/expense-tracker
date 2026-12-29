import { where } from 'firebase/firestore';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useUserContext } from '../contexts/auth/UserContext';
import { useSnackbarContext } from '../contexts/snackbar/SnackbarContext';
import { useWithdrawalContext } from '../contexts/withdrawalsRetrieval/WithdrawalContext';
import type GroceryRepository from '../repositories/grocery/GroceryRepository';
import { RepositoryRegistry } from '../repositories/RepositoryRegistry';
import type { GroceryItem, GroceryPurchase } from '../type/AppType';
import { REPOSITORY_LIST } from '../utils/Const';
import { getErrorMessage } from '../utils/errorFunctions';
import {
  buildGroceryWithdrawal,
  normalizeItemName,
} from '../utils/groceryUtilities';

/**
 * Grocery list of the current user, kept live, with the actions on it.
 *
 * The list comes from a Firestore listener, which reflects changes made on
 * this device right away. Adding, checking and removing items therefore don't
 * wait for the server, so the page stays quick on a weak connection. If the
 * server refuses a change, the listener restores the item and an error shows.
 */
export default function useGroceryList() {
  const [items, setItems] = useState<GroceryItem[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');
  const [finishInProgress, setFinishInProgress] = useState(false);

  const { state: userState } = useUserContext();
  const { show } = useSnackbarContext();
  const {
    state: withdrawalState,
    load: loadWithdrawals,
    rememberReasons,
  } = useWithdrawalContext();

  const user = userState.user;
  const userId = user?.id;
  const reasons = withdrawalState.reasons;

  const groceryRepository = useMemo(
    () => RepositoryRegistry.get(REPOSITORY_LIST.Grocery) as GroceryRepository,
    []
  );

  useEffect(() => {
    if (!userId) return;

    return groceryRepository.subscribe(
      // Sorted here and not in the query, which would need a Firestore index
      [where('ownerId', '==', userId)],
      (data) => {
        setItems(
          data.toSorted((a, b) => a.createdAt.getTime() - b.createdAt.getTime())
        );
        setErrorMessage('');
        setIsLoading(false);
      },
      (error) => {
        setErrorMessage(getErrorMessage(error));
        setIsLoading(false);
      }
    );
  }, [groceryRepository, userId]);

  const reportFailure = useCallback(
    (write: Promise<void>) => {
      write.catch((error: unknown) => show(getErrorMessage(error), 'error'));
    },
    [show]
  );

  const findItemToBuy = useCallback(
    (name: string) =>
      items.find(
        (item) =>
          !item.isChecked && item.name.toLowerCase() === name.toLowerCase()
      ),
    [items]
  );

  /** Adds an item to buy. Returns false when there was nothing to add. */
  const addItem = useCallback(
    (typedName: string): boolean => {
      const name = normalizeItemName(typedName, reasons);
      if (!name || !userId) return false;

      if (findItemToBuy(name)) {
        show(`${name} is already on the list`, 'info');
        return false;
      }

      reportFailure(
        groceryRepository.createOne({
          ownerId: userId,
          name,
          isChecked: false,
          quantity: 1,
          unitPrice: 0,
          createdAt: new Date(),
        })
      );
      return true;
    },
    [findItemToBuy, groceryRepository, reasons, reportFailure, show, userId]
  );

  const checkItem = useCallback(
    (item: GroceryItem, purchase: GroceryPurchase) =>
      reportFailure(
        groceryRepository.updateOne({ ...item, ...purchase, isChecked: true })
      ),
    [groceryRepository, reportFailure]
  );

  /**
   * Adds something bought that wasn't planned straight to the cart. If it was
   * on the list after all, that item is checked, so it isn't left to buy.
   */
  const addToCart = useCallback(
    (typedName: string, purchase: GroceryPurchase) => {
      const name = normalizeItemName(typedName, reasons);
      if (!name || !userId) return;

      const listedItem = findItemToBuy(name);
      if (listedItem) {
        checkItem(listedItem, purchase);
        return;
      }

      reportFailure(
        groceryRepository.createOne({
          ownerId: userId,
          name,
          isChecked: true,
          ...purchase,
          createdAt: new Date(),
        })
      );
    },
    [
      checkItem,
      findItemToBuy,
      groceryRepository,
      reasons,
      reportFailure,
      userId,
    ]
  );

  /** Puts an item back. Its quantity and price stay for the next check. */
  const uncheckItem = useCallback(
    (item: GroceryItem) =>
      reportFailure(groceryRepository.updateOne({ ...item, isChecked: false })),
    [groceryRepository, reportFailure]
  );

  const removeItem = useCallback(
    (item: GroceryItem) =>
      reportFailure(groceryRepository.deleteByUnique(item.id!)),
    [groceryRepository, reportFailure]
  );

  /** Turns the bought items into one withdrawal dated now. */
  const finish = useCallback(
    async (boughtItems: GroceryItem[], location: string): Promise<boolean> => {
      if (!user) {
        show('User not authenticated', 'error');
        return false;
      }
      if (boughtItems.length === 0) return false;

      setFinishInProgress(true);
      try {
        const withdrawal = buildGroceryWithdrawal(
          boughtItems,
          user,
          location,
          new Date()
        );
        await groceryRepository.checkout(withdrawal, boughtItems);
        rememberReasons(withdrawal.reasons);
        show('Withdrawal created', 'success');
        void loadWithdrawals();
        setFinishInProgress(false);
        return true;
      } catch (error: unknown) {
        show(getErrorMessage(error), 'error');
        setFinishInProgress(false);
        return false;
      }
    },
    [groceryRepository, loadWithdrawals, rememberReasons, show, user]
  );

  return {
    items,
    isLoading,
    errorMessage,
    reasons,
    addItem,
    addToCart,
    checkItem,
    uncheckItem,
    removeItem,
    finish,
    finishInProgress,
  };
}
