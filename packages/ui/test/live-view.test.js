// 0.40.0: web live view (packages/ui/js/browser/frame.js): YouTube embed links and when live view applies.
const test = require('node:test');
const assert = require('node:assert/strict');

const mem = {};
global.window = global;
global.localStorage = { getItem: (k) => mem[k] ?? null, setItem: (k, v) => { mem[k] = String(v); } };
global.sessionStorage = { getItem: (k) => mem['s:' + k] ?? null, setItem: (k, v) => { mem['s:' + k] = String(v); } };
global.document = { documentElement: { setAttribute() {}, getAttribute() {} }, createElement: () => ({ style: {} }),
  addEventListener() {}, querySelector() { return null; }, getElementById() { return {}; }, readyState: 'complete',
  head: { appendChild() {} }, body: { appendChild() {} } };
const { embedUrl, youtubeId, useLive, frameHtml } = require('../js/browser/frame.js');

test('YouTube links become the embed player', () => {
  assert.equal(youtubeId('https://www.youtube.com/watch?v=dQw4w9WgXcQ'), 'dQw4w9WgXcQ');
  assert.equal(youtubeId('https://m.youtube.com/shorts/dQw4w9WgXcQ?feature=share'), 'dQw4w9WgXcQ');
  assert.equal(youtubeId('https://youtu.be/dQw4w9WgXcQ?t=42'), 'dQw4w9WgXcQ');
  assert.equal(youtubeId('https://www.youtube.com/'), '');
  assert.equal(youtubeId('https://notyoutube.com/watch?v=dQw4w9WgXcQ'), '');
  assert.equal(embedUrl('https://youtu.be/dQw4w9WgXcQ?t=42'),
    'https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1&playsinline=1&rel=0&start=42');
  assert.equal(embedUrl('https://en.wikipedia.org/wiki/Lagos'), '');
});

test('live view: people on the web only, not Saga, the reader button, the app or the Reader setting', () => {
  assert.equal(useLive(false, { webView: 'live' }, {}), true);
  assert.equal(useLive(false, {}, {}), true);
  assert.equal(useLive(true, { webView: 'live' }, {}), false);
  assert.equal(useLive(false, { webView: 'live' }, { by: 'ai' }), false);
  assert.equal(useLive(false, { webView: 'live' }, { reader: true }), false);
  assert.equal(useLive(false, { webView: 'reader' }, {}), false);
});

test('the frame is sandboxed and allows video', () => {
  const h = frameHtml({ url: 'https://a.example/', frame: 'https://a.example/', title: 'A' }, '');
  assert.match(h, /<iframe class="cb-frame" src="https:\/\/a\.example\/"/);
  assert.match(h, /sandbox="allow-scripts allow-same-origin/);
  assert.match(h, /allow="autoplay; encrypted-media; fullscreen/);
  assert.match(h, /data-a="reader"/);
});
