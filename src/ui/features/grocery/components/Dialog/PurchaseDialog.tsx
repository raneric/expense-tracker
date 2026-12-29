import {
  Box,
  Button,
  Dialog,
  DialogContent,
  InputAdornment,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import type { GroceryItem, GroceryPurchase } from '../../../../../type/AppType';
import { toLocalMgCurrency } from '../../../../../utils/formatterUtilities';
import { getLineTotal } from '../../../../../utils/groceryUtilities';
import DialogHeader from '../../../shared/Dialog/DialogHeader';

interface PurchaseDialogProps {
  item: GroceryItem;
  onClose: () => void;
  onSubmit: (purchase: GroceryPurchase) => void;
}

/**
 * Asks how many of an item were bought and at what unit price. Mount it with
 * the item's id as `key` so each item starts from its own values.
 */
export default function PurchaseDialog({
  item,
  onClose,
  onSubmit,
}: PurchaseDialogProps) {
  // Kept as text so a field can be empty while typing
  const [quantity, setQuantity] = useState(String(item.quantity));
  const [unitPrice, setUnitPrice] = useState(
    item.unitPrice > 0 ? String(item.unitPrice) : ''
  );

  const purchase = {
    quantity: Number(quantity),
    unitPrice: Number(unitPrice),
  };
  const isValid = purchase.quantity > 0 && purchase.unitPrice > 0;

  const handleSubmit = (e: React.SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (isValid) onSubmit(purchase);
  };

  return (
    <Dialog
      open
      onClose={onClose}
      maxWidth="xs"
      fullWidth
      aria-labelledby="purchase-dialog-title"
    >
      <DialogHeader>
        <span id="purchase-dialog-title">{item.name}</span>
      </DialogHeader>
      <DialogContent>
        <Box
          component="form"
          noValidate
          onSubmit={handleSubmit}
        >
          <Stack
            direction="row"
            spacing={2}
            sx={{ mt: 2 }}
          >
            <TextField
              label="Quantity"
              type="number"
              value={quantity}
              onChange={(e) => setQuantity(e.target.value)}
              error={quantity !== '' && !(purchase.quantity > 0)}
              sx={{ width: 100, flexShrink: 0 }}
              slotProps={{
                htmlInput: { min: 0, step: 'any', inputMode: 'decimal' },
              }}
            />
            <TextField
              label="Unit price"
              type="number"
              value={unitPrice}
              onChange={(e) => setUnitPrice(e.target.value)}
              error={unitPrice !== '' && !(purchase.unitPrice > 0)}
              autoFocus
              fullWidth
              slotProps={{
                htmlInput: { min: 0, step: 'any', inputMode: 'decimal' },
                input: {
                  endAdornment: (
                    <InputAdornment position="end">Ar</InputAdornment>
                  ),
                },
              }}
            />
          </Stack>

          <Typography
            sx={{ mt: 2, fontWeight: 700 }}
            aria-live="polite"
          >
            Total: {toLocalMgCurrency(isValid ? getLineTotal(purchase) : 0)}
          </Typography>

          <Stack
            direction="row"
            spacing={2}
            sx={{ mt: 3 }}
          >
            <Button
              onClick={onClose}
              fullWidth
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="contained"
              disabled={!isValid}
              fullWidth
            >
              Save
            </Button>
          </Stack>
        </Box>
      </DialogContent>
    </Dialog>
  );
}
