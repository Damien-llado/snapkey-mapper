// Cookieless event collector: page views, clicks, scroll depth and seen sections, sent by the pages themselves
// (docs/assets/site.js, sendBeacon to /api/event, same origin only). Robots are kept but flagged in column `robot`
// (empty for a visitor), so that reports can leave them out and still count them.
// Stored in the D1 database bound as `events` (schema in lib/events.sql). No IP address and no cookie are stored:
// the visit id is the first 16 hex characters of SHA-256(salt of the day | site | IP | user agent); the salt is random,
// one per day, and deleted after two days, so a visit id cannot be linked to an IP address nor to another day.
// Our own automated tests are flagged test=1: table essais holds the SHA-256 of their IPv4 address or IPv6 /64 prefix (never an address in clear).
const NAMES = new Set(['pageview', 'click', 'scroll', 'seen', 'add']);
const BOTS = /bot|crawl|spider|slurp|headless|lighthouse|preview/i;
// Reasons stored in `robot` (empty = visitor): robot-declare = the user agent says it is a robot; reseau-hebergeur = the visit comes from a
// hosting provider's network (the provider's name goes to `hebergeur`, never the IP address nor the ASN); en-tetes-absents = neither
// Accept-Language nor Sec-Fetch-Site, which browsers send (a script, not a browser).
// Only what the free plan gives a Worker is used: request.cf.asn and request.cf.asOrganization (all plans) and the request headers.
// request.cf.botManagement exists on the free plan but carries no signal (measured on 2026-12-05: score 99 for curl from a Hetzner server too,
// jsDetection.passed false, verifiedBot false), so no bot score is read.
// Hosting ASNs: AWS 16509 14618, Google Cloud 396982, Microsoft Azure 8075, OVHcloud 16276, Hetzner 24940, DigitalOcean 14061,
// Alibaba Cloud 45102 37963, Tencent Cloud 45090 132203, Akamai Connected Cloud (Linode) 63949, Vultr 20473, Oracle Cloud 31898,
// Contabo 51167, Scaleway 12876, Leaseweb 60781 28753, IONOS 8560. Left out on purpose: Cloudflare (WARP and iCloud Private Relay carry people),
// M247 and other VPN providers, and Google LLC 15169 (its crawlers say so in their user agent).
const DC_ASN = new Set([16509, 14618, 396982, 8075, 16276, 24940, 14061, 45102, 37963, 45090, 132203, 63949, 20473, 31898, 51167, 12876, 60781, 28753, 8560]);
const DC_ORG = /amazon|microsoft|azure|ovh|hetzner|digitalocean|alibaba|tencent|linode|vultr|oracle|contabo|scaleway|leaseweb|ionos/i;
function robot(request, ua) {
  const h = request.headers, cf = request.cf || {};
  if (BOTS.test(ua)) return ['robot-declare', ''];
  if (DC_ASN.has(Number(cf.asn)) || DC_ORG.test(String(cf.asOrganization || ''))) return ['reseau-hebergeur', String(cf.asOrganization || '').slice(0, 100)];
  if (!h.get('accept-language') && !h.get('sec-fetch-site')) return ['en-tetes-absents', ''];
  return ['', ''];
}
const cut = (v, n) => (v ? String(v).slice(0, n) : null);
// Arrival hints kept as is for the daily report (never the fragment text nor the full address): fragment = the page was opened
// with a text fragment (#:~:text=, read by the page); googsrc:<v> = parameter Google adds to clicks from its generative AI features
// (United Kingdom); ref:<v> = our own link tag (llms.txt).
const TAG = /^[a-z0-9-]{1,30}$/i;
function hints(b, q) {
  const out = b.frag === 1 ? ['fragment'] : [];
  for (const k of ['googsrc', 'ref']) if (TAG.test(q.get(k) || '')) out.push(k + ':' + q.get(k).toLowerCase());
  return out.join(',');
}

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

// Body of at most MAX bytes, counted while reading: a larger body (declared by Content-Length, or streamed without it)
// is refused before it is held in memory. Throws when the body is missing or too large.
const MAX = 4000;
async function body(request) {
  if (!request.body || Number(request.headers.get('content-length')) > MAX) throw 0;
  const reader = request.body.getReader(), parts = [];
  for (let n = 0; ;) {
    const {done, value} = await reader.read();
    if (done) return new Blob(parts).text();
    if ((n += value.byteLength) > MAX) { await reader.cancel(); throw 0; }
    parts.push(value);
  }
}

export async function collect({request, env}) {
  const db = env.events;
  const h = request.headers, ua = String(h.get('user-agent') || '');
  let origin = null;
  try { origin = new URL(h.get('origin') || '').host; } catch (e) { /* no Origin header */ }
  if (!db || (origin !== new URL(request.url).host && h.get('sec-fetch-site') !== 'same-origin')) return new Response(null, {status: 403});
  let b;
  try { b = JSON.parse(await body(request)); } catch (e) { return new Response(null, {status: 400}); }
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
  await db.prepare('INSERT INTO evenements (ts, jour, site, visite, nom, cible, page, referent, utm_source, utm_medium, utm_campaign, pays, mobile, test, robot, hebergeur, indice) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)').bind(
    now.toISOString(), day, cut(site, 100), visit, name, cut(b.target, 100), cut(page, 300), cut(ref, 200),
    cut(q.get('utm_source'), 60), cut(q.get('utm_medium'), 60), cut(q.get('utm_campaign'), 100),
    cut((request.cf || {}).country, 2), /Mobi|Android/i.test(ua) ? 1 : 0, test, ...robot(request, ua), hints(b, q)).run();
  return new Response(null, {status: 204});
}
