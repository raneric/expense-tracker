import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  Divider,
  FormControl,
  FormControlLabel,
  Radio,
  RadioGroup,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
} from '@mui/material';
import { useWithdrawalContext } from '../../../../contexts/withdrawalsRetrieval/WithdrawalContext';
import type { DialogProps } from '../../../../type/PropsType';
import type { FilterType } from '../../../../type/StateContextType';
import {
  getDefaultDateFilterRange,
  getPreviousDateFilterRange,
  getCurrentWeekFilterRange,
  getPreviousWeekFilterRange,
} from '../../../../utils/dataGeneratorUtilities';
import {
  formatDateForInput,
  parseDateInput,
} from '../../../../utils/validationUtilities';
import dayjs from 'dayjs';
import DialogHeader from './DialogHeader';
import { useState } from 'react';
import { useOnDialogOpen } from '../../../../hooks/useOnDialogOpen';

type Period = 'month' | 'week';

const monthFilterOptions: Array<{ value: FilterType; label: string }> = [
  { value: 'previous', label: 'Previous' },
  { value: 'current', label: 'Current' },
  { value: 'custom', label: 'Custom' },
];

const weekFilterOptions: Array<{ value: FilterType; label: string }> = [
  { value: 'previous-week', label: 'Previous' },
  { value: 'current-week', label: 'Current' },
  { value: 'custom', label: 'Custom' },
];

function resolvePeriod(filterType: FilterType): Period {
  return filterType === 'current-week' || filterType === 'previous-week'
    ? 'week'
    : 'month';
}

export default function FilterDialog({ isOpen, onClose }: DialogProps) {
  const { filterBy, state } = useWithdrawalContext();
  const { filter } = state;
  const isCustom = filter.type === 'custom';
  const period = resolvePeriod(filter.type);

  // Custom dates are edited locally and applied with one query on "Apply",
  // instead of querying Firestore on every change of a date field.
  const [draft, setDraft] = useState({
    startDate: formatDateForInput(filter.startDate),
    endDate: formatDateForInput(filter.endDate),
  });

  useOnDialogOpen(isOpen, () =>
    setDraft({
      startDate: formatDateForInput(filter.startDate),
      endDate: formatDateForInput(filter.endDate),
    })
  );

  const draftIsComplete = Boolean(draft.startDate && draft.endDate);
  const draftIsReversed = draftIsComplete && draft.endDate < draft.startDate;
  const draftIsUnchanged =
    draft.startDate === formatDateForInput(filter.startDate) &&
    draft.endDate === formatDateForInput(filter.endDate);
  const canApply =
    isCustom && draftIsComplete && !draftIsReversed && !draftIsUnchanged;

  const updateFilter = async (updatedFields: Partial<typeof filter>) => {
    await filterBy({ ...filter, ...updatedFields });
  };

  const handlePeriodChange = async (
    _event: React.MouseEvent<HTMLElement>,
    newPeriod: Period | null
  ) => {
    if (!newPeriod) return;

    if (newPeriod === 'month') {
      await filterBy(getDefaultDateFilterRange());
    } else {
      await filterBy(getCurrentWeekFilterRange());
    }
  };

  const handleRadioChange = async (
    event: React.ChangeEvent<HTMLInputElement, Element>
  ) => {
    const selected = event.target.value as FilterType;

    if (selected === 'current') {
      await filterBy(getDefaultDateFilterRange());
      return;
    }

    if (selected === 'previous') {
      await filterBy(getPreviousDateFilterRange());
      return;
    }

    if (selected === 'current-week') {
      await filterBy(getCurrentWeekFilterRange());
      return;
    }

    if (selected === 'previous-week') {
      await filterBy(getPreviousWeekFilterRange());
      return;
    }

    updateFilter({ type: 'custom' });
  };

  const handleDateChange =
    (field: 'startDate' | 'endDate') =>
    (event: React.ChangeEvent<HTMLInputElement>) => {
      const { value } = event.target;
      setDraft((previous) => ({ ...previous, [field]: value }));
    };

  const handleApply = async () => {
    if (!canApply) return;

    // Include the whole selected days: from 00:00 on the start date up to
    // 23:59:59.999 on the end date, in the user's time zone.
    await filterBy({
      startDate: dayjs(parseDateInput(draft.startDate)).startOf('day').toDate(),
      endDate: dayjs(parseDateInput(draft.endDate)).endOf('day').toDate(),
      type: 'custom',
    });
    onClose();
  };

  const filterOptions =
    period === 'month' ? monthFilterOptions : weekFilterOptions;

  return (
    <Dialog
      open={isOpen}
      onClose={onClose}
    >
      <DialogHeader>
        <span>Select date range</span>
      </DialogHeader>

      <DialogContent sx={{ maxWidth: '29em', marginTop: 2 }}>
        <ToggleButtonGroup
          value={period}
          exclusive
          onChange={handlePeriodChange}
          aria-label="filter period"
          size="small"
          fullWidth
          sx={{ mb: 2 }}
        >
          <ToggleButton value="month">Month</ToggleButton>
          <ToggleButton value="week">Week</ToggleButton>
        </ToggleButtonGroup>

        <FormControl fullWidth>
          <RadioGroup
            row
            value={filter.type}
            aria-labelledby="filter-label"
            name="row-radio-buttons-group"
            onChange={handleRadioChange}
            sx={{ justifyContent: 'center' }}
          >
            {filterOptions.map(({ value, label }) => (
              <FormControlLabel
                key={value}
                value={value}
                control={<Radio />}
                label={label}
              />
            ))}
          </RadioGroup>
        </FormControl>

        <Divider />

        <TextField
          disabled={!isCustom}
          label="Start Date"
          type="date"
          value={
            isCustom ? draft.startDate : formatDateForInput(filter.startDate)
          }
          onChange={handleDateChange('startDate')}
          fullWidth
          margin="normal"
          slotProps={{ inputLabel: { shrink: true } }}
        />

        <TextField
          disabled={!isCustom}
          label="End Date"
          type="date"
          value={isCustom ? draft.endDate : formatDateForInput(filter.endDate)}
          onChange={handleDateChange('endDate')}
          error={isCustom && draftIsReversed}
          helperText={
            isCustom && draftIsReversed
              ? "End date can't be before the start date"
              : undefined
          }
          fullWidth
          margin="normal"
          slotProps={{ inputLabel: { shrink: true } }}
        />
      </DialogContent>
      {isCustom && (
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleApply}
            disabled={!canApply}
          >
            Apply
          </Button>
        </DialogActions>
      )}
    </Dialog>
  );
}
