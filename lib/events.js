// Cookieless event collector: page views, clicks, scroll depth and seen sections, sent by the pages themselves
// (docs/assets/site.js, sendBeacon to /api/event, same origin only; robots are left out).
// Stored in the D1 database bound as `events` (schema in lib/events.sql). No IP address and no cookie are stored:
// the visit id is the first 16 hex characters of SHA-256(salt of the day | site | IP | user agent); the salt is random,
// one per day, and deleted after two days, so a visit id cannot be linked to an IP address nor to another day.
// Our own automated tests are flagged test=1: table essais holds the SHA-256 of their IPv4 address or IPv6 /64 prefix (never an address in clear).
const NAMES = new Set(['pageview', 'click', 'scroll', 'seen']);
const BOTS = /bot|crawl|spider|slurp|headless|lighthouse|preview/i;
const cut = (v, n) => (v ? String(v).slice(0, n) : null);

async function salt(db, day) {
  let r = await db.prepare('SELECT sel FROM sels WHERE jour = ?').bind(day).first();
  if (r) return r.sel;
  const s = [...crypto.getRandomValues(new Uint8Array(16))].map((b) => b.toString(16).padStart(2, '0')).join('');
  const old = new Date(Date.parse(day) - 2 * 864e5).toISOString().slice(0, 10);
  await db.batch([
    db.prepare('INSERT OR IGNORE INTO sels VALUES (?, ?)').bind(day, s),
    db.prepare('DELETE FROM sels WHERE jour < ?').bind(old),
  ]);
  r = await db.prepare('SELECT sel FROM sels WHERE jour = ?').bind(day).first();
  return r.sel;
}

async function hash(text, bytes = 8) {
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text));
  return [...new Uint8Array(d)].slice(0, bytes).map((b) => b.toString(16).padStart(2, '0')).join('');
}

// IPv4 address as is, IPv6 reduced to its /64 prefix (first four groups, expanded): the key of table essais
function network(ip) {
  if (!ip.includes(':')) return ip;
  const [a, b = ''] = ip.split('::'), l = a ? a.split(':') : [], r = b ? b.split(':') : [];
  const all = [...l, ...Array(Math.max(0, 8 - l.length - r.length)).fill('0'), ...r];
  return all.slice(0, 4).map((g) => parseInt(g || '0', 16).toString(16)).join(':') + '::/64';
}

export async function collect({request, env}) {
  const db = env.events;
  const h = request.headers, ua = String(h.get('user-agent') || '');
  let origin = null;
  try { origin = new URL(h.get('origin') || '').host; } catch (e) { /* no Origin header */ }
  if (!db || (origin !== new URL(request.url).host && h.get('sec-fetch-site') !== 'same-origin')) return new Response(null, {status: 403});
  if (BOTS.test(ua)) return new Response(null, {status: 204});
  let b;
  try { const t = await request.text(); if (t.length > 4000) throw 0; b = JSON.parse(t); } catch (e) { return new Response(null, {status: 400}); }
  if (!b || typeof b !== 'object') return new Response(null, {status: 400});
  const name = String(b.name || '').toLowerCase();
  if (!NAMES.has(name)) return new Response(null, {status: 400});
  let page = null, site = null, q = new URLSearchParams();
  try { const u = new URL(b.url); page = u.pathname; site = u.hostname; q = u.searchParams; } catch (e) { return new Response(null, {status: 400}); }
  if (site !== new URL(request.url).hostname) return new Response(null, {status: 400});
  let ref = null;
  try { if (b.referrer) { const r = new URL(b.referrer); if (r.hostname !== site) ref = r.hostname; } } catch (e) { /* no referrer */ }
  const ip = String(h.get('cf-connecting-ip') || ''), now = new Date(), day = now.toISOString().slice(0, 10);
  const test = ip && await db.prepare('SELECT 1 FROM essais WHERE empreinte = ?').bind(await hash(network(ip), 32)).first() ? 1 : 0;
  const visit = await hash([await salt(db, day), site, ip, ua].join('|'));
  await db.prepare('INSERT INTO evenements VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)').bind(
    now.toISOString(), day, cut(site, 100), visit, name, cut(b.target, 100), cut(page, 300), cut(ref, 200),
    cut(q.get('utm_source'), 60), cut(q.get('utm_medium'), 60), cut(q.get('utm_campaign'), 100),
    cut((request.cf || {}).country, 2), /Mobi|Android/i.test(ua) ? 1 : 0, test).run();
  return new Response(null, {status: 204});
}
