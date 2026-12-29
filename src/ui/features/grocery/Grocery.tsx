import { ShoppingCart } from '@mui/icons-material';
import { Alert, Box, Button, Skeleton, Stack } from '@mui/material';
import { useState } from 'react';
import useGroceryList from '../../../hooks/useGroceryList';
import { useResponsive } from '../../../hooks/useResponsive';
import type { GroceryItem, GroceryPurchase } from '../../../type/AppType';
import { toLocalMgCurrency } from '../../../utils/formatterUtilities';
import { getItemsTotal } from '../../../utils/groceryUtilities';
import {
  SectionTitle,
  Title,
  TitleHelperInfo,
} from '../shared/SectionTitle/SectionTitle';
import AddItemForm from './components/AddItemForm';
import CartSummary from './components/CartSummary';
import FinishDialog from './components/Dialog/FinishDialog';
import PurchaseDialog from './components/Dialog/PurchaseDialog';
import GroceryItems from './components/List/GroceryItems';

/**
 * Grocery list page: items to buy, checked off with a quantity and a unit
 * price, then turned into one withdrawal at the end of the trip. Desktop shows
 * the list and the cart side by side, smaller screens stack them.
 */
export default function Grocery() {
  const { isDesktop } = useResponsive();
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
  const cartTotal = getItemsTotal(inCart);
  const isCartEmpty = inCart.length === 0;

  const openFinish = () => setIsFinishOpen(true);

  const handlePurchase = (purchase: GroceryPurchase) => {
    if (itemToPrice) checkItem(itemToPrice, purchase);
    setItemToPrice(null);
  };

  const handleFinish = async (location: string) => {
    if (await finish(inCart, location)) setIsFinishOpen(false);
  };

  const addItemForm = (
    <AddItemForm
      suggestions={reasons}
      onAdd={addItem}
    />
  );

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
          {!isDesktop && addItemForm}

          {isLoading ? (
            <Skeleton
              variant="rounded"
              height={160}
              aria-label="Loading grocery list"
            />
          ) : (
            <Box
              sx={{
                display: 'grid',
                gap: isDesktop ? 3 : 2,
                gridTemplateColumns: isDesktop
                  ? 'repeat(2, minmax(0, 1fr))'
                  : 'minmax(0, 1fr)',
                alignItems: 'start',
                width: '100%',
                // Keeps names and prices close together on very wide screens
                maxWidth: isDesktop ? 1280 : undefined,
                alignSelf: 'center',
              }}
            >
              <GroceryItems
                title="To buy"
                items={toBuy}
                emptyText="Nothing left to buy."
                onToggle={setItemToPrice}
                onRemove={removeItem}
                header={isDesktop && <Box sx={{ mb: 1.5 }}>{addItemForm}</Box>}
              />
              <GroceryItems
                title="In the cart"
                items={inCart}
                emptyText="Check an item to add it here with its price."
                onToggle={uncheckItem}
                onEdit={setItemToPrice}
                footer={
                  isDesktop && (
                    <CartSummary
                      total={cartTotal}
                      isEmpty={isCartEmpty}
                      onFinish={openFinish}
                    />
                  )
                }
              />
              {!isDesktop && (
                <Button
                  variant="contained"
                  size="large"
                  disabled={isCartEmpty}
                  onClick={openFinish}
                >
                  {isCartEmpty
                    ? 'Finish'
                    : `Finish · ${toLocalMgCurrency(cartTotal)}`}
                </Button>
              )}
            </Box>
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
