/**
 * カードの自動入力。日本語か英語をひとつ受け取り、Claude にカードの項目を埋めてもらう。
 *   POST /api/fill  { text, fresh? }   … 作る人の鍵が要る（AI の利用料がかかるので）
 * 同じ入力は D1 の fills にためておき、2回目からは AI を呼ばない（fresh: true で作り直す）。
 * API キーは Worker の秘密（ANTHROPIC_API_KEY）だけに置く。アプリには入れない。
 */
import Anthropic from "@anthropic-ai/sdk";
import { betaZodOutputFormat } from "@anthropic-ai/sdk/helpers/beta/zod";
import { z } from "zod";

export const SCENES = ["あいさつ", "相づち", "ごはん", "お店", "気持ち", "おねがい", "家で", "外で"] as const;

const Example = z.object({
	jp: z.string().describe("A short, real-life Japanese sentence that uses the phrase"),
	kana: z.string().describe("Full reading of jp in hiragana (katakana for loanwords)"),
	en: z.string().describe("Natural English for jp"),
});

export const FillSchema = z.object({
	ok: z.boolean().describe("false if the input is not something that can become a phrase card"),
	problem: z.string().describe("If ok is false: why, in short Japanese. Otherwise empty"),
	input_language: z.enum(["ja", "en"]),
	phrase: z.string().describe("The phrase as Japanese people would really write it in a chat (kanji where usual)"),
	kana: z.string().describe("Reading of phrase in hiragana, no spaces, no punctuation. Katakana words stay katakana"),
	morae: z.array(z.string()).describe("kana split into morae: small ゃゅょぁぃぅぇぉ join the kana before; っ, ん and ー are their own mora"),
	pitch: z.string().describe("Tokyo pitch, one letter per mora in morae: H high, L low"),
	meaning: z.string().describe("How an English speaker would naturally say the same thing in the same situation"),
	literal: z.string().describe("Word-by-word gloss in English, e.g. 'stomach + got empty'"),
	memo: z.string().describe("One or two English sentences for an English speaker: when to use it, and how it differs from English"),
	dialog_a: z.string().describe("A natural line a friend might say right before this phrase (Japanese), or empty if none fits"),
	scene: z.enum(SCENES),
	examples: z.array(Example).describe("2 or 3 examples"),
	note_ja: z.string().describe("Short Japanese note to the card maker if you changed the input (made it more natural, fixed a typo). Otherwise empty"),
});
export type Fill = z.infer<typeof FillSchema>;

const SYSTEM = `You fill in phrase cards for a Japanese app for English speakers who start from zero.
The card maker types one Japanese or English phrase. Return the card fields.

Rules:
- If the input is English, choose the Japanese a native speaker would really say in that moment. If it is Japanese, keep it, but if it is textbook-only or unnatural, switch to what people actually say and explain the change in note_ja.
- Prefer everyday spoken Japanese among friends and coworkers (e.g. お腹すいた, not お腹がすきました; ひさしぶり, not おげんきですか), unless the input is clearly polite.
- phrase: written the usual way (お腹すいた, ちょっと待って). kana: the reading, matching phrase exactly.
- pitch: standard Tokyo accent, one H/L per mora of morae. Particles follow the word's pattern.
- meaning: natural English, not a literal translation. literal is where the word-by-word gloss goes.
- memo, meaning, literal and examples[].en are in English. note_ja and problem are in Japanese.
- examples: short, real, varied situations. No textbook dialogs.
- scene: pick the closest one.`;

export async function fill(apiKey: string, text: string): Promise<Fill> {
	const client = new Anthropic({ apiKey });
	const res = await client.beta.messages.parse({
		model: "claude-opus-5-5",
		max_tokens: 4000,
		betas: ["server-side-fallback-2026-07-01"],
		fallbacks: "default",
		output_config: { effort: "low", format: betaZodOutputFormat(FillSchema) },
		system: SYSTEM,
		messages: [{ role: "user", content: text }],
	});
	if (res.stop_reason === "refusal") throw new FillError(422, "AI がこの言葉は扱えないと言いました");
	if (res.stop_reason === "max_tokens") throw new FillError(502, "AI の答えが途中で切れました");
	const out = res.parsed_output;
	if (!out) throw new FillError(502, "AI の答えが読めませんでした");
	return out;
}

export class FillError extends Error {
	constructor(
		public status: number,
		message: string,
	) {
		super(message);
	}
}

/** API のエラーを、作る人に見せる短い日本語に */
export function describe(e: unknown): { status: number; message: string } {
	if (e instanceof FillError) return { status: e.status, message: e.message };
	if (e instanceof Anthropic.AuthenticationError) return { status: 502, message: "API キーが通りません" };
	if (e instanceof Anthropic.PermissionDeniedError) return { status: 502, message: "API キーにこのモデルを使う権限がありません" };
	if (e instanceof Anthropic.RateLimitError) return { status: 429, message: "AI が混んでいます。少し待ってもう一度" };
	if (e instanceof Anthropic.BadRequestError) return { status: 502, message: `AI へのお願いが通りませんでした（${e.message.slice(0, 120)}）` };
	if (e instanceof Anthropic.APIError) return { status: 502, message: `AI がエラーを返しました（${e.status ?? "?"}）` };
	return { status: 502, message: "AI につながりませんでした" };
}
