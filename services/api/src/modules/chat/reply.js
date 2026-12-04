// Streams one assistant reply to the app as server-sent events (the format chat-data.js parses):
//   start {message} → delta {text}… → done {message}     or     error {code, message}
// Research mode with web search (Phase 5) adds, before the first delta:
//   status {stage:'searching'} → status {stage:'reading', count} → sources {sources} → status {stage:'writing'}
//   or, when search fails: status {stage:'unavailable'} and a one-line notice as the first delta (chat never breaks).
// Used by send, regenerate and edit (saved to MySQL) and by guest chat (nothing saved).
// Safety layer (modules/safety, ADR 0003), same SSE format:
//   refused input:   start → delta {refusal in the user's language} → done   (no provider call, no search, no quota)
//   self-harm:       the first delta is a supportive message with Nigerian helplines; the model gets care guidance
//   output stopped:  the offending delta is never sent; the provider is cancelled and done carries a safe ending
// Stop: the app closes the request (we abort the provider call and keep the partial reply as 'stopped');
// POST …/stop does the same from another request, even when a different worker holds the stream.
const ai = require('../ai');
const dynamic = require('../ai').dynamic;
const calls = require('../ai').calls;
const limits = require('../ai').limits;
const sseLib = require('../ai').sse;
const webSearch = require('../search');
const tools = require('../tools');
const billing = require('../billing');
const safety = require('../safety');
const skills = require('../skills');
const THOUGHTS_MAX = 20000;   // v0.32.0: characters of a reply's thought process kept
const { SECURITY_HEADERS } = require('../../shared/security-headers');
const log = require('../../shared/logger');

const active = new Map(); // message id -> AbortController (this worker only)

function openStream(res) {
  res.writeHead(200, {
    ...SECURITY_HEADERS,
    'Content-Type': 'text/event-stream; charset=utf-8',
    'Cache-Control': 'no-cache, no-store, no-transform',
    'X-Accel-Buffering': 'no',     // Passenger/nginx: don't buffer the stream
    Connection: 'keep-alive',
  });
  if (res.socket) res.socket.setNoDelay(true);
  // ~2 KB of padding so proxies that buffer small responses start flushing straight away.
  res.write(`: ${' '.repeat(2048)}\n\n`);
  return sseLib.writer(res);
}

/**
 * respond({ req, res, mode, model, language, name, history, counters, store, onOpen(sse)? })
 *   counters: daily-limit counters to charge ([{ subject, limit }], see ai/limits.js countersFor)
 *   store.start()                 -> message object sent in "start" (status 'streaming')
 *   webSearch, searchText, searchPrevious   Research mode: search the web for searchText first (see src/modules/search)
 *   project                       Developer mode: { block } from modules/developer, added to the system context
 *   extraContext                  v0.15.0: the chat's project instructions and files, and the user's memories
 *                                 (chat/extra-context.js), added to the system context
 * store.finish(result) -> final message sent in "done" ({ content, status, error, providerId, providerModel, sources,
 * web })
 *   store.isStopped()             -> optional: true when another request asked to stop this reply
 *   billing                       optional: the credit engine (modules/billing); default when o.routing is unset.
 *                                 Signed-in users reserve credits after the daily limit, settle on a reply, and get
 *                                 them back when nothing was delivered.
 */
async function respond(o) {
  const { req, res, store } = o;
  const guard = o.guard || safety.collector();   // injection flags from files (context.js) and web pages
  const lang = o.language || 'en';
  const meta = { route: o.route || 'chat', mode: o.mode, language: lang, req, db: o.db };
  let stop = null;     // set when the output check fires
  const sse = openStream(res);
  const ctl = new AbortController();
  let finished = false;
  res.on('close', () => { if (!finished) ctl.abort(); });
  const ping = setInterval(() => sse.comment(), 15000);
  let poll = null;
  let message = null;
  let text = '';
  let prefix = '';     // the "web search unavailable" notice, kept at the top of the saved answer
  let web = null;      // { ok, sources, provider, ms, read } when Research mode searched
  let thoughts = '';   // v0.32.0: the skills used and the model's reasoning, shown as the "Thought process"
  const think = (t) => { if (!t || ctl.signal.aborted) return; if (thoughts.length < THOUGHTS_MAX) thoughts += t;
    sse.send('thought', { text: t }); };
  const saved = () => ({ ...(web ? { sources: web.ok ? webSearch.publicSources(web.sources) : [], web: webMeta(web) }
    : {}), ...(thoughts.trim() ? { thoughts: thoughts.trim().slice(0, THOUGHTS_MAX) } : {}) });
  const engine = o.billing || (o.routing ? null : billing);
  let bill = null;     // { requestId, done } once credits are reserved for this reply
  try {
    if (o.onOpen) await o.onOpen(sse);
    message = await store.start();
    active.set(message.id, ctl);
    sse.send('start', { message });
    if (store.isStopped) {
      poll = setInterval(() => { store.isStopped().then(s => { if (s) ctl.abort(); }).catch(() => {}); }, 2000);
    }
    // Safety: moderate the user's message before any provider, search or quota is touched.
    const verdict = await safety.checkInput({ ...meta, text: o.userText != null ? o.userText : o.searchText,
      signal: ctl.signal, settings: o.safetySettings, env: o.safetyEnv, moderationFetch: o.moderationFetch });
    if (verdict.action === 'refuse') {
      finished = true;
      sse.send('delta', { text: verdict.refusal });
      const final = await store.finish({ content: verdict.refusal, status: 'complete' });
      sse.send('done', { message: final });
      return;
    }
    if (verdict.support) { prefix = verdict.support; text = prefix; sse.send('delta', { text: prefix }); }
    const out = safety.streamGuard({ enabled: verdict.enabled });
    // Live routing from the Admin Dashboard (cached ~30 s); routing.js defaults when the database has none.
    const cfg = o.routing || await dynamic.load(o.db);
    const route = cfg.africanLanguages.includes(o.language) ? 'african' : (o.mode || 'general');
    const logCalls = (attempts, code) => { if (!o.routing) calls.record({ mode: o.mode, route, guest: !req.user,
      attempts: attempts || [], code, userId: req.user && req.user.id, plan: bill ? bill.plan : '' }, o.db); };
    if (!ai.isConfigured(cfg)) { logCalls([], 'no_provider'); throw Object.assign(new Error(
      'Colon isn’t connected to an AI provider yet.'), { code: 'no_provider' }); }
    await limits.consumeAll(o.counters, o.db);
    if (engine && req.user) {
      const requestId = `chat:${message.id}`;
      try {
        const r = await engine.reserve({ user: req.user, requestId, feature: 'chat', mode: o.mode || 'general' });
        if (r) bill = { requestId, done: false, plan: r.plan || '' };
      } catch (e) {
        if (e.code === 'quota') { await limits.refundAll(o.counters, o.db); throw e; }
        log.warn('billing_reserve_failed', { err: String(e.message || '').slice(0, 160), code: e.code });
      }
    }
    // Research mode: search and read pages first. Never fatal: on failure the answer streams with a notice.
    if (o.webSearch) {
      web = await searchFirst(o, sse, ctl.signal, cfg);
      // (searchFirst never sends page text to the app; the model gets it fenced and neutralised below.)
      if (web && !web.ok) { prefix += UNAVAILABLE; text = prefix; sse.send('delta', { text: UNAVAILABLE }); }
    }
    // v0.32.0: the bundled skills that fit this message (modules/skills), named first in the thought process
    // 0.41.0: minus the ones the user switched off in Customize › Plugins (o.skillsOff)
    const picked = o.voice || o.skills === false ? [] : skills.pick(o.userText != null ? o.userText : o.searchText,
      { mode: o.mode || 'general', off: o.skillsOff });
    if (picked.length) think(`Using the ${picked.map((s) => s.title).join(' and ')} skill${picked.length > 1 ? 's'
      : ''}.\n\n`);
    let result;
    try {
      const webContext = web
        ? webSearch.contextBlock({ sources: web.sources, failed: !web.ok, now: o.now, guard }) : '';
      // 0.11.5: o.generate = the chat model with browser tools (browser-tools.js), else the plain chain.
      result = await (o.generate || ai.generate)({
        mode: o.mode, language: o.language, model: o.model, name: o.name, signal: ctl.signal, routing: cfg,
        messages: safety.redactMessages(o.history).messages, fetch: o.fetch,
        taskText: o.userText != null ? o.userText : o.searchText, attachments: o.attachments,
        web: Boolean(web && web.ok), voice: Boolean(o.voice), fun: o.fun !== false, personality: o.personality,
        context: [verdict.guidance, webContext, o.project && o.project.block, o.extraContext, skills.block(picked)]
          .filter(Boolean).join('\n\n'),
        timeouts: cfg.hedge ? { ...(o.timeouts || {}), hedge: cfg.hedge } : o.timeouts,
        onThought: think,
        onDelta: (piece) => {
          if (stop) return;
          if ((stop = out.push(piece))) { ctl.abort(); return; }   // never send the piece that tripped the check
          text += piece; sse.send('delta', { text: piece });
        },
      });
      logCalls(result.attempts);
      if (!stop) stop = out.final(result.text);
      if (stop) throw Object.assign(new Error('safety stop'), { name: 'AbortError', providerId: result.providerId,
        model: result.model });
      // 0.11.5: the model used the browser (event browse / browser); a turn that is only a browse keeps no reply.
      if (result.action) sse.send(result.action.event, result.action.data);
    } catch (e) {
      if (e.name !== 'AbortError') logCalls(e.attempts, e.code || 'error');
      if (e.code === 'no_provider' || e.code === 'no_vision' || (e.code === 'provider_down'
        && !e.partial)) await limits.refundAll(o.counters, o.db);
      throw e;
    }
    finished = true;
    if (result.drop && !prefix && store.drop) {
      await store.drop();
      sse.send('done', { message: null, dropped: message.id });
      return;
    }
    const final = await store.finish({ content: prefix + result.text, status: 'complete',
      providerId: result.providerId, providerModel: result.model, ...saved() });
    if (bill) {
      bill.done = true;
      await engine.settle({ user: req.user, requestId: bill.requestId, provider: result.providerId,
        model: result.model, inputTokens: result.usage && result.usage.input,
        outputTokens: result.usage && result.usage.output })
        .catch((err) => log.warn('billing_settle_failed', { err: err.message }));
    }
    sse.send('done', { message: final });
  } catch (e) {
    finished = true;
    if (stop && message) {
      // Output check fired: replace the reply with a safe ending, same done event the app always gets.
      const content = (prefix + safety.messages.stopped(lang)).trim();
      const final = await store.finish({ content, status: 'complete', providerId: e.providerId,
        providerModel: e.model, ...saved() }).catch(() => null);
      if (final) sse.send('done', { message: final });
      await safety.record({ ...meta, stage: 'output', category: stop.category, action: 'stopped', rule: stop.rule },
        { db: o.db });
    } else if (e.name === 'AbortError') {
      const final = message ? await store.finish({ content: e.partialText != null ? prefix + e.partialText : text,
        status: 'stopped', providerId: e.providerId, providerModel: e.model, ...saved() }).catch(() => null) : null;
      if (final) sse.send('done', { message: final });
    } else {
      const known = ['no_provider', 'quota', 'provider_down', 'no_vision'];
      const code = known.includes(e.code) ? e.code : 'provider_down';
      const msg = known.includes(e.code) ? e.message : 'Something went wrong while answering. Please try again.';
      if (!known.includes(e.code)) log.error('chat_reply_failed', { err: e.message, code: e.code });
      if (message) await store.finish({ content: e.partialText != null ? prefix + e.partialText : text,
        status: 'error', error: { code, message: msg }, providerId: e.providerId, providerModel: e.model,
        ...saved() }).catch((err) => log.error('chat_finish_failed', { err: err.message }));
      sse.send('error', { code, message: msg });
    }
  } finally {
    // Credits for a reply that ended any other way: charged when some answer reached the user, else given back.
    if (bill && !bill.done) {
      bill.done = true;
      const delivered = text.length > prefix.length;
      await (delivered ? engine.settle({ user: req.user, requestId: bill.requestId })
        : engine.refund({ user: req.user, requestId: bill.requestId }))
        .catch((err) => log.warn('billing_close_failed', { err: err.message }));
    }
    if (guard.flags.length) await safety.recordInjection(guard.flags, meta).catch(() => {});
    clearInterval(ping); clearInterval(poll);
    if (message) active.delete(message.id);
    sse.end();
  }
}

const UNAVAILABLE =
  '_Web search wasn’t available just now, so this answer comes from Colon’s own knowledge and may be out of date._\n\n';
const webMeta = (w) => ({ ok: Boolean(w.ok), provider: w.provider || null, ms: w.ms || 0, read: w.read || 0 });

// Runs the web search for Research mode and tells the app what is happening.
// -> null (search switched off, or nothing to search for) | { ok:true, sources, … } | { ok:false }
async function searchFirst(o, sse, signal, routing) {
  const impl = o.searchImpl || webSearch;
  const started = Date.now();
  let r;
  try {
    // 0.17.0 (D14): through the tool registry (web_research: guests allowed, no extra credits, timeout).
    r = (await tools.invoke('web_research', { text: String(o.searchText || '').slice(0, 16000),
      previous: String(o.searchPrevious || '').slice(0, 16000), language: o.language || undefined }, {
      user: o.req ? o.req.user || null : undefined, impl, signal,
      options: { routing, db: o.db, cfg: o.searchCfg, fetch: o.searchFetch, modelFetch: o.fetch, now: o.now,
        onStatus: (s) => sse.send('status', s) } })).result;
  } catch (e) {
    if (e.name === 'AbortError' || (signal && signal.aborted)) { const a = new Error('aborted'); a.name = 'AbortError';
      a.partialText = ''; throw a; }
    log.warn('search_failed', { provider: 'all', ms: Date.now() - started, code: e.code || 'error',
      err: String(e.message || '').slice(0, 160) });
    r = { ok: false, ms: Date.now() - started };
  }
  if (!r || r.skipped || r.reason === 'no_query') return null;
  if (r.ok && r.sources && r.sources.length) {
    sse.send('sources', { sources: webSearch.publicSources(r.sources) });
    sse.send('status', { stage: 'writing' });
    return { ok: true, sources: r.sources, provider: r.provider, ms: r.ms, read: r.read };
  }
  sse.send('status', { stage: 'unavailable' });
  return { ok: false, sources: [], ms: r.ms };
}

// Stops a reply streaming in this worker. Returns false when another worker holds it.
function stopLocal(messageId) {
  const ctl = active.get(messageId);
  if (!ctl) return false;
  ctl.abort();
  return true;
}

module.exports = { respond, openStream, stopLocal, UNAVAILABLE, _active: active };
