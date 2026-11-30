// GET /browser/embed?url= (0.40.0): may the web Colon Browser show this page live, inside its frame? The web app
// can't read a cross-origin page's headers, so the server asks for the page (same SSRF-guarded fetch as the
// reader, headers only, body never read) and checks X-Frame-Options and CSP frame-ancestors. Only https pages:
// the web app is https, so an http frame would be blocked as mixed content. Answers are cached for 10 minutes.
const safety = require('../safety');
const search = require('../search');
const net = require('./net');
const { env } = require('./env');

const TIMEOUT_MS = 6000;
const OURS = /(^|[.*])apparatus\.name\.ng$/i;
const cache = new search.reader.Lru(300, 10 * 60 * 1000);

function blocked(hostname) {
  const extra = String(env('BROWSER_READER_BLOCKLIST', '')).split(',');
  return safety.blockedHost(hostname, { extra }).blocked;
}

/** Pure: do these response headers let another site frame the page? */
function frameable(headers) {
  const h = headers || {};
  if (/\b(deny|sameorigin)\b/i.test(String(h['x-frame-options'] || ''))) return false;
  const csp = [].concat(h['content-security-policy'] || []).join(';');
  const m = /(?:^|[;,])\s*frame-ancestors\b([^;,]*)/i.exec(csp);
  if (!m) return true;
  return m[1].trim().split(/\s+/).some((s) => {
    const v = s.replace(/^https?:\/\//i, '').replace(/\/.*$/, '');
    return s === '*' || s === 'https:' || OURS.test(v);
  });
}

/** check(url, { lookup, transport }) -> { url (final), embed, reason? }. Never throws for an unreachable site. */
async function check(raw, o = {}) {
  const u = net.parseUrl(raw); // throws bad_url / blocked_private
  if (blocked(u.hostname)) return { url: u.toString(), embed: false, reason: 'blocked_site' };
  const key = u.toString();
  const hit = cache.get(key);
  if (hit) return hit;
  let res = null;
  try {
    res = await net.fetchPage(key, { timeoutMs: TIMEOUT_MS, maxBytes: 1, lookup: o.lookup, transport: o.transport,
      onHop: async (h) => { if (blocked(h.hostname)) throw Object.assign(new Error('blocked'), { code: 'blocked' }); },
      head: () => true });
  } catch { res = null; }
  let out;
  if (!res) out = { url: key, embed: false, reason: 'unreachable' };
  else if (!/^https:/i.test(res.url)) out = { url: res.url, embed: false, reason: 'not_https' };
  else if (res.status >= 400) out = { url: res.url, embed: false, reason: 'upstream_error' };
  else if (!frameable(res.headers)) out = { url: res.url, embed: false, reason: 'refuses_frames' };
  else out = { url: res.url, embed: true };
  cache.set(key, out);
  return out;
}

module.exports = { check, frameable, cache, TIMEOUT_MS };
