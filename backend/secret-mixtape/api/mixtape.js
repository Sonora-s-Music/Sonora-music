const crypto = require('node:crypto');

const STORAGE_KEY = 'sonora:secret_mixtape:v1';

const DEFAULT_MIXTAPE = {
  title: 'Secret Mixtape 💌',
  subtitle: 'Psst... looking for the creator of Sonora? 👀',
  intro:
    "My developer made me promise to keep his favourite songs a secret. He's pretty strict about that. But one song for you? I think I can risk it. 😉",
  caption: "He has a soft spot. I've got the receipts. 🤭",
  tracks: [
    {
      videoId: '_Z6wxp-WPjw',
      title: 'Munbe Vaa',
      artist: 'A.R. Rahman, Shreya Ghoshal, Naresh Iyer',
    },
    {
      videoId: 'lkMHudxfO0M',
      title: 'Naan Un',
      artist: 'A.R. Rahman, Arijit Singh, Chinmayi',
    },
    {
      videoId: '-nBQFsq9UjQ',
      title: 'Mudhal Mazhai',
      artist: 'Harris Jayaraj, R. Prasanna, Hariharan, Mahathi',
    },
  ],
};

function storageConfig() {
  const url = (process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || '').trim().replace(/\/+$/, '');
  const token = (process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || '').trim();
  return url && token ? { url, token } : null;
}

async function readStoredMixtape() {
  const cfg = storageConfig();
  if (!cfg) return null;

  const res = await fetch(`${cfg.url}/get/${encodeURIComponent(STORAGE_KEY)}`, {
    headers: { Authorization: `Bearer ${cfg.token}` },
  });
  if (!res.ok) {
    throw new Error(`Storage read failed (${res.status})`);
  }
  const body = await res.json();
  if (!body || body.result == null) return null;
  let parsed = body.result;
  for (let i = 0; i < 2 && typeof parsed === 'string'; i += 1) {
    parsed = JSON.parse(parsed);
  }
  return parsed && typeof parsed === 'object' ? parsed : null;
}

async function writeStoredMixtape(payload) {
  const cfg = storageConfig();
  if (!cfg) {
    throw new Error(
      'No Redis/KV storage configured. Connect Upstash Redis (KV_REST_API_URL / KV_REST_API_TOKEN or UPSTASH_REDIS_REST_URL / UPSTASH_REDIS_REST_TOKEN) in Vercel.',
    );
  }

  const res = await fetch(cfg.url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${cfg.token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(['SET', STORAGE_KEY, JSON.stringify(payload)]),
  });
  const body = await res.json().catch(() => null);
  if (!res.ok || (body && body.error)) {
    throw new Error((body && body.error) || `Storage write failed (${res.status})`);
  }
}

function extractVideoId(input) {
  if (typeof input !== 'string') return '';
  const trimmed = input.trim();
  if (!trimmed) return '';
  if (/^[A-Za-z0-9_-]{11}$/.test(trimmed)) return trimmed;
  try {
    const u = new URL(trimmed);
    const v = u.searchParams.get('v');
    if (v && /^[A-Za-z0-9_-]{11}$/.test(v)) return v;
    if (u.hostname.includes('youtu.be')) {
      const seg = u.pathname.replace(/^\/+/, '').split('/')[0];
      if (/^[A-Za-z0-9_-]{11}$/.test(seg)) return seg;
    }
    const parts = u.pathname.replace(/^\/+/, '').split('/');
    if (parts.length >= 2 && ['shorts', 'embed', 'live'].includes(parts[0])) {
      if (/^[A-Za-z0-9_-]{11}$/.test(parts[1])) return parts[1];
    }
  } catch {
    // Fall through cleanly if input wasn't a URL.
  }
  return '';
}

function sanitizeMixtape(raw) {
  if (!raw || typeof raw !== 'object') {
    throw new Error('Request body must be a JSON object.');
  }
  if (!Array.isArray(raw.tracks) || raw.tracks.length === 0) {
    throw new Error('At least one track is required.');
  }
  const tracks = raw.tracks.slice(0, 12).map((t, index) => {
    const videoId = extractVideoId(t && (t.videoId || t.url || t.id));
    if (!videoId) {
      throw new Error(`Track ${index + 1} has an invalid YouTube videoId or URL.`);
    }
    const title = String((t && t.title) || '').trim();
    const artist = String((t && t.artist) || '').trim();
    const note = t && typeof t.note === 'string' ? t.note.trim() : '';
    const item = {
      videoId,
      title: title || `Track ${index + 1}`,
      artist: artist || 'Unknown artist',
    };
    if (note) item.note = note;
    return item;
  });

  return {
    title: String(raw.title || DEFAULT_MIXTAPE.title).trim() || DEFAULT_MIXTAPE.title,
    subtitle: String(raw.subtitle || DEFAULT_MIXTAPE.subtitle).trim() || DEFAULT_MIXTAPE.subtitle,
    intro: String(raw.intro || DEFAULT_MIXTAPE.intro).trim() || DEFAULT_MIXTAPE.intro,
    caption: String(raw.caption || DEFAULT_MIXTAPE.caption).trim() || DEFAULT_MIXTAPE.caption,
    updatedAt: new Date().toISOString(),
    tracks,
  };
}

function authorized(req) {
  const secret = (process.env.ADMIN_SECRET || '').trim();
  if (!secret) return false;
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7).trim() : '';
  const tokenBuf = Buffer.from(token);
  const secretBuf = Buffer.from(secret);
  if (!token || tokenBuf.length !== secretBuf.length) return false;
  return crypto.timingSafeEqual(tokenBuf, secretBuf);
}

module.exports = async function handler(req, res) {
  if (req.method === 'OPTIONS') {
    res.status(204).end();
    return;
  }

  if (req.method === 'GET') {
    res.setHeader('Cache-Control', 'no-store, max-age=0');
    try {
      const stored = await readStoredMixtape();
      const hasStored = stored && Array.isArray(stored.tracks) && stored.tracks.length > 0;
      const payload = hasStored ? stored : DEFAULT_MIXTAPE;
      res.setHeader('X-Mixtape-Source', hasStored ? 'stored' : 'default');
      res.status(200).json(payload);
    } catch {
      res.setHeader('X-Mixtape-Source', 'fallback-error');
      res.status(200).json(DEFAULT_MIXTAPE);
    }
    return;
  }

  if (req.method === 'POST' || req.method === 'PUT') {
    if (!authorized(req)) {
      res.status(401).json({ error: 'Unauthorized. Check ADMIN_SECRET in Vercel.' });
      return;
    }
    try {
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : req.body;
      const cleaned = sanitizeMixtape(body);
      await writeStoredMixtape(cleaned);
      res.setHeader('Cache-Control', 'no-store');
      res.status(200).json({ ok: true, mixtape: cleaned });
    } catch (err) {
      res.status(400).json({ error: err.message || 'Invalid mixtape payload.' });
    }
    return;
  }

  res.status(405).json({ error: 'Method not allowed' });
};
