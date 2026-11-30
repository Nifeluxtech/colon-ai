/* ColonBrowser · web live view (0.40.0). On the web, pages open live in a frame when the site allows it
   (GET /browser/embed checks its X-Frame-Options and CSP frame-ancestors); YouTube videos open in YouTube's own
   embed player. Sites that refuse frames, Saga's own browsing and the Reader view button keep the reader. A one-time
   notice per visit says the Colon Browser app gives the full experience. Never used inside the Android app. */

import { Colon } from '../colon.js';
import { ColonURL } from '../url.js';
import { withTimeout } from './data-common.js';

var C = Colon, U = ColonURL, icon = C.icon, esc = C.esc;
var NOTICE = 'colon.appNotice.shown';

// Pure: the 11-character YouTube video id in a watch, shorts, live, embed or youtu.be link ('' when none).
function youtubeId(url) {
  var u; try { u = new URL(url); } catch (e) { return ''; }
  var h = u.hostname.toLowerCase(), id = '', m;
  if (h === 'youtu.be') id = u.pathname.slice(1).split('/')[0];
  else if (/(^|\.)youtube(-nocookie)?\.com$/.test(h)) {
    if (u.pathname === '/watch') id = u.searchParams.get('v') || '';
    else if ((m = /^\/(?:shorts|embed|live|v)\/([^/?#]+)/.exec(u.pathname))) id = m[1];
  }
  return /^[A-Za-z0-9_-]{11}$/.test(id) ? id : '';
}
// Pure: YouTube's embed player for a video link, keeping a start time (t=90 or t=90s); '' for other pages.
function embedUrl(url) {
  var id = youtubeId(url); if (!id) return '';
  var t = 0; try { t = parseInt(new URL(url).searchParams.get('t') || '', 10) || 0; } catch (e) { t = 0; }
  return 'https://www.youtube.com/embed/' + id + '?autoplay=1&playsinline=1&rel=0' + (t > 0 ? '&start=' + t : '');
}
// Pure: live view applies to people browsing on the web, not Saga, not the reader button, not inside the app.
function useLive(inShell, settings, o) {
  return !inShell && !(o && (o.by === 'ai' || o.reader)) && !(settings && settings.webView === 'reader');
}

function notifyApp() {
  try { if (sessionStorage.getItem(NOTICE) === '1') return; sessionStorage.setItem(NOTICE, '1'); }
  catch (e) { /* private mode: show it anyway */ }
  var link = C.native.browserAppLink(typeof navigator !== 'undefined' ? navigator.userAgent : '');
  C.toast('For a better experience, use the Colon Browser app.', '', { label: 'Get the app', fn: function () {
    window.open(link, '_blank', 'noopener'); } });
}

// The page object for a live page, or null when the site can't be framed (the caller then uses the reader).
function livePage(url, signal) {
  var yt = embedUrl(url);
  if (yt) return Promise.resolve({ url: url, title: 'YouTube video', frame: yt, source: 'youtube.com' });
  if (!/^https:/i.test(url)) return Promise.resolve(null);
  var t = withTimeout(signal, 8000);
  var stop = new Promise(function (_r, reject) { t.signal.addEventListener('abort', function () {
    reject(Object.assign(new Error('aborted'), { name: 'AbortError' })); }); });
  return Promise.race([C.api('/browser/embed?url=' + encodeURIComponent(url)), stop]).then(function (d) {
    t.done(); if (!d || !d.embed) return null;
    var final = d.url || url;
    return { url: final, title: U.displayUrl(final), frame: final, source: U.hostOf(final) };
  }, function (e) { t.done(); if (signal && signal.aborted) throw e; return null; });
}

// The live page: the app bar, a slim bar (Reader view, Original) and the frame.
function frameHtml(p, promptHtml) {
  return '<div class="cb-frame-wrap">' + promptHtml + '<div class="cb-frame-bar"><span class="badge">'
    + icon('globe') + 'Live view</span><span class="tiny muted cb-ellipsis">' + esc(p.source || U.hostOf(p.url))
    + '</span><button class="btn xs ghost" type="button" data-a="reader">' + icon('reader') + 'Reader view</button>'
    + '<a class="btn xs ghost" href="' + esc(p.url) + '" target="_blank" rel="noopener noreferrer">' + icon('external')
    + 'Original</a></div><iframe class="cb-frame" src="' + esc(p.frame) + '" title="' + esc(p.title || p.url)
    + '" sandbox="allow-scripts allow-same-origin allow-forms allow-popups allow-popups-to-escape-sandbox '
    + 'allow-presentation" allow="autoplay; encrypted-media; fullscreen; picture-in-picture; clipboard-write" '
    + 'allowfullscreen referrerpolicy="strict-origin-when-cross-origin" loading="eager"></iframe></div>';
}

// ctx.openPage(url, o, signal): live view when it applies and the site allows it, else the reader.
function installFrame(ctx) {
  ctx.openPage = function (url, o, signal) {
    if (!useLive(C.native.isShell(), ctx.settings, o)) return ctx.data.fetchPage(url, { signal: signal });
    return livePage(url, signal).then(function (p) {
      if (p) { notifyApp(); return p; }
      return ctx.data.fetchPage(url, { signal: signal });
    });
  };
  ctx.readerView = function () { ctx.load(ctx.active().url, { reader: true }).catch(function () {}); };
}

export { embedUrl, frameHtml, installFrame, livePage, useLive, youtubeId };
