const assert = require('node:assert/strict');
const { test } = require('node:test');

test('shares reads, falls back to the last good mix, and refreshes after publishing', async (t) => {
  const env = {
    KV_REST_API_URL: 'https://storage.example',
    KV_REST_API_TOKEN: 'test-token',
    ADMIN_SECRET: 'test-secret',
  };
  for (const [key, value] of Object.entries(env)) {
    const previous = process.env[key];
    process.env[key] = value;
    t.after(() => {
      if (previous === undefined) delete process.env[key];
      else process.env[key] = previous;
    });
  }
  const handler = require('../api/mixtape.js');
  let now = 1000;
  let reads = 0;
  let offline = false;
  let stored = { title: 'Original', tracks: [{ videoId: '_Z6wxp-WPjw' }] };
  t.mock.method(Date, 'now', () => now);
  t.mock.method(global, 'fetch', async (_url, options) => {
    if (options.method === 'POST') {
      stored = JSON.parse(JSON.parse(options.body)[2]);
      return { ok: true, json: async () => ({ result: 'OK' }) };
    }
    reads += 1;
    if (offline) throw new Error('storage offline');
    return { ok: true, json: async () => ({ result: JSON.stringify(stored) }) };
  });

  const request = async (method = 'GET', body) => {
    const response = {
      headers: {},
      setHeader(key, value) { this.headers[key] = value; },
      status(code) { this.statusCode = code; return this; },
      json(payload) { this.body = payload; },
    };
    await handler({ method, body, headers: { authorization: 'Bearer test-secret' } }, response);
    return response;
  };

  const [first, second] = await Promise.all([request(), request()]);
  assert.equal(first.body.title, 'Original');
  assert.deepEqual(second.body, first.body);
  await request();
  assert.equal(reads, 1);

  now += 16000;
  offline = true;
  const stale = await request();
  assert.equal(stale.headers['X-Mixtape-Source'], 'stored-stale');
  assert.equal(stale.body.title, 'Original');
  now += 300000;
  const expired = await request();
  assert.equal(expired.headers['X-Mixtape-Source'], 'fallback-error');

  offline = false;
  assert.equal((await request('PUT', { ...stored, title: 'New mix' })).statusCode, 200);
  assert.equal((await request()).body.title, 'New mix');
});
