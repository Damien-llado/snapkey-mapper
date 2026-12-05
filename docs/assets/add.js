// "Add to my key": opens the app on a shortcut of its library. Loaded by the app guides (buttons a.add) and by /add/.
// Android browser (not an in-app WebView): the button itself is the intent link, one tap; Chrome comes back to
// /add/?r=<id>&missing=1 when no installed app reads it. Computer: /add/ shows a QR code of the same page for the phone.
// Usage is counted without cookie through /api/event (name "add"): tap, opened, missing, qr, from_qr, install.
(function () {
  var ID = /^[a-z0-9-]{1,80}$/, PKG = 'io.github.damienllado.snapkeymapper';
  var ua = navigator.userAgent, android = /Android/i.test(ua), webview = /; wv\)/.test(ua);
  function send(target) {
    if (location.protocol !== 'https:') return; // local copies have no /api/event
    var b = JSON.stringify({ name: 'add', target: target, url: location.href, referrer: document.referrer });
    try { if (navigator.sendBeacon && navigator.sendBeacon('/api/event', b)) return; } catch (e) {}
    fetch('/api/event', { method: 'POST', body: b, keepalive: true }).catch(function () {});
  }
  function intent(r) {
    var back = location.origin + '/add/?r=' + r + '&missing=1';
    return 'intent://add?v=1&r=' + r + '#Intent;scheme=snapkeymapper;package=' + PKG + ';S.browser_fallback_url=' + encodeURIComponent(back) + ';end';
  }
  // A tap: the page going to the background within 3 s is a hint that the app opened (Chrome also hides the page when it
  // follows the fallback: the daily report drops an "opened" followed by "missing" in the same visit)
  function tapped() {
    send('tap');
    var t = Date.now();
    function hid() { document.removeEventListener('visibilitychange', hid); if (document.hidden && Date.now() - t < 3000) send('opened'); }
    document.addEventListener('visibilitychange', hid);
    setTimeout(function () { document.removeEventListener('visibilitychange', hid); }, 3000);
  }

  // App guides: one tap from the shortcut itself on an Android browser
  document.querySelectorAll('a.add').forEach(function (a) {
    var r = new URL(a.href, location.href).searchParams.get('r') || '';
    if (!ID.test(r)) return;
    if (android && !webview) a.href = intent(r);
    a.addEventListener('click', function () { if (android && !webview) tapped(); else send('page'); });
  });

  // /add/
  var q = new URLSearchParams(location.search), r = q.get('r') || '';
  var open = document.getElementById('add-open'), missing = document.getElementById('add-missing'), qr = document.getElementById('add-qr');
  if (!open || !ID.test(r)) return; // no shortcut named: the button stays hidden
  if (q.get('src') === 'qr') send('from_qr');
  if (q.get('missing')) { send('missing'); if (missing) missing.hidden = false; }
  document.querySelectorAll('a[href^="/download"]').forEach(function (a) { a.addEventListener('click', function () { send('install'); }); });
  if (android) {
    open.href = intent(r);
    open.hidden = false;
    open.addEventListener('click', tapped);
    return;
  }
  if (!qr || !matchMedia('(pointer: fine)').matches) return; // phone without Android: the help below says what works
  // Computer: QR code of this page (without missing=1), drawn here by assets/qr.js, nothing sent elsewhere
  var url = location.origin + '/add/?r=' + r + '&src=qr', s = document.createElement('script');
  s.src = '/assets/qr.js?v=1';
  s.onload = function () {
    qr.querySelector('.ad-qr-img').innerHTML = qrSvg(url); // r is checked above: only [a-z0-9-] reaches the SVG
    qr.querySelector('.ad-qr-url').textContent = url;
    qr.hidden = false;
    send('qr');
  };
  document.head.appendChild(s);
})();
