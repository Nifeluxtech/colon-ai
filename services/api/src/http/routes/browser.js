// Colon Browser (Phase 8): route wiring only. Handlers: modules/browser/handlers/*. Contract:
// docs/phase8-backend-contract.md.
// Reader: switch and guest gate first (501 not_enabled / 401), then rate limits: signed in 30 a minute and 500 a
// day per user; guests (BROWSER_READER_GUESTS=on) 60 a minute per IP and only from the Colon apps' own origins.
// A 429 carries retry_after (seconds) and Retry-After. Session and history need a signed-in user.
// /browser/agent (Phase 9): Saga's browsing tasks on the phone (modules/saga).
const Router = require('../router');
const { requireUser } = require('../../modules/auth').guards;
const { hit, perUser } = require('../middleware/ratelimit');
const { guestOrigin } = require('../middleware/origin');
const h = require('../../modules/browser').handlers;
const saga = require('../../modules/saga');

// hit() with the contract's 429 shape: { error: 'rate_limited', message, retry_after }.
async function limited(bucket, max, windowSec) {
  try { await hit(bucket, max, windowSec); } catch (e) {
    if (e.code !== 'rate_limited') throw e;
    throw Object.assign(new Error('Too many pages at once. Wait a moment and try again.'), { status: 429,
      code: 'rate_limited', extra: { retry_after: windowSec }, headers: { 'Retry-After': String(windowSec) } });
  }
}

const perReader = async (req) => {
  if (req.user) {
    await limited(`reader:u${req.user.id}`, 30, 60);
    return limited(`reader-day:u${req.user.id}`, 500, 86400);
  }
  guestOrigin(req);
  return limited(`reader-guest:${req.ip}`, 60, 60);
};

const perEmbed = async (req) => {
  if (req.user) return limited(`embed:u${req.user.id}`, 60, 60);
  guestOrigin(req);
  return limited(`embed-guest:${req.ip}`, 60, 60);
};

const r = new Router();
r.get('/browser/fetch', h.reader.gate, perReader, h.reader.getFetch);
// 0.40.0: can the web browser show this page live in its frame? Headers only, so a looser limit.
r.get('/browser/embed', h.reader.gate, perEmbed, h.embed.getEmbed);

r.get('/browser/session', requireUser, perUser('browser-session-read', 600, 3600), h.session.getSession);
// A session with 30 tabs and their back/forward stacks can pass the default 64 KB JSON cap.
r.put('/browser/session', { bodyLimit: 512 * 1024 }, requireUser, perUser('browser-session', 1200, 3600),
  h.session.putSession);
r.delete('/browser/session', requireUser, perUser('browser-session', 1200, 3600), h.session.deleteSession);
r.get('/browser/sessions', requireUser, perUser('browser-session-read', 600, 3600), h.session.listSessions);

r.get('/browser/history', requireUser, perUser('browser-history-read', 600, 3600), h.history.listHistory);
r.post('/browser/history', requireUser, perUser('browser-history', 2000, 3600), h.history.addHistory);
r.delete('/browser/history/:id', requireUser, perUser('browser-history', 2000, 3600), h.history.removeHistory);
r.delete('/browser/history', requireUser, perUser('browser-history', 2000, 3600), h.history.clearHistory);

// Saga browser automation (Phase 9): tasks run on the user's phone; starting one is limited per hour.
const t = saga.handlers.tasks;
const perTask = perUser('saga-task', saga.runner.settings().tasksPerHour, 3600);
r.post('/browser/agent', requireUser, t.gate, perTask, t.postTask);
r.get('/browser/agent', requireUser, t.listTasks);
r.get('/browser/agent/:id', requireUser, perUser('saga-read', 3600, 3600), t.getTask);
r.post('/browser/agent/:id/stop', requireUser, t.stopTask);
// 0.11.0: messages while a task runs; scheduled browsing; saved routines.
r.post('/browser/agent/:id/guide', requireUser, perUser('saga-guide', 120, 3600), t.guideTask);
const pl = saga.handlers.plans;
const perPlan = perUser('saga-plan', 120, 3600);
r.get('/browser/schedules', requireUser, pl.listSchedules);
r.post('/browser/schedules', requireUser, t.gate, perPlan, pl.createSchedule);
r.patch('/browser/schedules/:id', requireUser, perPlan, pl.patchSchedule);
r.delete('/browser/schedules/:id', requireUser, perPlan, pl.deleteSchedule);
r.post('/browser/schedules/:id/run', requireUser, t.gate, perPlan, pl.runSchedule);
r.get('/browser/routines', requireUser, pl.listRoutines);
r.post('/browser/routines', requireUser, perPlan, pl.createRoutine);
r.delete('/browser/routines/:id', requireUser, perPlan, pl.deleteRoutine);

module.exports = r;
