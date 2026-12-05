// Small QR code encoder (byte mode, error correction level M, versions 1 to 10), drawn as SVG in the browser:
// nothing is sent to another site. Algorithm after the QR Code generator of Project Nayuki (MIT).
// qrSvg(text) returns an <svg> string, or '' when the text is too long (more than 213 bytes).
var qrSvg = (function () {
  var ECC = [0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26], BLOCKS = [0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5];
  function raw(v) { var r = (16 * v + 128) * v + 64; if (v >= 2) { var n = Math.floor(v / 7) + 2; r -= (25 * n - 10) * n - 55; if (v >= 7) r -= 36; } return r; }
  function mul(x, y) { var z = 0; for (var i = 7; i >= 0; i--) { z = (z << 1) ^ ((z >>> 7) * 0x11d); z ^= ((y >>> i) & 1) * x; } return z; }
  function divisor(d) {
    var r = []; for (var i = 0; i < d; i++) r.push(0); r[d - 1] = 1;
    for (var k = 0, root = 1; k < d; k++) { for (var j = 0; j < d; j++) { r[j] = mul(r[j], root); if (j + 1 < d) r[j] ^= r[j + 1]; } root = mul(root, 2); }
    return r;
  }
  function remainder(data, div) {
    var r = div.map(function () { return 0; });
    data.forEach(function (b) { var f = b ^ r.shift(); r.push(0); div.forEach(function (c, i) { r[i] ^= mul(c, f); }); });
    return r;
  }
  function bytes(s) { return Array.prototype.slice.call(new TextEncoder().encode(s)); }

  return function (text) {
    var data = bytes(text), v = 1, cap;
    for (; v <= 10; v++) { cap = Math.floor(raw(v) / 8) - ECC[v] * BLOCKS[v]; if (4 + (v < 10 ? 8 : 16) + 8 * data.length <= cap * 8) break; }
    if (v > 10) return '';
    // bit stream: byte mode, count, data, terminator, padding
    var bits = [];
    function put(val, n) { for (var i = n - 1; i >= 0; i--) bits.push((val >>> i) & 1); }
    put(4, 4); put(data.length, v < 10 ? 8 : 16); data.forEach(function (b) { put(b, 8); });
    put(0, Math.min(4, cap * 8 - bits.length)); put(0, (8 - bits.length % 8) % 8);
    var cw = []; for (var i = 0; i < bits.length; i += 8) cw.push(parseInt(bits.slice(i, i + 8).join(''), 2));
    for (var p = 0xec; cw.length < cap; p ^= 0xec ^ 0x11) cw.push(p);
    // error correction blocks, interleaved
    var nb = BLOCKS[v], el = ECC[v], tot = Math.floor(raw(v) / 8), ns = nb - tot % nb, sl = Math.floor(tot / nb), div = divisor(el), blocks = [], k = 0;
    for (i = 0; i < nb; i++) { var d = cw.slice(k, k += sl - el + (i < ns ? 0 : 1)), e = remainder(d, div); if (i < ns) d.push(0); blocks.push(d.concat(e)); }
    var all = [];
    for (i = 0; i < blocks[0].length; i++) for (var j = 0; j < nb; j++) if (i !== sl - el || j >= ns) all.push(blocks[j][i]);

    var size = v * 4 + 17, m = [], fn = [];
    for (i = 0; i < size; i++) { m.push([]); fn.push([]); for (j = 0; j < size; j++) { m[i].push(false); fn[i].push(false); } }
    function set(x, y, dark) { m[y][x] = dark; fn[y][x] = true; }
    for (i = 0; i < size; i++) { set(6, i, i % 2 === 0); set(i, 6, i % 2 === 0); }
    [[3, 3], [size - 4, 3], [3, size - 4]].forEach(function (c) {
      for (var dy = -4; dy <= 4; dy++) for (var dx = -4; dx <= 4; dx++) {
        var x = c[0] + dx, y = c[1] + dy, dist = Math.max(Math.abs(dx), Math.abs(dy));
        if (x >= 0 && x < size && y >= 0 && y < size) set(x, y, dist !== 2 && dist !== 4);
      }
    });
    if (v > 1) {
      var na = Math.floor(v / 7) + 2, step = Math.ceil((v * 4 + 4) / (na * 2 - 2)) * 2, pos = [6];
      for (var q = size - 7; pos.length < na; q -= step) pos.splice(1, 0, q);
      pos.forEach(function (ay, a) { pos.forEach(function (ax, b) {
        if ((a === 0 && b === 0) || (a === 0 && b === na - 1) || (a === na - 1 && b === 0)) return;
        for (var dy = -2; dy <= 2; dy++) for (var dx = -2; dx <= 2; dx++) set(ax + dx, ay + dy, Math.max(Math.abs(dx), Math.abs(dy)) !== 1);
      }); });
    }
    function format(mask) {
      var dat = mask, r = dat; // level M: format bits 00
      for (var t = 0; t < 10; t++) r = (r << 1) ^ ((r >>> 9) * 0x537);
      var b = ((dat << 10) | r) ^ 0x5412, bit = function (n) { return ((b >>> n) & 1) === 1; };
      for (var t2 = 0; t2 <= 5; t2++) set(8, t2, bit(t2));
      set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8));
      for (t2 = 9; t2 < 15; t2++) set(14 - t2, 8, bit(t2));
      for (t2 = 0; t2 < 8; t2++) set(size - 1 - t2, 8, bit(t2));
      for (t2 = 8; t2 < 15; t2++) set(8, size - 15 + t2, bit(t2));
      set(8, size - 8, true);
    }
    format(0);
    if (v >= 7) {
      var r = v; for (i = 0; i < 12; i++) r = (r << 1) ^ ((r >>> 11) * 0x1f25);
      var vb = (v << 12) | r;
      for (i = 0; i < 18; i++) { var bt = ((vb >>> i) & 1) === 1, a1 = size - 11 + i % 3, b1 = Math.floor(i / 3); set(a1, b1, bt); set(b1, a1, bt); }
    }
    // data modules, zigzag from the bottom right
    for (var n = 0, right = size - 1; right >= 1; right -= 2) {
      if (right === 6) right = 5;
      for (var vert = 0; vert < size; vert++) for (j = 0; j < 2; j++) {
        var x = right - j, y = ((right + 1) & 2) === 0 ? size - 1 - vert : vert;
        if (!fn[y][x] && n < all.length * 8) { m[y][x] = ((all[n >>> 3] >>> (7 - (n & 7))) & 1) === 1; n++; }
      }
    }
    var MASKS = [function (x, y) { return (x + y) % 2 === 0; }, function (x, y) { return y % 2 === 0; }, function (x) { return x % 3 === 0; },
      function (x, y) { return (x + y) % 3 === 0; }, function (x, y) { return (Math.floor(x / 3) + Math.floor(y / 2)) % 2 === 0; },
      function (x, y) { return x * y % 2 + x * y % 3 === 0; }, function (x, y) { return (x * y % 2 + x * y % 3) % 2 === 0; },
      function (x, y) { return ((x + y) % 2 + x * y % 3) % 2 === 0; }];
    function flip(mk) { for (var y = 0; y < size; y++) for (var x = 0; x < size; x++) if (!fn[y][x] && MASKS[mk](x, y)) m[y][x] = !m[y][x]; }
    function penalty() { // rules of the standard: runs, 2x2 blocks, finder-like patterns, balance
      var s = 0, dark = 0, lines = [];
      for (var y = 0; y < size; y++) { var row = '', col = ''; for (var x = 0; x < size; x++) { row += m[y][x] ? 1 : 0; col += m[x][y] ? 1 : 0; if (m[y][x]) dark++; } lines.push(row, col); }
      lines.forEach(function (l) {
        (l.match(/0{5,}|1{5,}/g) || []).forEach(function (run) { s += run.length - 2; });
        s += 40 * ((l.match(/(?=10111010000|00001011101)/g) || []).length);
      });
      for (y = 0; y < size - 1; y++) for (var x2 = 0; x2 < size - 1; x2++) { var c = m[y][x2]; if (c === m[y][x2 + 1] && c === m[y + 1][x2] && c === m[y + 1][x2 + 1]) s += 3; }
      return s + 10 * Math.floor(Math.abs(dark * 20 - size * size * 10) / (size * size));
    }
    var best = 0, low = Infinity;
    for (var mk = 0; mk < 8; mk++) { flip(mk); format(mk); var pen = penalty(); if (pen < low) { low = pen; best = mk; } flip(mk); }
    flip(best); format(best);
    var path = '', w = size + 8;
    for (y = 0; y < size; y++) for (x = 0; x < size; x++) if (m[y][x]) path += 'M' + (x + 4) + ' ' + (y + 4) + 'h1v1h-1z';
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + w + ' ' + w + '" shape-rendering="crispEdges" role="img" aria-label="QR code">' +
      '<rect width="' + w + '" height="' + w + '" fill="#fff"/><path d="' + path + '" fill="#000"/></svg>';
  };
})();
