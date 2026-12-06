import { useState } from 'react';

/**
 * Runs `onOpen` each time `isOpen` switches from false to true, so a dialog
 * that stays mounted can reset its form (for example to today's date or the
 * current saved value) every time it is shown.
 *
 * It uses React's "adjust state while rendering" pattern instead of an
 * effect, so the reset is applied before the dialog paints.
 * `onOpen` should only update the calling component's own state.
 */
export function useOnDialogOpen(isOpen: boolean, onOpen: () => void) {
  const [wasOpen, setWasOpen] = useState(isOpen);

  if (isOpen !== wasOpen) {
    setWasOpen(isOpen);
    if (isOpen) onOpen();
  }
}
