import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Run tests in the app's real time zone (UTC+3) so that UTC/local date bugs
// show up in tests instead of only in production.
process.env.TZ = 'Indian/Antananarivo';

export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.ts',
    css: false,
  },
});
