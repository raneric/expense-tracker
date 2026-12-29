import AddIcon from '@mui/icons-material/Add';
import { Button, Stack } from '@mui/material';
import { useState } from 'react';
import ItemNameField from './ItemNameField';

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
      <ItemNameField
        label="Add an item"
        size="small"
        value={name}
        suggestions={suggestions}
        onChange={setName}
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
