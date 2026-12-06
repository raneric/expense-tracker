import { AreaChart, CheckCircle, FilterList } from '@mui/icons-material';
import { Grid } from '@mui/material';
import { useState } from 'react';
import { useUserContext } from '../../../contexts/auth/UserContext';
import { useSavingContext } from '../../../contexts/saving/SavingContext';
import { useWithdrawalContext } from '../../../contexts/withdrawalsRetrieval/WithdrawalContext';
import { useDashboardMetrics } from '../../../hooks/useDashboardMetrics';
import { useWithdrawalHistory } from '../../../hooks/useWithdrawalHistory';
import type { SpeedDialActionElement } from '../../../type/PropsType';
import ChartCard from '../shared/ChartCard/ChartCard';
import FilterDialog from '../shared/Dialog/FilterDialog';
import {
  SectionTitle,
  Title,
  TitleHelperInfo,
} from '../shared/SectionTitle/SectionTitle';
import AppSpeedDial from '../shared/SpeedDial/AppSpeedDial';
import FinancialOverview from './components/Charts/FinancialOverview';
import SavingChart from './components/Charts/SavingChart';
import TopReasonsChart from './components/Charts/TopReasonsChart';
import WeeklySpentChart from './components/Charts/WeeklySpentChart';
import SavingDialog from './components/Dialog/SavingDialog';

export default function Dashboard() {
  const [savingDialogIsOpen, setSavingDialogIsOpen] = useState(false);
  const { state: withdrawalState } = useWithdrawalContext();
  const { dialog, charts, closeDialog, openFilterDialog } =
    useWithdrawalHistory(withdrawalState.data);

  const { state: savingSate } = useSavingContext();

  const { state: userState } = useUserContext();

  const {
    currentWithdrawals,
    forecastedWithdrawals,
    previousMonthSaving,
    currentBalance,
    forecastedSaving,
    spendingSeries,
    spendingDimensions,
    savingSeries,
    savingDimensions,
    reasonsSeries,
    reasonsDimensions,
    twoMonthsAgoSaving,
  } = useDashboardMetrics({
    withdrawals: withdrawalState.data,
    savings: savingSate.data,
    currentWithdrawalsDataset: charts.current.dataset,
    forecastWithdrawalsDataset: charts.forecast.dataset,
    salary: userState.profile?.salary,
  });

  const speedDialAction: SpeedDialActionElement[] = [
    {
      icon: <CheckCircle />,
      name: 'Validate saving',
      action: () => {
        setSavingDialogIsOpen(true);
      },
    },
    { icon: <FilterList />, name: 'Filter', action: openFilterDialog },
  ];

  return (
    <>
      <title>Dashboard · Expense Tracker</title>
      <SavingDialog
        isOpen={savingDialogIsOpen}
        onClose={() => setSavingDialogIsOpen(false)}
      />
      <FilterDialog
        isOpen={dialog.type === 'filter'}
        onClose={closeDialog}
      />
      <SectionTitle>
        <Title
          icon={<AreaChart />}
          displayText="Dashboard"
        />
        <TitleHelperInfo displayText="Display charts related to withdrawals" />
      </SectionTitle>
      <Grid
        container
        spacing={1}
      >
        <Grid size={{ xs: 12, md: 12, lg: 8, xl: 8 }}>
          <WeeklySpentChart
            dimension={spendingDimensions}
            series={spendingSeries}
          />
        </Grid>

        <Grid size={{ xs: 12, md: 12, lg: 4, xl: 4 }}>
          <FinancialOverview
            currentWithdrawals={currentWithdrawals}
            forecastedWithdrawals={forecastedWithdrawals}
            previousMonthSaving={previousMonthSaving}
            forecastedSaving={forecastedSaving}
            currentBalance={currentBalance}
            twoMonthsAgoSaving={twoMonthsAgoSaving}
          />
        </Grid>
        <Grid size={{ xs: 12, md: 12, lg: 8, xl: 8 }}>
          <ChartCard>
            <SavingChart
              series={savingSeries}
              dimension={savingDimensions}
            />
          </ChartCard>
        </Grid>
        <Grid size={{ xs: 12, md: 12, lg: 4, xl: 4 }}>
          <TopReasonsChart
            series={reasonsSeries}
            dimension={reasonsDimensions}
          />
        </Grid>
      </Grid>
      <AppSpeedDial elements={speedDialAction} />
    </>
  );
}
