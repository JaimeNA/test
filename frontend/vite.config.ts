import react from '@vitejs/plugin-react'
import { defineConfig, type Plugin } from 'vite'

const noSession = (): Plugin => ({
  name: 'no-session',
  transformIndexHtml: (html: string) => '<%@ page session="false" %>\n' + html,
})

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), noSession()],
})