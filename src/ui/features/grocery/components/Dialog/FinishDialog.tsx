import {
  Box,
  Button,
  Dialog,
  DialogContent,
  Divider,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import type { GroceryItem } from '../../../../../type/AppType';
import { toLocalMgCurrency } from '../../../../../utils/formatterUtilities';
import {
  formatPurchase,
  getItemsTotal,
  getLineTotal,
} from '../../../../../utils/groceryUtilities';
import DialogHeader from '../../../shared/Dialog/DialogHeader';

interface FinishDialogProps {
  items: GroceryItem[];
  inProgress: boolean;
  onClose: () => void;
  onSubmit: (location: string) => void;
}

/** Summary of the bought items, shown before they become a withdrawal. */
export default function FinishDialog({
  items,
  inProgress,
  onClose,
  onSubmit,
}: FinishDialogProps) {
  const [location, setLocation] = useState('');

  const handleSubmit = (e: React.SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!inProgress) onSubmit(location);
  };

  return (
    <Dialog
      open
      onClose={inProgress ? undefined : onClose}
      maxWidth="xs"
      fullWidth
      aria-labelledby="finish-dialog-title"
    >
      <DialogHeader>
        <span id="finish-dialog-title">Finish shopping</span>
      </DialogHeader>
      <DialogContent>
        <Box
          component="form"
          onSubmit={handleSubmit}
        >
          <TextField
            label="Store (optional)"
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            fullWidth
            margin="normal"
          />

          <Stack
            divider={<Divider />}
            spacing={1}
            sx={{ mt: 1 }}
          >
            {items.map((item) => (
              <Stack
                key={item.id}
                direction="row"
                spacing={2}
                sx={{ justifyContent: 'space-between' }}
              >
                <Box sx={{ minWidth: 0, overflowWrap: 'anywhere' }}>
                  <Typography>{item.name}</Typography>
                  <Typography
                    variant="body2"
                    color="text.secondary"
                  >
                    {formatPurchase(item)}
                  </Typography>
                </Box>
                <Typography sx={{ whiteSpace: 'nowrap' }}>
                  {toLocalMgCurrency(getLineTotal(item))}
                </Typography>
              </Stack>
            ))}
            <Stack
              direction="row"
              sx={{ justifyContent: 'space-between' }}
            >
              <Typography sx={{ fontWeight: 700 }}>Total</Typography>
              <Typography sx={{ fontWeight: 700 }}>
                {toLocalMgCurrency(getItemsTotal(items))}
              </Typography>
            </Stack>
          </Stack>

          <Stack
            direction="row"
            spacing={2}
            sx={{ mt: 3 }}
          >
            <Button
              onClick={onClose}
              disabled={inProgress}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="contained"
              loading={inProgress}
              disabled={items.length === 0}
              fullWidth
            >
              Create withdrawal
            </Button>
          </Stack>
        </Box>
      </DialogContent>
    </Dialog>
  );
}
