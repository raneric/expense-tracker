import { ShoppingCart } from '@mui/icons-material';
import { Alert, Button, Skeleton, Stack } from '@mui/material';
import { useState } from 'react';
import useGroceryList from '../../../hooks/useGroceryList';
import type { GroceryItem, GroceryPurchase } from '../../../type/AppType';
import { toLocalMgCurrency } from '../../../utils/formatterUtilities';
import { getItemsTotal } from '../../../utils/groceryUtilities';
import {
  SectionTitle,
  Title,
  TitleHelperInfo,
} from '../shared/SectionTitle/SectionTitle';
import AddItemForm from './components/AddItemForm';
import FinishDialog from './components/Dialog/FinishDialog';
import PurchaseDialog from './components/Dialog/PurchaseDialog';
import GroceryItems from './components/List/GroceryItems';

/**
 * Grocery list page: items to buy, checked off with a quantity and a unit
 * price, then turned into one withdrawal at the end of the trip.
 */
export default function Grocery() {
  const {
    items,
    isLoading,
    errorMessage,
    reasons,
    addItem,
    checkItem,
    uncheckItem,
    removeItem,
    finish,
    finishInProgress,
  } = useGroceryList();

  const [itemToPrice, setItemToPrice] = useState<GroceryItem | null>(null);
  const [isFinishOpen, setIsFinishOpen] = useState(false);

  const toBuy = items.filter((item) => !item.isChecked);
  const inCart = items.filter((item) => item.isChecked);

  const handlePurchase = (purchase: GroceryPurchase) => {
    if (itemToPrice) checkItem(itemToPrice, purchase);
    setItemToPrice(null);
  };

  const handleFinish = async (location: string) => {
    if (await finish(inCart, location)) setIsFinishOpen(false);
  };

  return (
    <Stack spacing={2}>
      <title>Grocery list · Expense Tracker</title>
      <SectionTitle>
        <Title
          displayText="Grocery list"
          icon={<ShoppingCart />}
        />
        <TitleHelperInfo displayText="Check items as you buy them, then finish to create the withdrawal" />
      </SectionTitle>

      {errorMessage ? (
        <Alert severity="error">
          Couldn't load the grocery list: {errorMessage}
        </Alert>
      ) : (
        <>
          <AddItemForm
            suggestions={reasons}
            onAdd={addItem}
          />

          {isLoading ? (
            <Skeleton
              variant="rounded"
              height={160}
              aria-label="Loading grocery list"
            />
          ) : (
            <>
              <GroceryItems
                title="To buy"
                items={toBuy}
                emptyText="Nothing left to buy."
                onToggle={setItemToPrice}
                onRemove={removeItem}
              />
              <GroceryItems
                title="In the cart"
                items={inCart}
                emptyText="Check an item to add it here with its price."
                onToggle={uncheckItem}
                onEdit={setItemToPrice}
              />
              <Button
                variant="contained"
                size="large"
                disabled={inCart.length === 0}
                onClick={() => setIsFinishOpen(true)}
              >
                {inCart.length === 0
                  ? 'Finish'
                  : `Finish · ${toLocalMgCurrency(getItemsTotal(inCart))}`}
              </Button>
            </>
          )}
        </>
      )}

      {itemToPrice && (
        <PurchaseDialog
          key={itemToPrice.id}
          item={itemToPrice}
          onClose={() => setItemToPrice(null)}
          onSubmit={handlePurchase}
        />
      )}

      {isFinishOpen && (
        <FinishDialog
          items={inCart}
          inProgress={finishInProgress}
          onClose={() => setIsFinishOpen(false)}
          onSubmit={handleFinish}
        />
      )}
    </Stack>
  );
}
