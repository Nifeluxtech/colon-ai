// Skills (v0.32.0): picks the bundled skills that fit a message and turns them into prompt text.
//   pick(text, { mode, max }) -> [{ id, title, pack }]   the best matches, strongest first (max 2 by default)
//   block(picked)             -> text for the model's context (each skill's guidance, capped), '' when none
//   list()                    -> every skill with its title, description, source and licence (GET /chat/skills)
//   ids()                     -> every skill id (Customize › Plugins validates the user's switches with it)
// Matching is by words only (no extra model call), so it costs nothing and adds no wait. "use the <title> skill"
// or "/skill <id>" picks one by name. Skill files are read once and cached.
const fs = require('fs');
const path = require('path');
const { SKILLS, SOURCES } = require('./catalog');

const DIR = path.join(__dirname, 'vendor');
const CAP = 6000;          // characters of one skill's guidance in a prompt
const cache = new Map();
// v0.32.1: lines written for coding agents (announce the skill, call a sub-skill, save files, git worktrees) are
// dropped, so a chat reply never copies them.
const AGENT_ONLY = new RegExp('announce at start|required sub-skill|for agentic workers|superpowers:'
  + '|save (plans|specs?) to|worktree', 'i');

function read(s) {
  if (cache.has(s.id)) return cache.get(s.id);
  let raw = '';
  try { raw = fs.readFileSync(path.join(DIR, s.pack, s.id, 'SKILL.md'), 'utf8'); } catch { raw = ''; }
  const fm = /^---\n([\s\S]*?)\n---\n?/.exec(raw);
  const desc = fm ? ((/^description:\s*(.*)$/m.exec(fm[1]) || [])[1] || '').replace(/^["']|["']$/g, '') : '';
  const body = (fm ? raw.slice(fm[0].length) : raw).split('\n').filter((l) => !AGENT_ONLY.test(l)).join('\n');
  const out = { description: desc.trim(), body: body.trim() };
  cache.set(s.id, out);
  return out;
}

const norm = (x) => String(x || '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();

function named(text) {
  const t = norm(text);
  return SKILLS.filter((s) => t.includes(`skill ${norm(s.id)}`) || t.includes(`${norm(s.title)} skill`)
    || t.includes(`${norm(s.id)} skill`));
}

// off (0.41.0): ids the user switched off in Customize › Plugins; never picked, even by name.
function pick(text, { mode = 'general', max = 2, off = [] } = {}) {
  const t = String(text || '');
  if (!t.trim()) return [];
  const skip = new Set(Array.isArray(off) ? off : []);
  const forced = named(t).filter((s) => !skip.has(s.id));
  const scored = SKILLS.filter((s) => s.modes.includes(mode) && !forced.includes(s) && !skip.has(s.id)).map((s) => {
    const hits = t.match(new RegExp(s.words.source, 'gi'));
    return { s, n: hits ? hits.length : 0 };
  }).filter((x) => x.n > 0).sort((a, b) => b.n - a.n);
  return [...forced, ...scored.map((x) => x.s)].slice(0, max)
    .map((s) => ({ id: s.id, title: s.title, pack: s.pack }));
}

function block(picked) {
  const parts = (picked || []).map((p) => {
    const s = SKILLS.find((x) => x.id === p.id);
    const body = s ? read(s).body : '';
    if (!body) return '';
    const text = body.length > CAP ? `${body.slice(0, CAP)}\n[...the rest of this skill is left out]` : body;
    return `--- Skill: ${s.title} (${SOURCES[s.pack].url}, ${SOURCES[s.pack].license}) ---\n${text}`;
  }).filter(Boolean);
  if (!parts.length) return '';
  return ['Guidance for this request. Use its method quietly where it helps the user, in your own words, inside '
    + 'the format you were given. Never announce or name it, never copy its templates, headers or checklists '
    + 'word for word, and fit it to what the user actually asked (a business plan is not a code plan). Keep the '
    + 'reply as long as a chat answer should be. You cannot run its scripts, open its files or call other agents: '
    + 'do that part yourself or tell the user.', ...parts].join('\n\n');
}

function list() {
  return SKILLS.map((s) => ({ id: s.id, title: s.title, description: read(s).description, modes: s.modes,
    source: SOURCES[s.pack].url, license: SOURCES[s.pack].license }));
}

const ids = () => SKILLS.map((s) => s.id);

module.exports = { pick, block, list, ids, CAP };
