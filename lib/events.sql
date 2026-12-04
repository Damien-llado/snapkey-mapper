-- Cookieless events (lib/events.js): one row per event, no IP address, no cookie.
-- visite = first 16 hex characters of SHA-256(salt of the day | site | IP | user agent); one random salt per day
-- (table sels), deleted after two days.
CREATE TABLE IF NOT EXISTS evenements (
  ts TEXT NOT NULL,            -- ISO time (UTC), set by the server
  jour TEXT NOT NULL,          -- YYYY-MM-DD (UTC)
  site TEXT NOT NULL,          -- host name of the site
  visite TEXT NOT NULL,        -- anonymous visit id, valid for one day
  nom TEXT NOT NULL,           -- pageview, click, scroll, seen
  cible TEXT,                  -- clicked link (download, github, get, add), scroll depth (25..100), seen element
  page TEXT,                   -- path of the page, without parameters
  referent TEXT,               -- host of the referring site (empty when internal or direct)
  utm_source TEXT, utm_medium TEXT, utm_campaign TEXT,
  pays TEXT,                   -- country code of the visitor, when Zaraz knows it
  mobile INTEGER,              -- 1 when the user agent says mobile
  test INTEGER NOT NULL DEFAULT 0  -- 1 = our own automated tests
);
CREATE INDEX IF NOT EXISTS evenements_jour ON evenements (jour, test);
CREATE TABLE IF NOT EXISTS sels (jour TEXT PRIMARY KEY, sel TEXT NOT NULL);
-- SHA-256 (hex) of the IPv4 address or IPv6 /64 prefix ("2001:db8:0:1::/64") of our own automated tests
CREATE TABLE IF NOT EXISTS essais (empreinte TEXT PRIMARY KEY);
