import { bindings, defineConfig } from "cf/config";
import * as entrypoint from "./src/index.ts" with { type: "cf-worker" };

// My 100 のサーバー。D1 と R2 は、id を書いていなければ cf deploy が作る。
// 鍵（APP_KEY・CREATOR_KEY・ANTHROPIC_API_KEY）は secrets.json に書いて `cf deploy --secrets-file secrets.json`（secrets.json はリポジトリに入れない）
export default defineConfig({
	worker: {
		name: "my100-api",
		entrypoint,
		compatibilityDate: "2026-12-20",
		env: {
			DB: bindings.d1({ name: "my100" }),
			AUDIO: bindings.r2({ name: "my100-audio" }),
			APP_KEY: bindings.secret(),
			CREATOR_KEY: bindings.secret(),
			// カードの自動入力（Claude API）。https://platform.claude.com で作った API キー
			ANTHROPIC_API_KEY: bindings.secret(),
		},
	},
});
