import { defineConfig } from "vite";
import { cloudflare } from "@cloudflare/vite-plugin";

// cf dev / cf build / cf deploy はこの Vite と Cloudflare のプラグインで Worker を組み立てる（設定は cloudflare.config.ts）
export default defineConfig({ plugins: [cloudflare()] });
