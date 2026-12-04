/* Colon AI · Customize screen (0.41.0): one place to shape Colon, in three grouped cards like the owner's design.
     Plugins      the bundled skills (GET /chat/skills); a sheet switches each on or off (settings key skillsOff)
     Memory       opens #/memory; shows when memory last changed, or Off
     Personality  how Colon talks (settings key personality, lib/personalities.js; applied in the API's prompt)
     Email        Gmail, send only (GET /gmail, PR #76). Until that route answers it says Coming soon
     Calendar, Contacts, Wallet, Passwords, Location: Coming soon (a tap says so)
   Signed-in only, like Memory and Workspace. Data only through ColonChatData. */
import { Colon } from '../../../../packages/ui/js/colon.js';
import { CW } from '../core/cw.js';
import { PERSONALITIES, personalityName } from '../lib/personalities.js';

var C = Colon, icon = C.icon, esc = C.esc;
CW.pages = CW.pages || {};

// [id, title, icon, colour]; colours are the row icons' tints (chat-customize.css draws them in both themes).
var GROUPS = [
  [['plugins', 'Plugins', 'sparkles', 'teal'], ['memory', 'Memory', 'book', 'orange'],
    ['personality', 'Personality', 'smile', 'sky']],
  [['email', 'Email', 'mail', 'slate'], ['calendar', 'Calendar', 'clock', 'blue'],
    ['contacts', 'Contacts', 'users', 'blue'], ['wallet', 'Wallet', 'tabs', 'orange'],
    ['passwords', 'Passwords', 'key', 'violet']],
  [['location', 'Location', 'compass', 'green']],
];
var SOON = ['calendar', 'contacts', 'wallet', 'passwords', 'location'];

// "1 minute ago", "3 hours ago", "2 days ago" (the design's wording), then the date.
function since(d) {
  var t = new Date(d).getTime();
  if (!t) return '';
  var s = Math.max(0, (Date.now() - t) / 1000);
  function n(x, unit) { x = Math.floor(x); return x + ' ' + unit + (x === 1 ? '' : 's') + ' ago'; }
  if (s < 45) return 'Just now';
  if (s < 3600) return n(Math.max(1, s / 60), 'minute');
  if (s < 86400) return n(s / 3600, 'hour');
  if (s < 2592000) return n(s / 86400, 'day');
  return new Date(t).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}

function rowHtml(r) {
  return '<button type="button" class="row cz-row" data-cz="' + r[0] + '"><span class="ico cz-ico cz-' + r[3] + '">'
    + icon(r[2]) + '</span><span class="body"><span class="title">' + esc(r[1]) + '</span></span>'
    + '<span class="cz-val' + (SOON.indexOf(r[0]) >= 0 ? ' soon">Coming soon' : '">') + '</span>'
    + '<span class="chev">' + icon('chev') + '</span></button>';
}

function head() {
  return '<header class="cz-head"><button type="button" class="icon-btn cz-back" data-cz-back aria-label="Back">'
    + icon('left') + '</button><h1 class="cz-title">Customize</h1><span class="cz-sp"></span></header>';
}

CW.pages.customize = function (page) {
  var data = CW.data, st = { settings: null, skills: null, gmail: null };
  page.innerHTML = '<div class="cw-screen cz-screen">' + head() + GROUPS.map(function (g) {
    return '<div class="list cz-group">' + g.map(rowHtml).join('') + '</div>'; }).join('') + '</div>';
  function val(id, text, kind) {
    var el = page.querySelector('[data-cz="' + id + '"] .cz-val');
    if (!el) return;
    el.textContent = text; el.className = 'cz-val' + (kind ? ' ' + kind : '');
  }

  function loadSettings() {
    return data.getSettings().then(function (s) { st.settings = s; val('personality', personalityName(s.personality));
    }).catch(function () { val('personality', personalityName('default')); });
  }
  function loadSkills() {
    if (!data.listSkills) return Promise.resolve();
    return data.listSkills().then(function (r) { st.skills = r.skills || []; showSkills(); })
      .catch(function () { st.skills = null; val('plugins', ''); });
  }
  function showSkills() {
    var on = (st.skills || []).filter(function (s) { return s.on !== false; }).length;
    val('plugins', on + ' added');
  }
  function loadMemory() {
    if (!data.getMemory) return Promise.resolve(val('memory', 'Off'));
    return data.getMemory().then(function (r) {
      var m = r.memory || {}, last = m.changed_at || null;
      (r.memories || []).forEach(function (x) { if (!last || new Date(x.updated_at) > new Date(last))
        last = x.updated_at; });
      val('memory', !m.enabled ? 'Off' : (last && since(last)) || 'On');
    }).catch(function () { val('memory', ''); });
  }
  // Gmail (PR #76): connected -> the address; switched on but not connected -> Set up; anything else (no route yet,
  // not configured, an error) -> Coming soon.
  function loadGmail() {
    if (!data.gmailStatus) return Promise.resolve(val('email', 'Coming soon', 'soon'));
    return data.gmailStatus().then(function (g) {
      st.gmail = g && typeof g === 'object' ? g : null;
      if (st.gmail && st.gmail.connected) val('email', st.gmail.email || 'Connected');
      else if (st.gmail && st.gmail.configured) val('email', 'Set up', 'act');
      else { st.gmail = null; val('email', 'Coming soon', 'soon'); }
    }).catch(function () { st.gmail = null; val('email', 'Coming soon', 'soon'); });
  }

  function save(patch, msg) {
    return data.saveSettings(patch).then(function (s) { st.settings = s; if (CW.applySettings) CW.applySettings(s);
      if (msg) C.toast(msg, 'ok'); return s; });
  }

  function pluginsSheet() {
    if (!st.skills) { C.toast('Plugins didn’t load. Check your connection.', 'bad'); loadSkills(); return; }
    C.sheet('<div class="h2">Plugins</div><p class="small muted cz-lead">Skills Colon uses when they fit your '
      + 'message. Switch off any you don’t want.</p><div class="list cz-sheet-list">' + st.skills.map(function (s) {
      return '<label class="set-row"><span class="body"><span class="title">' + esc(s.title) + '</span>'
        + (s.description ? '<span class="sub cz-desc">' + esc(s.description) + '</span>' : '') + '</span>'
        + '<span class="switch"><input type="checkbox" data-skill="' + esc(s.id) + '"' + (s.on !== false
          ? ' checked' : '') + ' aria-label="' + esc(s.title) + '"><i></i></span></label>';
    }).join('') + '</div>', function (el) {
      el.addEventListener('change', function (e) {
        var box = e.target.closest && e.target.closest('[data-skill]');
        if (!box) return;
        var id = box.getAttribute('data-skill'), skill = st.skills.filter(function (s) { return s.id === id; })[0];
        skill.on = box.checked;
        var off = st.skills.filter(function (s) { return s.on === false; }).map(function (s) { return s.id; });
        save({ skillsOff: off }).then(showSkills).catch(function (err) { skill.on = !box.checked;
          box.checked = skill.on; C.toast(err.message, 'bad'); });
      });
    }, { label: 'Plugins', cls: 'cz-sheet' });
  }

  function personalitySheet() {
    var cur = (st.settings && st.settings.personality) || 'default';
    C.sheet('<div class="h2">Personality</div><p class="small muted cz-lead">How Colon talks to you in every chat.'
      + '</p><div class="list cz-sheet-list" role="radiogroup" aria-label="Personality">'
      + PERSONALITIES.map(function (p) {
        return '<button type="button" class="row cz-pick" role="radio" data-pers="' + p[0] + '" aria-checked="'
          + (p[0] === cur) + '"><span class="body"><span class="title">' + esc(p[1]) + '</span><span class="sub">'
          + esc(p[2]) + '</span></span><span class="cz-tick">' + icon('check') + '</span></button>';
      }).join('') + '</div>', function (el, close) {
      el.addEventListener('click', function (e) {
        var b = e.target.closest && e.target.closest('[data-pers]');
        if (!b) return;
        var id = b.getAttribute('data-pers');
        if (id === cur) { close(); return; }
        save({ personality: id }, 'Personality: ' + personalityName(id) + '.').then(function (s) {
          val('personality', personalityName(s.personality)); close();
        }).catch(function (err) { C.toast(err.message, 'bad'); });
      });
    }, { label: 'Personality', cls: 'cz-sheet' });
  }

  function email() {
    var g = st.gmail;
    if (!g) { C.toast('Coming soon'); return; }
    if (g.connected) { C.go('/settings?s=chat'); return; }   // the Gmail row (PR #76) manages the connection
    data.gmailConnect().then(function (r) {
      var web = function () { window.location.href = r.url; };
      if (C.native.can && C.native.can('openExternal')) C.native.call('openExternal', { url: r.url }).catch(web);
      else web();
    }).catch(function (err) { C.toast(err.message, 'bad'); });
  }

  var ACT = { plugins: pluginsSheet, memory: function () { C.go('/memory'); }, personality: personalitySheet,
    email: email };
  page.querySelector('.cz-screen').addEventListener('click', function (e) {
    if (e.target.closest('[data-cz-back]')) {
      if (history.length > 1) history.back(); else C.go('/settings');
      return;
    }
    var row = e.target.closest('[data-cz]');
    if (!row) return;
    var id = row.getAttribute('data-cz');
    if (SOON.indexOf(id) >= 0 || !ACT[id]) { C.toast('Coming soon'); return; }
    ACT[id]();
  });
  loadSettings(); loadSkills(); loadMemory(); loadGmail();
};

export { since };
