import { DeleteForever, Edit } from '@mui/icons-material';
import {
  Box,
  Card,
  Checkbox,
  Chip,
  IconButton,
  List,
  ListItem,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Stack,
  Typography,
} from '@mui/material';
import { useResponsive } from '../../../../../hooks/useResponsive';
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
  /** Shown at the end of the title row. */
  action?: React.ReactNode;
  /** Shown between the title and the items. */
  header?: React.ReactNode;
  /** Shown below the items. */
  footer?: React.ReactNode;
}

export default function GroceryItems({
  title,
  items,
  emptyText,
  onToggle,
  onEdit,
  onRemove,
  action,
  header,
  footer,
}: GroceryItemsProps) {
  const { isDesktop } = useResponsive();

  return (
    <Card
      component="section"
      variant="outlined"
      aria-label={title}
      sx={{ borderRadius: 3, p: isDesktop ? 2.5 : 2 }}
    >
      <Stack
        direction="row"
        useFlexGap
        spacing={1}
        sx={{ alignItems: 'center', flexWrap: 'wrap', mb: 1 }}
      >
        <Typography
          component="h2"
          variant={isDesktop ? 'h6' : 'subtitle1'}
          sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}
        >
          {isDesktop ? title : `${title} (${items.length})`}
        </Typography>
        {isDesktop && (
          <Chip
            size="small"
            label={items.length}
          />
        )}
        {action && <Box sx={{ ml: 'auto' }}>{action}</Box>}
      </Stack>

      {header}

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
              sx={
                isDesktop ? { borderTop: 1, borderColor: 'divider' } : undefined
              }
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

      {footer}
    </Card>
  );
}
