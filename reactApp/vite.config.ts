import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173 },
  build: {
    // Split by how often the code changes, so a release only makes browsers fetch what's new. It's
    // all needed at start-up, so splitting the biggest ones further wouldn't make anything faster.
    chunkSizeWarningLimit: 900,
    rolldownOptions: {
      output: {
        codeSplitting: {
          // Each group also takes what its modules import, so libraries go before what uses them. The
          // screens stay in index.
          groups: [
            { name: 'firebase', test: /node_modules[\\/](@firebase|firebase|idb|re2js)[\\/]/ },
            { name: 'kotlin', test: /kmp[\\/]generated[\\/](?!Koko-)|node_modules[\\/]@js-joda[\\/]/ },
            { name: 'koko', test: /kmp[\\/]generated[\\/]Koko-/ },
            { name: 'mui', test: /node_modules[\\/](@mui|@emotion|@popperjs|stylis)[\\/]/ },
            { name: 'react', test: /node_modules[\\/]/ },
          ],
        },
      },
    },
  },
  test: { environment: 'jsdom' },
});
