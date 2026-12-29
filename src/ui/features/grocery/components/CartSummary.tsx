import { Button, Stack, Typography } from '@mui/material';
import { toLocalMgCurrency } from '../../../../utils/formatterUtilities';

interface CartSummaryProps {
  total: number;
  isEmpty: boolean;
  onFinish: () => void;
}

/** Total and Finish button at the bottom of the desktop cart column. */
export default function CartSummary({
  total,
  isEmpty,
  onFinish,
}: CartSummaryProps) {
  return (
    <Stack
      spacing={2}
      sx={{ borderTop: 1, borderColor: 'divider', pt: 2 }}
    >
      <Stack
        direction="row"
        sx={{ justifyContent: 'space-between', alignItems: 'baseline' }}
      >
        <Typography sx={{ fontWeight: 700 }}>Total</Typography>
        <Typography
          component="span"
          variant="h5"
          sx={{ fontWeight: 700 }}
        >
          {toLocalMgCurrency(total)}
        </Typography>
      </Stack>
      <Button
        variant="contained"
        size="large"
        fullWidth
        disabled={isEmpty}
        onClick={onFinish}
      >
        Finish
      </Button>
    </Stack>
  );
}
