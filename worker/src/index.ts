/**
 * My 100 のサーバー（Cloudflare Worker）。
 *   D1（DB）… カードと、学ぶ人の進み具合
 *   R2（AUDIO）… 録音した声（m4a）
 *   AI（Claude）… カードの自動入力（fill.ts。鍵は ANTHROPIC_API_KEY）
 * ログインはなし。
 *   読む・進み具合を書く … アプリの鍵（X-App-Key = APP_KEY）
 *   カードと声を書く・消す … 作る人の鍵（Authorization: Bearer CREATOR_KEY）
 */

import { describe, fill } from "./fill.ts";

export interface Env {
	DB: D1Database;
	AUDIO: R2Bucket;
	APP_KEY: string;
	CREATOR_KEY: string;
	/** なければ自動入力だけ使えない */
	ANTHROPIC_API_KEY?: string;
}

const json = (body: unknown, status = 200) =>
	new Response(JSON.stringify(body), {
		status,
		headers: { "content-type": "application/json; charset=utf-8" },
	});

const fail = (status: number, message: string) => json({ error: message }, status);

/** 長さが違っても時間が変わらない比較（鍵の当てずっぽうを難しくする） */
function same(a: string, b: string): boolean {
	const x = new TextEncoder().encode(a);
	const y = new TextEncoder().encode(b);
	let diff = x.length ^ y.length;
	for (let i = 0; i < Math.max(x.length, y.length); i++) diff |= (x[i] ?? 0) ^ (y[i] ?? 0);
	return diff === 0 && a.length > 0;
}

const hasAppKey = (req: Request, env: Env) => same(req.headers.get("x-app-key") ?? "", env.APP_KEY ?? "");
const isCreator = (req: Request, env: Env) =>
	same((req.headers.get("authorization") ?? "").replace(/^Bearer\s+/i, ""), env.CREATOR_KEY ?? "");

const ID = /^[A-Za-z0-9-]{8,64}$/;
const SLOT = /^(phrase|dialog-a)$/;
const FILE = /^(phrase|dialog-a)-\d+\.(m4a|wav)$/;

// 表を作る（初回だけ。2回目からは何もしない）
let ready: Promise<unknown> | null = null;
function setup(env: Env) {
	ready ??= env.DB.batch([
		env.DB.prepare(
			"CREATE TABLE IF NOT EXISTS cards (id TEXT PRIMARY KEY, data TEXT NOT NULL, updated_at INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)",
		),
		env.DB.prepare("CREATE INDEX IF NOT EXISTS cards_updated ON cards(updated_at)"),
		env.DB.prepare(
			"CREATE TABLE IF NOT EXISTS progress (device_id TEXT NOT NULL, card_id TEXT NOT NULL, data TEXT NOT NULL, updated_at INTEGER NOT NULL, PRIMARY KEY (device_id, card_id))",
		),
		env.DB.prepare("CREATE TABLE IF NOT EXISTS fills (input TEXT PRIMARY KEY, data TEXT NOT NULL, created_at INTEGER NOT NULL)"),
	]).catch((e) => {
		ready = null;
		throw e;
	});
	return ready;
}

/** アプリから来たカードを、保存してよい項目だけに絞る */
/** 実際の場面：YouTube の動画の番号と区間（秒）だけ。動画そのものは持たない */
function cleanClip(v: unknown) {
	if (!v || typeof v !== "object") return null;
	const c = v as Record<string, unknown>;
	const videoId = typeof c.videoId === "string" && /^[A-Za-z0-9_-]{11}$/.test(c.videoId) ? c.videoId : null;
	const start = Number(c.start);
	const end = Number(c.end);
	if (!videoId || !Number.isFinite(start) || !Number.isFinite(end) || start < 0 || end - start < 0.8 || end - start > 15) return null;
	const text = (x: unknown, max: number) => (typeof x === "string" ? x.slice(0, max) : "");
	return { videoId, start, end, title: text(c.title, 200), channel: text(c.channel, 100) };
}

function cleanCard(id: string, body: Record<string, unknown>) {
	const str = (k: string, max = 2000) => (typeof body[k] === "string" ? (body[k] as string).slice(0, max) : "");
	const key = (k: string) =>
		typeof body[k] === "string" && (body[k] as string).startsWith(`${id}/`) ? (body[k] as string) : null;
	return {
		id,
		phrase: str("phrase", 200),
		meaning: str("meaning", 300),
		pt: str("pt", 300),
		kana: str("kana", 300),
		romaji: str("romaji", 300),
		audioKey: key("audioKey"),
		audioMs: Number(body.audioMs) || 0,
		ttsVoice: str("ttsVoice", 40),
		dialogA: str("dialogA", 300),
		dialogAAudioKey: key("dialogAAudioKey"),
		memo: str("memo", 1000),
		literal: str("literal", 300),
		examples: Array.isArray(body.examples)
			? (body.examples as Record<string, unknown>[])
					.filter((e) => e && typeof e === "object")
					.slice(0, 5)
					.map((e) => ({
						jp: typeof e.jp === "string" ? e.jp.slice(0, 200) : "",
						kana: typeof e.kana === "string" ? e.kana.slice(0, 300) : "",
						en: typeof e.en === "string" ? e.en.slice(0, 300) : "",
					}))
					.filter((e) => e.jp)
			: [],
		tags: Array.isArray(body.tags) ? body.tags.filter((t) => typeof t === "string").slice(0, 20) : [],
		clip: cleanClip(body.clip),
		createdAt: Number(body.createdAt) || Date.now(),
		updatedAt: Date.now(),
		deleted: body.deleted === true,
	};
}

export default {
	async fetch(req: Request, env: Env): Promise<Response> {
		const url = new URL(req.url);
		const parts = url.pathname.split("/").filter(Boolean); // ["api", ...]
		if (parts[0] !== "api") return fail(404, "not found");

		if (parts[1] === "health") return json({ ok: true });
		if (!hasAppKey(req, env)) return fail(401, "app key");
		await setup(env);

		// GET /api/creator … 作る人の鍵が正しいか
		if (parts[1] === "creator" && req.method === "GET") {
			return isCreator(req, env) ? json({ ok: true }) : fail(403, "creator key");
		}

		// POST /api/fill … 日本語か英語をひとつ入れると、AI がカードの項目を埋める（作る人だけ）
		if (parts[1] === "fill" && parts.length === 2 && req.method === "POST") {
			if (!isCreator(req, env)) return fail(403, "creator key");
			if (!env.ANTHROPIC_API_KEY) return fail(503, "サーバーに AI の鍵がまだ入っていません");
			const body = (await req.json().catch(() => null)) as { text?: unknown; fresh?: unknown } | null;
			const text = typeof body?.text === "string" ? body.text.trim().replace(/\s+/g, " ") : "";
			if (!text) return fail(400, "text");
			if (text.length > 120) return fail(400, "ひとことにしてください（120字まで）");
			if (body?.fresh !== true) {
				const hit = await env.DB.prepare("SELECT data FROM fills WHERE input = ?").bind(text).first<{ data: string }>();
				if (hit) return json({ ...JSON.parse(hit.data), cached: true });
			}
			try {
				const out = await fill(env.ANTHROPIC_API_KEY, text);
				if (out.ok) {
					await env.DB.prepare(
						"INSERT INTO fills (input, data, created_at) VALUES (?, ?, ?) ON CONFLICT(input) DO UPDATE SET data = excluded.data, created_at = excluded.created_at",
					)
						.bind(text, JSON.stringify(out), Date.now())
						.run();
				}
				return json({ ...out, cached: false });
			} catch (e) {
				const { status, message } = describe(e);
				return fail(status, message);
			}
		}

		// GET /api/cards?since=ミリ秒 … 変わったカード（消したものも deleted で返す）
		if (parts[1] === "cards" && parts.length === 2 && req.method === "GET") {
			const since = Number(url.searchParams.get("since")) || 0;
			const now = Date.now();
			const { results } = await env.DB.prepare(
				"SELECT data FROM cards WHERE updated_at > ? ORDER BY updated_at",
			)
				.bind(since)
				.all<{ data: string }>();
			return json({ cards: results.map((r) => JSON.parse(r.data)), now });
		}

		// PUT /api/cards/:id … カードを入れる・直す（作る人だけ）
		if (parts[1] === "cards" && parts.length === 3 && req.method === "PUT") {
			if (!isCreator(req, env)) return fail(403, "creator key");
			const id = parts[2];
			if (!ID.test(id)) return fail(400, "id");
			const body = (await req.json().catch(() => null)) as Record<string, unknown> | null;
			if (!body) return fail(400, "body");
			const card = cleanCard(id, body);
			await env.DB.prepare(
				"INSERT INTO cards (id, data, updated_at, deleted) VALUES (?, ?, ?, ?) ON CONFLICT(id) DO UPDATE SET data = excluded.data, updated_at = excluded.updated_at, deleted = excluded.deleted",
			)
				.bind(id, JSON.stringify(card), card.updatedAt, card.deleted ? 1 : 0)
				.run();
			// 消したカードの声は置き場からも消す
			if (card.deleted) {
				const listed = await env.AUDIO.list({ prefix: `${id}/` });
				if (listed.objects.length) await env.AUDIO.delete(listed.objects.map((o) => o.key));
			}
			return json({ ok: true, updatedAt: card.updatedAt });
		}

		// PUT /api/audio/:cardId/:slot … 声を置く（作る人だけ）。返り値の key をカードに入れる
		if (parts[1] === "audio" && parts.length === 4 && req.method === "PUT" && SLOT.test(parts[3])) {
			if (!isCreator(req, env)) return fail(403, "creator key");
			const [, , cardId, slot] = parts;
			if (!ID.test(cardId)) return fail(400, "id");
			const size = Number(req.headers.get("content-length") ?? 0);
			if (!req.body || size > 5 * 1024 * 1024) return fail(413, "audio too large");
			// 録音は m4a、自動の声（chibi-tts）は wav
			const wav = (req.headers.get("content-type") ?? "").includes("wav");
			const key = `${cardId}/${slot}-${Date.now()}.${wav ? "wav" : "m4a"}`;
			await env.AUDIO.put(key, req.body, { httpMetadata: { contentType: wav ? "audio/wav" : "audio/mp4" } });
			// 同じ枠の古い声は消す
			const old = await env.AUDIO.list({ prefix: `${cardId}/${slot}-` });
			const stale = old.objects.map((o) => o.key).filter((k) => k !== key);
			if (stale.length) await env.AUDIO.delete(stale);
			return json({ key });
		}

		// GET /api/audio/:cardId/:file … 声を取る
		if (parts[1] === "audio" && parts.length === 4 && req.method === "GET") {
			const [, , cardId, file] = parts;
			if (!ID.test(cardId) || !FILE.test(file)) return fail(400, "key");
			const obj = await env.AUDIO.get(`${cardId}/${file}`);
			if (!obj) return fail(404, "audio");
			return new Response(obj.body, {
				headers: { "content-type": file.endsWith(".wav") ? "audio/wav" : "audio/mp4", "cache-control": "private, max-age=31536000, immutable" },
			});
		}

		// 学ぶ人の進み具合（端末ごと）
		if (parts[1] === "progress" && parts.length === 3) {
			const deviceId = parts[2];
			if (!ID.test(deviceId)) return fail(400, "device");
			if (req.method === "GET") {
				const { results } = await env.DB.prepare("SELECT data FROM progress WHERE device_id = ?")
					.bind(deviceId)
					.all<{ data: string }>();
				return json({ items: results.map((r) => JSON.parse(r.data)) });
			}
			if (req.method === "PUT") {
				const body = (await req.json().catch(() => null)) as { items?: unknown[] } | null;
				const items = (body?.items ?? []).slice(0, 500) as Record<string, unknown>[];
				const stmts = items
					.filter((p) => typeof p.cardId === "string" && ID.test(p.cardId as string))
					.map((p) => {
						const clean = {
							cardId: p.cardId,
							practiced: Number(p.practiced) || 0,
							correct: Number(p.correct) || 0,
							streak: Number(p.streak) || 0,
							lastPracticed: Number(p.lastPracticed) || 0,
							updatedAt: Number(p.updatedAt) || Date.now(),
						};
						return env.DB.prepare(
							"INSERT INTO progress (device_id, card_id, data, updated_at) VALUES (?, ?, ?, ?) ON CONFLICT(device_id, card_id) DO UPDATE SET data = excluded.data, updated_at = excluded.updated_at WHERE excluded.updated_at >= progress.updated_at",
						).bind(deviceId, clean.cardId, JSON.stringify(clean), clean.updatedAt);
					});
				if (stmts.length) await env.DB.batch(stmts);
				return json({ ok: true, saved: stmts.length });
			}
		}

		return fail(404, "not found");
	},
} satisfies ExportedHandler<Env>;
