import AddIcon from '@mui/icons-material/Add';
import { Autocomplete, Button, Stack, TextField } from '@mui/material';
import { useState } from 'react';

interface AddItemFormProps {
  suggestions: string[];
  /** Returns true when the item was added, so the field can be cleared. */
  onAdd: (name: string) => boolean;
}

export default function AddItemForm({ suggestions, onAdd }: AddItemFormProps) {
  const [name, setName] = useState('');

  const handleSubmit = (e: React.SubmitEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (onAdd(name)) setName('');
  };

  return (
    <Stack
      component="form"
      direction="row"
      spacing={1}
      onSubmit={handleSubmit}
    >
      <Autocomplete
        freeSolo
        fullWidth
        size="small"
        // Only suggest once something is typed, so the list doesn't cover
        // the page each time the field gets focus
        options={name.trim() ? suggestions : []}
        value={null}
        inputValue={name}
        onInputChange={(_, value) => setName(value)}
        renderInput={(params) => (
          <TextField
            {...params}
            label="Add an item"
          />
        )}
      />
      <Button
        type="submit"
        variant="contained"
        startIcon={<AddIcon />}
        disabled={!name.trim()}
      >
        Add
      </Button>
    </Stack>
  );
}
