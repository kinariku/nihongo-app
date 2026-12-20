/**
 * My 100 のサーバー（Cloudflare Worker）。
 *   D1（DB）… カードと、学ぶ人の進み具合
 *   R2（AUDIO）… 録音した声（m4a）
 * ログインはなし。
 *   読む・進み具合を書く … アプリの鍵（X-App-Key = APP_KEY）
 *   カードと声を書く・消す … 作る人の鍵（Authorization: Bearer CREATOR_KEY）
 */

export interface Env {
	DB: D1Database;
	AUDIO: R2Bucket;
	APP_KEY: string;
	CREATOR_KEY: string;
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
	]).catch((e) => {
		ready = null;
		throw e;
	});
	return ready;
}

/** アプリから来たカードを、保存してよい項目だけに絞る */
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
		tags: Array.isArray(body.tags) ? body.tags.filter((t) => typeof t === "string").slice(0, 20) : [],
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
