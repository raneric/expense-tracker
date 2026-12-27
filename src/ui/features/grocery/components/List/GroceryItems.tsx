import { DeleteForever, Edit } from '@mui/icons-material';
import {
  Card,
  Checkbox,
  IconButton,
  List,
  ListItem,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Typography,
} from '@mui/material';
import type { GroceryItem } from '../../../../../type/AppType';
import { toLocalMgCurrency } from '../../../../../utils/formatterUtilities';
import {
  formatPurchase,
  getLineTotal,
} from '../../../../../utils/groceryUtilities';

interface GroceryItemsProps {
  title: string;
  items: GroceryItem[];
  emptyText: string;
  onToggle: (item: GroceryItem) => void;
  /** Given for items in the cart, to correct their quantity or price. */
  onEdit?: (item: GroceryItem) => void;
  /** Given for items still to buy. */
  onRemove?: (item: GroceryItem) => void;
}

export default function GroceryItems({
  title,
  items,
  emptyText,
  onToggle,
  onEdit,
  onRemove,
}: GroceryItemsProps) {
  return (
    <Card
      component="section"
      variant="outlined"
      aria-label={title}
      sx={{ borderRadius: 3, p: 2 }}
    >
      <Typography
        component="h2"
        variant="subtitle1"
        sx={{ fontWeight: 700 }}
      >
        {title} ({items.length})
      </Typography>

      {items.length === 0 ? (
        <Typography
          variant="body2"
          color="text.secondary"
          sx={{ py: 2 }}
        >
          {emptyText}
        </Typography>
      ) : (
        <List disablePadding>
          {items.map((item) => (
            <ListItem
              key={item.id}
              disablePadding
              secondaryAction={
                onEdit ? (
                  <IconButton
                    edge="end"
                    aria-label={`Edit ${item.name}`}
                    onClick={() => onEdit(item)}
                  >
                    <Edit fontSize="small" />
                  </IconButton>
                ) : (
                  onRemove && (
                    <IconButton
                      edge="end"
                      aria-label={`Remove ${item.name}`}
                      onClick={() => onRemove(item)}
                      sx={{ color: 'error.main' }}
                    >
                      <DeleteForever fontSize="small" />
                    </IconButton>
                  )
                )
              }
            >
              <ListItemButton
                role="checkbox"
                aria-checked={item.isChecked}
                onClick={() => onToggle(item)}
                sx={{ pl: 0, borderRadius: 2 }}
              >
                <ListItemIcon sx={{ minWidth: 0 }}>
                  <Checkbox
                    checked={item.isChecked}
                    tabIndex={-1}
                    disableRipple
                    slotProps={{ input: { 'aria-hidden': true } }}
                  />
                </ListItemIcon>
                <ListItemText
                  primary={item.name}
                  secondary={item.isChecked ? formatPurchase(item) : undefined}
                  sx={{ overflowWrap: 'anywhere' }}
                />
                {item.isChecked && (
                  <Typography sx={{ ml: 1, whiteSpace: 'nowrap' }}>
                    {toLocalMgCurrency(getLineTotal(item))}
                  </Typography>
                )}
              </ListItemButton>
            </ListItem>
          ))}
        </List>
      )}
    </Card>
  );
}
