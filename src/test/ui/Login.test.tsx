import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import Login from '../../ui/features/login/Login';

const { sendPasswordReset, login } = vi.hoisted(() => ({
  sendPasswordReset: vi.fn(),
  login: vi.fn(),
}));

vi.mock('../../contexts/auth/UserContext', () => ({
  useUserContext: () => ({
    state: { user: null, loading: false },
    login,
    sendPasswordReset,
  }),
}));

const renderLogin = () =>
  render(
    <MemoryRouter>
      <Login />
    </MemoryRouter>
  );

describe('Login forgot password', () => {
  beforeEach(() => {
    sendPasswordReset.mockReset();
    sendPasswordReset.mockResolvedValue(true);
  });

  it('sends a reset link to the typed email', async () => {
    const user = userEvent.setup();
    renderLogin();

    await user.type(screen.getByLabelText(/email address/i), 'me@example.com');
    await user.click(screen.getByRole('button', { name: /forgot password/i }));

    expect(sendPasswordReset).toHaveBeenCalledWith('me@example.com');
  });

  it('asks for an email first instead of sending', async () => {
    const user = userEvent.setup();
    renderLogin();

    await user.click(screen.getByRole('button', { name: /forgot password/i }));

    expect(sendPasswordReset).not.toHaveBeenCalled();
    expect(screen.getByText("Email can't be empty")).toBeInTheDocument();
  });
});
