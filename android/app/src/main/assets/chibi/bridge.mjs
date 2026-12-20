// アプリ（Kotlin）と chibi-yomi・chibi-tts のあいだをつなぐ。画面には何も出さない。
// Kotlin からは window.chibi.read / speak を呼び、結果は Android.onResult(id, json) で返す。
import { load as loadYomi } from "./runtime/js/yomi.mjs";
import { load as loadTts, layer1 } from "./runtime/js/tts.mjs";

// モデルはアプリの中（assets/chibi/models）。なければ Hugging Face から取り、WebView のキャッシュに残す
const BASE = new URL("./models", location.href).href;

async function withFallback(load) {
  try {
    return await load({ base: BASE });
  } catch (e) {
    console.warn("chibi: bundled model failed, trying the Hub", e);
    return await load({});
  }
}

let readerP = null;
let speakerP = null;
// 作る人が直した読み（PT）で話させるときだけ入る
let override = null;

function getReader() {
  readerP ??= withFallback((o) => loadYomi("chibi-yomi", o)).catch((e) => { readerP = null; throw e; });
  return readerP;
}

function getSpeaker() {
  speakerP ??= (async () => {
    const yomi = await getReader();
    const proxy = {
      read_layer1(sentence) {
        if (override) return layer1(override.reading, { sentence, long: override.long ?? [] });
        return yomi.read_layer1(sentence);
      },
    };
    return withFallback((o) => loadTts("chibi-tts", { ...o, reader: proxy }));
  })().catch((e) => { speakerP = null; throw e; });
  return speakerP;
}

function post(id, body) {
  Android.onResult(id, JSON.stringify(body));
}

// 16bit PCM の WAV（モノラル）
function wav(samples, rate) {
  const buf = new ArrayBuffer(44 + samples.length * 2);
  const v = new DataView(buf);
  const str = (o, s) => { for (let i = 0; i < s.length; i++) v.setUint8(o + i, s.charCodeAt(i)); };
  str(0, "RIFF"); v.setUint32(4, 36 + samples.length * 2, true); str(8, "WAVE");
  str(12, "fmt "); v.setUint32(16, 16, true); v.setUint16(20, 1, true); v.setUint16(22, 1, true);
  v.setUint32(24, rate, true); v.setUint32(28, rate * 2, true); v.setUint16(32, 2, true); v.setUint16(34, 16, true);
  str(36, "data"); v.setUint32(40, samples.length * 2, true);
  for (let i = 0; i < samples.length; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]));
    v.setInt16(44 + i * 2, s < 0 ? s * 0x8000 : s * 0x7fff, true);
  }
  return new Uint8Array(buf);
}

function base64(bytes) {
  let s = "";
  for (let i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
  return btoa(s);
}

window.chibi = {
  /** 読みとアクセント。tokens は ヘンコウヲ/プ'ッシュシマシタ の形 */
  async read(id, text) {
    try {
      const r = await getReader();
      const j = JSON.parse(r.read(String(text).normalize("NFKC").trim()));
      if (j.error) throw new Error(j.error);
      const t = j.tokens;
      const tokens = (Array.isArray(t) ? t.join("/") : String(t ?? "")).replace(/\/+/g, "/");
      post(id, { ok: true, tokens, reading: j.reading ?? "", long: j.long ?? [] });
    } catch (e) {
      post(id, { ok: false, error: String(e && e.message || e) });
    }
  },

  /** 声。reading があればその読み（PT）で、なければ text を chibi-yomi で読んで話す */
  async speak(id, args) {
    try {
      const sp = await getSpeaker();
      const voice = args.voice || sp.voices[0];
      let text = String(args.text || "");
      if (args.reading) {
        override = { reading: args.reading, long: args.long };
        // 文の終わりの印（。？！）だけを見せる。読みは override から
        const mark = /[?？]\s*$/.test(text) ? "？" : /[!！]\s*$/.test(text) ? "！" : "。";
        text = "あ" + mark;
      }
      const { audio, sampleRate } = sp.speak(text, { voice });
      post(id, { ok: true, wav: base64(wav(audio, sampleRate)), ms: Math.round((audio.length / sampleRate) * 1000), voices: sp.voices });
    } catch (e) {
      post(id, { ok: false, error: String(e && e.message || e) });
    } finally {
      override = null;
    }
  },

  async warm(id) {
    try {
      const sp = await getSpeaker();
      post(id, { ok: true, voices: sp.voices });
    } catch (e) {
      post(id, { ok: false, error: String(e && e.message || e) });
    }
  },
};

Android.onReady();
