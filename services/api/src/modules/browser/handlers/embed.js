// GET /browser/embed?url=: whether the web Colon Browser can show a page live in its frame (modules/browser/embed).
const embed = require('../embed');
const reader = require('../reader');

async function getEmbed(req) {
  const url = req.query.get('url');
  if (!url || url.length > 2048) throw reader.readerError(400, 'bad_url', 'Give an absolute http or https URL.');
  let out;
  try { out = await embed.check(url); } catch (e) {
    throw reader.readerError(e.code === 'blocked_private' ? 403 : 400, e.code || 'bad_url', e.message);
  }
  return [200, out, { 'Cache-Control': 'private, max-age=300' }];
}

module.exports = { getEmbed };
