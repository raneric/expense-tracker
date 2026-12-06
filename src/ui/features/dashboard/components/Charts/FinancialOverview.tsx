import {
  AccountBalance,
  HistoryToggleOff,
  Savings,
  SyncAlt,
  Visibility,
  VisibilityOff,
} from '@mui/icons-material';
import { Divider, Grid, IconButton, Stack, Typography } from '@mui/material';
import MainMetrics from './MainMetrics';
import SecondaryMetrics from './SecondaryMetrics';
import { useCallback } from 'react';
import type { FinancialOverview } from '../../../../../type/AppType';
import useTemporaryVisibility from '../../../../../hooks/useTemporaryVisibility';
import { toLocalMgCurrency } from '../../../../../utils/formatterUtilities';
import { HIDDEN_AMOUNT } from '../../../../../utils/Const';
import ChartCard from '../../../shared/ChartCard/ChartCard';
import { calculateTrendRate } from '../../../../../utils/computingFunction';
import PasswordConfirmationDialog from '../../../shared/Dialog/PasswordConfirmationDialog';

export default function FinancialOverview({
  currentWithdrawals,
  forecastedWithdrawals,
  forecastedSaving,
  previousMonthSaving,
  currentBalance,
  twoMonthsAgoSaving,
}: FinancialOverview) {
  const { sensitiveDataVisibility, passwordDialog, hide, confirmPassword } =
    useTemporaryVisibility();

  const displayAmount = useCallback(
    (amount: number) =>
      sensitiveDataVisibility ? toLocalMgCurrency(amount) : HIDDEN_AMOUNT,
    [sensitiveDataVisibility]
  );

  return (
    <>
      <PasswordConfirmationDialog
        isOpen={passwordDialog}
        onClose={hide}
        onSubmit={confirmPassword}
        initialData=""
      />
      <ChartCard sx={{ width: '100%', height: '100%' }}>
        <Stack
          direction={'row'}
          sx={{
            justifyContent: 'space-between',
            alignItems: 'center',
          }}
        >
          <Typography
            variant="h6"
            sx={{
              fontWeight: 600,
            }}
          >
            Financial Overview
          </Typography>
          <IconButton
            onClick={hide}
            aria-label={
              sensitiveDataVisibility ? 'Hide amounts' : 'Show amounts'
            }
          >
            {sensitiveDataVisibility ? <VisibilityOff /> : <Visibility />}
          </IconButton>
        </Stack>
        <Divider sx={{ mb: 3 }} />
        <MainMetrics
          value={displayAmount(currentBalance)}
          icon={
            <AccountBalance
              sx={{
                fontSize: 42,
              }}
            />
          }
          label="Current Balance"
        />
        <Grid
          sx={{ mt: 3 }}
          container
          spacing={2}
        >
          <Grid size={{ xs: 12, sm: 6 }}>
            <SecondaryMetrics
              icon={<Savings color="success" />}
              label="Previous month saving"
              value={toLocalMgCurrency(previousMonthSaving)}
              color="success.main"
              trendingUp={twoMonthsAgoSaving < previousMonthSaving}
              rate={calculateTrendRate(twoMonthsAgoSaving, previousMonthSaving)}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6 }}>
            <SecondaryMetrics
              icon={<Savings color="success" />}
              label="Forecasted saving"
              value={toLocalMgCurrency(forecastedSaving)}
              color="success.main"
              trendingUp={previousMonthSaving < forecastedSaving}
              rate={calculateTrendRate(previousMonthSaving, forecastedSaving)}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6 }}>
            <SecondaryMetrics
              icon={<SyncAlt color="success" />}
              label="Total Withdrawals"
              value={toLocalMgCurrency(currentWithdrawals)}
              color="success.main"
              trendingUp={false}
              rate={'N/A'}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6 }}>
            <SecondaryMetrics
              icon={<HistoryToggleOff color="success" />}
              label="Forecasted withdrawals"
              value={toLocalMgCurrency(forecastedWithdrawals)}
              color="success.main"
              trendingUp={false}
              rate={'N/A'}
            />
          </Grid>
        </Grid>
      </ChartCard>
    </>
  );
}
