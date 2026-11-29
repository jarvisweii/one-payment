import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath, URL } from 'node:url';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      // 订单服务 :8080
      '/api/v1/admin/orders': { target: 'http://localhost:8080', changeOrigin: true },
      '/api/v1/orders': { target: 'http://localhost:8080', changeOrigin: true },
      // 商户服务 :8081
      '/api/v1/admin/merchants': { target: 'http://localhost:8081', changeOrigin: true },
      // 用户服务 :8082
      '/api/v1/admin/customer-users': { target: 'http://localhost:8082', changeOrigin: true },
      '/api/v1/admin/users': { target: 'http://localhost:8082', changeOrigin: true },
    },
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
});
