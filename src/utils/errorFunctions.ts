/**
 * Plain-language messages for the Firebase error codes users can hit.
 * Auth codes come from Firebase Auth, the others from Firestore.
 */
const FRIENDLY_MESSAGES: Record<string, string> = {
  'auth/invalid-credential': 'Incorrect email or password.',
  'auth/invalid-login-credentials': 'Incorrect email or password.',
  'auth/wrong-password': 'Incorrect email or password.',
  'auth/user-not-found': 'Incorrect email or password.',
  'auth/invalid-email': "That email address isn't valid.",
  'auth/missing-email': 'Enter your email address first.',
  'auth/missing-password': 'Password is required.',
  'auth/user-disabled': 'This account has been disabled.',
  'auth/too-many-requests':
    'Too many attempts. Please wait a few minutes and try again.',
  'auth/network-request-failed':
    "Can't reach the server. Check your connection and try again.",
  'auth/requires-recent-login': 'Please confirm your password and try again.',
  'permission-denied': "You don't have permission to do that.",
  unauthenticated: 'Your session has expired. Please sign in again.',
  unavailable: "Can't reach the server. Check your connection and try again.",
  'deadline-exceeded': 'The server took too long to respond. Please try again.',
  'not-found': "That item doesn't exist anymore.",
};

function getErrorCode(error: unknown): string | undefined {
  if (typeof error === 'object' && error !== null && 'code' in error) {
    const { code } = error as { code: unknown };
    return typeof code === 'string' ? code : undefined;
  }
  return undefined;
}

/**
 * Turns any thrown value into a message that can be shown to the user.
 *
 * Known Firebase error codes get a plain-language message. Unknown Firebase
 * errors keep their code (useful for support) without the raw
 * "Firebase: Error (...)" wording.
 */
export function getErrorMessage(error: unknown): string {
  const code = getErrorCode(error);

  if (code && FRIENDLY_MESSAGES[code]) return FRIENDLY_MESSAGES[code];

  if (error instanceof Error) {
    if (error.message.startsWith('Firebase:')) {
      return `Something went wrong${code ? ` (${code})` : ''}. Please try again.`;
    }
    return error.message;
  }

  if (typeof error === 'string') return error;

  return 'An unexpected error occurred';
}
