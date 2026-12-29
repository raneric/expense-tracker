import { Autocomplete, TextField } from '@mui/material';

interface ItemNameFieldProps {
  label: string;
  value: string;
  suggestions: string[];
  onChange: (name: string) => void;
  size?: 'small' | 'medium';
  autoFocus?: boolean;
}

/** Free text field for an item name, suggesting known names while typing. */
export default function ItemNameField({
  label,
  value,
  suggestions,
  onChange,
  size,
  autoFocus,
}: ItemNameFieldProps) {
  return (
    <Autocomplete
      freeSolo
      fullWidth
      size={size}
      // Only suggest once something is typed, so the list doesn't cover
      // the page each time the field gets focus
      options={value.trim() ? suggestions : []}
      value={null}
      inputValue={value}
      onInputChange={(_, name) => onChange(name)}
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          autoFocus={autoFocus}
        />
      )}
    />
  );
}
