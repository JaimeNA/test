import { defineConfig, mergeConfig } from 'vitest/config'
import viteConfig from './vite.config'
 
// Reuse the app's Vite config (base, plugins) so tests run like the build does.
export default defineConfig(async (env) =>
  mergeConfig(typeof viteConfig === 'function' ? await viteConfig(env) : viteConfig, {
    test: {
      environment: 'jsdom',
      include: ['src/**/*.test.{ts,tsx}'],
    },
  }),
)
 
