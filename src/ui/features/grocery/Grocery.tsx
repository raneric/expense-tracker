import { AddShoppingCart, ShoppingCart } from '@mui/icons-material';
import { Alert, Box, Button, Skeleton, Stack } from '@mui/material';
import { useState } from 'react';
import useGroceryList from '../../../hooks/useGroceryList';
import { useResponsive } from '../../../hooks/useResponsive';
import type { GroceryItem, GroceryPurchase } from '../../../type/AppType';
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
 * the list and the cart side by side, smaller screens put the cart on top.
 */
export default function Grocery() {
  const { isDesktop } = useResponsive();
  const {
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
  } = useGroceryList();

  const [itemToPrice, setItemToPrice] = useState<GroceryItem | null>(null);
  const [isAddToCartOpen, setIsAddToCartOpen] = useState(false);
  const [isFinishOpen, setIsFinishOpen] = useState(false);

  const toBuy = items.filter((item) => !item.isChecked);
  const inCart = items.filter((item) => item.isChecked);
  const isCartEmpty = inCart.length === 0;

  const handlePurchase = (purchase: GroceryPurchase) => {
    if (itemToPrice) checkItem(itemToPrice, purchase);
    setItemToPrice(null);
  };

  const handleAddToCart = (purchase: GroceryPurchase, name: string) => {
    addToCart(name, purchase);
    setIsAddToCartOpen(false);
  };

  const handleFinish = async (location: string) => {
    if (await finish(inCart, location)) setIsFinishOpen(false);
  };

  const toBuyCard = (
    <GroceryItems
      title="To buy"
      items={toBuy}
      emptyText="Nothing left to buy."
      onToggle={setItemToPrice}
      onRemove={removeItem}
      header={
        <Box sx={{ my: 1.5 }}>
          <AddItemForm
            suggestions={reasons}
            onAdd={addItem}
          />
        </Box>
      }
    />
  );

  const cartCard = (
    <GroceryItems
      title="In the cart"
      items={inCart}
      emptyText="Check an item to add it here with its price."
      onToggle={uncheckItem}
      onEdit={setItemToPrice}
      action={
        <Button
          size="small"
          variant="outlined"
          startIcon={<AddShoppingCart />}
          onClick={() => setIsAddToCartOpen(true)}
          // The primary color is too light for text on white
          sx={{ color: 'text.primary', whiteSpace: 'nowrap' }}
        >
          Add to cart
        </Button>
      }
      footer={
        // An empty cart stays small on phones, where it sits above the list
        (isDesktop || !isCartEmpty) && (
          <CartSummary
            total={getItemsTotal(inCart)}
            isEmpty={isCartEmpty}
            onFinish={() => setIsFinishOpen(true)}
          />
        )
      }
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
              {isDesktop ? (
                <>
                  {toBuyCard}
                  {cartCard}
                </>
              ) : (
                <>
                  {cartCard}
                  {toBuyCard}
                </>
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

      {isAddToCartOpen && (
        <PurchaseDialog
          suggestions={reasons}
          onClose={() => setIsAddToCartOpen(false)}
          onSubmit={handleAddToCart}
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
