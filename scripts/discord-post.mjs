// Posts one message with the channel webhook from the secret DISCORD_UPDATE_WEBHOOK. The URL is never printed.
const url = (process.env.HOOK || '').trim(), text = process.env.TEXT || '', ping = process.env.PING === 'true';
if (!/^https:\/\/(\w+\.)?discord(app)?\.com\/api\/webhooks\/\d+\/[\w-]+$/.test(url)) { console.log('NO WEBHOOK: the secret DISCORD_UPDATE_WEBHOOK is missing or not a webhook link'); process.exit(1); }
const test = process.env.TEST === 'true';
if (!test && (!text.trim() || text.length > 2000)) { console.log('text is empty or longer than 2000 characters: ' + text.length); process.exit(1); }
try {
  const r = test ? await fetch(url) : await fetch(url + '?wait=true', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ content: text, allowed_mentions: { parse: ping ? ['everyone', 'roles'] : [] } }) });
  const j = await r.json().catch(() => ({}));
  console.log(r.status, test ? `webhook "${j.name}" channel ${j.channel_id} guild ${j.guild_id}` : `message ${j.id} channel ${j.channel_id}`, r.ok ? '' : `error ${j.code} ${j.message}`);
  process.exit(r.ok ? 0 : 1);
} catch { console.log('Discord is not reachable'); process.exit(1); }
