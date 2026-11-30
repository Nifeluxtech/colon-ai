// 0.40.0: GET /browser/embed's header check and fetch (modules/browser/embed.js).
const test = require('node:test');
const assert = require('node:assert/strict');
const embed = require('../../src/modules/browser/embed');

const lookup = async () => [{ address: '93.184.216.34', family: 4 }];
const answer = (headers, status = 200) => async () => ({ status, headers, body: Buffer.alloc(0), truncated: false });

test('frameable reads X-Frame-Options and frame-ancestors', () => {
  assert.equal(embed.frameable({}), true);
  assert.equal(embed.frameable({ 'x-frame-options': 'DENY' }), false);
  assert.equal(embed.frameable({ 'x-frame-options': 'SAMEORIGIN' }), false);
  assert.equal(embed.frameable({ 'content-security-policy': "default-src 'self'; frame-ancestors 'self'" }), false);
  assert.equal(embed.frameable({ 'content-security-policy': "frame-ancestors 'none'" }), false);
  assert.equal(embed.frameable({ 'content-security-policy': 'frame-ancestors *' }), true);
  assert.equal(embed.frameable({ 'content-security-policy': 'frame-ancestors https://*.apparatus.name.ng' }), true);
  assert.equal(embed.frameable({ 'content-security-policy': "script-src 'self'" }), true);
});

test('check answers embed true, refuses_frames and not_https', async () => {
  embed.cache.clear();
  let r = await embed.check('https://a.example/', { lookup, transport: answer({}) });
  assert.deepEqual(r, { url: 'https://a.example/', embed: true });
  r = await embed.check('https://b.example/', { lookup, transport: answer({ 'x-frame-options': 'deny' }) });
  assert.equal(r.embed, false); assert.equal(r.reason, 'refuses_frames');
  r = await embed.check('http://c.example/', { lookup, transport: answer({}) });
  assert.equal(r.reason, 'not_https');
  r = await embed.check('https://d.example/', { lookup, transport: async () => { throw new Error('x'); } });
  assert.equal(r.reason, 'unreachable');
});

test('check refuses private addresses', async () => {
  await assert.rejects(embed.check('http://localhost/'), (e) => e.code === 'blocked_private');
});
