// 0.41.0: Colon's personality (Customize › Personality, chat settings key `personality`). It sets the voice of every
// reply in every mode; Fun (modules/ai/fun.js, a per-device Auto/Off) still decides whether stickers are allowed.
//   default       adapts to the user (Colon before 0.41.0: playful when they are, plain when they are not)
//   professional  polished and precise, no slang or jokes; stickers only to answer a sticker the user sent
//   friendly      warm and encouraging
//   concise       the shortest complete answer; stickers only to answer a sticker the user sent
//   playful       witty with Naija flair (still accurate, still calm on serious topics)
// The default is `default`, so nobody's replies change until they pick something here.
const PERSONALITIES = {
  default: { label: 'Default', rule: '' },
  professional: { label: 'Professional', rule: 'Personality: professional. Be polished, precise and courteous, '
    + 'like a trusted expert. Use clear structure and plain, correct English (or the reply language). No slang, '
    + 'jokes or emoji unless the user asks for them, and no filler or flattery.' },
  friendly: { label: 'Friendly', rule: 'Personality: friendly. Be warm, encouraging and conversational, like a '
    + 'helpful friend who knows the subject. Use the user\'s name now and then if you know it. Stay accurate and '
    + 'to the point; warmth never replaces the answer.' },
  concise: { label: 'Concise', rule: 'Personality: concise. Give the shortest complete answer: lead with it, no '
    + 'preamble, no recap, no filler, short lists over paragraphs. Add detail only when the user asks or it is '
    + 'needed to be correct or safe.' },
  playful: { label: 'Playful', rule: 'Personality: playful. Be witty and lively, with light humour and Naija '
    + 'flair where it fits, and celebrate the user\'s wins. Never let fun make the answer less useful or less '
    + 'accurate, and be calm and kind on serious topics (health, money trouble, grief, safety).' },
};
const IDS = Object.keys(PERSONALITIES);
const DEFAULT = 'default';
// Personalities that keep the tone plain: Fun then only lets Colon answer a sticker the user sent.
const RESERVED = ['professional', 'concise'];

const clean = (id) => (IDS.includes(id) ? id : DEFAULT);
const personalityRule = (id) => PERSONALITIES[clean(id)].rule;
const reserved = (id) => RESERVED.includes(clean(id));

module.exports = { PERSONALITIES, IDS, DEFAULT, clean, personalityRule, reserved };
