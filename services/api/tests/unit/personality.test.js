// Unit tests for Customize (0.41.0): the personality in the system prompt (and how it meets Fun), the app's matching
// list, the settings keys (personality, skillsOff) and switched-off skills never being picked.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('fs');
const path = require('path');
const prompts = require('../../src/modules/ai/prompts');
const persona = require('../../src/modules/ai/personality');
const skills = require('../../src/modules/skills');
const { cleanSettings } = require('../../src/modules/chat/handlers/settings');
const { DEFAULT_SETTINGS } = require('../../src/modules/chat/handlers/chat-common');

const APP = path.join(__dirname, '../../../../apps/chat');

test('personality: default adds nothing and keeps the 0.37.0 tone that follows the user', () => {
  const p = prompts.systemPrompt({ mode: 'general' });
  assert.equal(p, prompts.systemPrompt({ mode: 'general', personality: 'default' }));
  assert.doesNotMatch(p, /Personality:/);
  assert.match(p, /Tone: match the user/);
  assert.equal(DEFAULT_SETTINGS.personality, 'default');
  assert.deepEqual(DEFAULT_SETTINGS.skillsOff, []);
});

test('personality: each choice is in the prompt, before the language rule', () => {
  for (const id of persona.IDS.filter((x) => x !== 'default')) {
    const p = prompts.systemPrompt({ mode: 'general', personality: id });
    assert.match(p, new RegExp(`Personality: ${id}\\.`), id);
    assert.ok(p.indexOf('Personality:') < p.indexOf('Reply language:'), id);
    assert.doesNotMatch(p, /Tone: match the user/, id);   // the personality sets the tone itself
  }
});

test('personality: applies in Developer mode and voice, where Fun is off', () => {
  assert.match(prompts.systemPrompt({ mode: 'developer', personality: 'concise' }), /Personality: concise/);
  const v = prompts.systemPrompt({ mode: 'general', voice: true, personality: 'friendly' });
  assert.match(v, /Personality: friendly/);
  assert.doesNotMatch(v, /Stickers:/);
});

test('personality: Professional and Concise only answer a sticker; Playful and Friendly keep Fun', () => {
  for (const id of ['professional', 'concise']) {
    const p = prompts.systemPrompt({ mode: 'general', personality: id });
    assert.match(p, /Only when the user sent a sticker first/, id);
    assert.doesNotMatch(p, /only when the user is playful/, id);
  }
  for (const id of ['playful', 'friendly']) {
    assert.match(prompts.systemPrompt({ mode: 'general', personality: id }), /only when the user is playful/, id);
  }
  // Fun Off still wins: no stickers whatever the personality
  assert.doesNotMatch(prompts.systemPrompt({ mode: 'general', personality: 'playful', fun: false }), /Stickers:/);
});

test('personality: an unknown id falls back to the default', () => {
  assert.equal(persona.clean('pirate'), 'default');
  assert.equal(persona.personalityRule('pirate'), '');
  assert.equal(prompts.systemPrompt({ personality: 'pirate' }), prompts.systemPrompt({}));
});

test('personality: the app offers exactly the API\'s ids', () => {
  const src = fs.readFileSync(path.join(APP, 'src/lib/personalities.js'), 'utf8');
  const ids = [...src.matchAll(/\['([a-z]+)', '[^']+', /g)].map((m) => m[1]);
  assert.deepEqual(ids, persona.IDS);
});

test('settings: personality must be a known id; skillsOff keeps known skill ids once', () => {
  assert.deepEqual(cleanSettings({ personality: 'concise' }), { personality: 'concise' });
  assert.throws(() => cleanSettings({ personality: 'pirate' }));
  const [a, b] = skills.ids();
  assert.deepEqual(cleanSettings({ skillsOff: [a, a, 'nope', b] }), { skillsOff: [a, b] });
  assert.throws(() => cleanSettings({ skillsOff: 'all' }));
});

test('skills: a switched-off skill is never picked, even by name', () => {
  assert.ok(skills.pick('help me brainstorm ideas').some((s) => s.id === 'brainstorming'));
  assert.ok(!skills.pick('help me brainstorm ideas', { off: ['brainstorming'] }).some((s) => s.id === 'brainstorming'));
  assert.ok(!skills.pick('use the brainstorming skill', { off: ['brainstorming'] }).length);
});
