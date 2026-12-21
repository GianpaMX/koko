import { existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { defineConfig, type Plugin } from 'vitest/config';
import react from '@vitejs/plugin-react';

/**
 * Serves a folder's index.html in public/ (such as /privacy/, the privacy policy) on the dev server,
 * as Firebase Hosting and `vite preview` do; `/privacy` is redirected to `/privacy/`. Without it the
 * dev server answers with the app, whose router sends the unknown path to /.
 */
function publicFolderIndexes(): Plugin {
  const publicDir = fileURLToPath(new URL('./public/', import.meta.url));
  return {
    name: 'koko-public-folder-indexes',
    apply: 'serve',
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        if (req.method !== 'GET' && req.method !== 'HEAD') return next();
        const url = new URL(req.url ?? '/', 'http://localhost');
        const path = decodeURIComponent(url.pathname);
        if (path === '/' || path.includes('..')) return next();
        const folder = path.endsWith('/') ? path : `${path}/`;
        if (!existsSync(`${publicDir}${folder.slice(1)}index.html`)) return next();
        if (folder !== path) {
          res.statusCode = 301;
          res.setHeader('Location', `${folder}${url.search}`);
          res.end();
          return;
        }
        req.url = `${folder}index.html${url.search}`;
        next();
      });
    },
  };
}

export default defineConfig({
  plugins: [react(), publicFolderIndexes()],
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
