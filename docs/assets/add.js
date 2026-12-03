// "Add to my key": turns /add/?r=<shortcut id> into the link the app reads. The id of a library shortcut is all it carries.
(function () {
  var q = new URLSearchParams(location.search), r = q.get('r') || '';
  var open = document.getElementById('add-open'), missing = document.getElementById('add-missing');
  if (!open || !/^[a-z0-9-]{1,80}$/.test(r)) return; // no shortcut named: the button stays hidden
  // Chrome comes back here with missing=1 when no installed app reads the link
  var back = location.origin + '/add/?r=' + r + '&missing=1';
  open.href = 'intent://add?v=1&r=' + r + '#Intent;scheme=snapkeymapper;package=io.github.damienllado.snapkeymapper;S.browser_fallback_url=' + encodeURIComponent(back) + ';end';
  open.hidden = false;
  if (q.get('missing') && missing) missing.hidden = false;
})();
