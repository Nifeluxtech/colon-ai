/* Colon AI · personalities (0.41.0, Customize › Personality). The ids match the API's list
   (services/api/src/modules/ai/personality.js; tests/unit/personality.test.js checks that). 'default' adapts to the
   user, the way Colon spoke before 0.41.0, so it stays the default. */

var PERSONALITIES = [
  ['default', 'Default', 'Adapts to you: playful when you are, plain when you’re not'],
  ['professional', 'Professional', 'Polished and precise. No slang or jokes'],
  ['friendly', 'Friendly', 'Warm, encouraging and conversational'],
  ['concise', 'Concise', 'The shortest complete answer, no filler'],
  ['playful', 'Playful', 'Witty with Naija flair, still accurate'],
];

function personalityName(id) {
  var p = PERSONALITIES.filter(function (x) { return x[0] === id; })[0];
  return (p || PERSONALITIES[0])[1];
}

export { PERSONALITIES, personalityName };
