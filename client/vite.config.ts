import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the client runs on :5173 and proxies GraphQL calls to the
// Spring Boot server on :8080, so no CORS setup is needed for local work.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/graphql': 'http://localhost:8080',
    },
  },
});
