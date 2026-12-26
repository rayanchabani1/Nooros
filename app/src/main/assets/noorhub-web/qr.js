/* Zero-dependency offline QR Code SVG generator (Byte mode, ECC Level L, Versions 1..10) */
(function (global) {
  "use strict";

  // Total data codewords & EC codewords per block for ECC Level L (versions 1..10)
  var VER_L = [
    null,
    { data: 19, ec: 7, blocks: [19], align: [] },
    { data: 34, ec: 10, blocks: [34], align: [6, 18] },
    { data: 55, ec: 15, blocks: [55], align: [6, 22] },
    { data: 80, ec: 20, blocks: [80], align: [6, 26] },
    { data: 108, ec: 26, blocks: [108], align: [6, 30] },
    { data: 136, ec: 18, blocks: [68, 68], align: [6, 34] },
    { data: 156, ec: 20, blocks: [78, 78], align: [6, 22, 38] },
    { data: 194, ec: 24, blocks: [97, 97], align: [6, 24, 42] },
    { data: 232, ec: 30, blocks: [116, 116], align: [6, 26, 46] },
    { data: 274, ec: 18, blocks: [68, 68, 69, 69], align: [6, 28, 50] }
  ];

  // GF(256) exp/log tables (primitive poly 0x11d)
  var EXP = new Array(512), LOG = new Array(256);
  (function () {
    var x = 1;
    for (var i = 0; i < 255; i++) {
      EXP[i] = x; LOG[x] = i;
      x <<= 1; if (x & 0x100) x ^= 0x11d;
    }
    for (var j = 255; j < 512; j++) EXP[j] = EXP[j - 255];
  })();
  function gfMul(a, b) { return (a === 0 || b === 0) ? 0 : EXP[LOG[a] + LOG[b]]; }
  function makeArr(len, val) {
    var a = new Array(len);
    for (var i = 0; i < len; i++) a[i] = val;
    return a;
  }

  function rsGenPoly(deg) {
    var p = [1];
    for (var i = 0; i < deg; i++) {
      var np = makeArr(p.length + 1, 0);
      for (var j = 0; j < p.length; j++) {
        np[j] ^= p[j];
        np[j + 1] ^= gfMul(p[j], EXP[i]);
      }
      p = np;
    }
    return p;
  }
  function rsEncode(data, ecLen) {
    var gen = rsGenPoly(ecLen);
    var res = makeArr(ecLen, 0);
    for (var i = 0; i < data.length; i++) {
      var factor = data[i] ^ res[0];
      res.shift(); res.push(0);
      if (factor !== 0) {
        for (var j = 0; j < ecLen; j++) res[j] ^= gfMul(gen[j + 1], factor);
      }
    }
    return res;
  }

  function toUtf8(str) {
    var out = [];
    for (var i = 0; i < str.length; i++) {
      var c = str.charCodeAt(i);
      if (c < 0x80) out.push(c);
      else if (c < 0x800) out.push(0xc0 | (c >> 6), 0x80 | (c & 0x3f));
      else out.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 0x3f), 0x80 | (c & 0x3f));
    }
    return out;
  }

  function bchFormat(fmt) {
    var d = fmt << 10;
    for (var i = 4; i >= 0; i--) {
      if ((d >>> (i + 10)) & 1) d ^= 0x537 << i;
    }
    return ((fmt << 10) | d) ^ 0x5412;
  }

  function bchVersion(ver) {
    var d = ver << 12;
    for (var i = 5; i >= 0; i--) {
      if ((d >>> (i + 12)) & 1) d ^= 0x1f25 << i;
    }
    return (ver << 12) | d;
  }

  function makeQrMatrix(text) {
    var bytes = toUtf8(text);
    var ver = 1;
    while (ver <= 10) {
      var ccBits = ver < 10 ? 8 : 16;
      var maxBytes = Math.floor((VER_L[ver].data * 8 - 4 - ccBits) / 8);
      if (bytes.length <= maxBytes) break;
      ver++;
    }
    if (ver > 10) ver = 10;
    var spec = VER_L[ver];

    var bits = [];
    function pushBits(val, len) {
      for (var i = len - 1; i >= 0; i--) bits.push((val >>> i) & 1);
    }
    pushBits(4, 4); // Byte mode (0100)
    var countBits = ver < 10 ? 8 : 16;
    var usableBytes = bytes.slice(0, Math.floor((spec.data * 8 - 4 - countBits) / 8));
    pushBits(usableBytes.length, countBits);
    for (var b = 0; b < usableBytes.length; b++) pushBits(usableBytes[b], 8);
    var totalBits = spec.data * 8;
    for (var t = 0; t < 4 && bits.length < totalBits; t++) bits.push(0);
    while (bits.length % 8 !== 0) bits.push(0);
    var data = [];
    for (var k = 0; k < bits.length; k += 8) {
      var v = 0;
      for (var m = 0; m < 8; m++) v = (v << 1) | bits[k + m];
      data.push(v);
    }
    var pads = [0xec, 0x11], pi = 0;
    while (data.length < spec.data) { data.push(pads[pi++ % 2]); }

    // Split into RS blocks & interleave
    var blocks = [], ecs = [], pos = 0;
    for (var bi = 0; bi < spec.blocks.length; bi++) {
      var blen = spec.blocks[bi];
      var slice = data.slice(pos, pos + blen);
      pos += blen;
      blocks.push(slice);
      ecs.push(rsEncode(slice, spec.ec));
    }
    var codewords = [];
    var maxB = Math.max.apply(null, spec.blocks);
    for (var c = 0; c < maxB; c++) {
      for (var bb = 0; bb < blocks.length; bb++) if (c < blocks[bb].length) codewords.push(blocks[bb][c]);
    }
    for (var e = 0; e < spec.ec; e++) {
      for (var eb = 0; eb < ecs.length; eb++) codewords.push(ecs[eb][e]);
    }

    var size = ver * 4 + 17;
    var mat = [], isFunc = [];
    for (var r = 0; r < size; r++) {
      mat.push(makeArr(size, 0));
      isFunc.push(makeArr(size, false));
    }
    function setFunc(x, y, val) { mat[y][x] = val ? 1 : 0; isFunc[y][x] = true; }

    function drawFinder(ox, oy) {
      for (var dy = -1; dy <= 7; dy++) {
        for (var dx = -1; dx <= 7; dx++) {
          var x = ox + dx, y = oy + dy;
          if (x < 0 || y < 0 || x >= size || y >= size) continue;
          var on = (dx >= 0 && dx <= 6 && dy >= 0 && dy <= 6) &&
            (dx === 0 || dx === 6 || dy === 0 || dy === 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
          setFunc(x, y, on);
        }
      }
    }
    drawFinder(0, 0);
    drawFinder(size - 7, 0);
    drawFinder(0, size - 7);

    // Timing patterns
    for (var i = 8; i < size - 8; i++) {
      if (!isFunc[6][i]) setFunc(i, 6, i % 2 === 0);
      if (!isFunc[i][6]) setFunc(6, i, i % 2 === 0);
    }

    // Alignment patterns
    var ap = spec.align;
    for (var ai = 0; ai < ap.length; ai++) {
      for (var aj = 0; aj < ap.length; aj++) {
        var cx = ap[ai], cy = ap[aj];
        if (isFunc[cy][cx]) continue;
        for (var dy2 = -2; dy2 <= 2; dy2++) {
          for (var dx2 = -2; dx2 <= 2; dx2++) {
            var dark = Math.max(Math.abs(dx2), Math.abs(dy2)) !== 1;
            setFunc(cx + dx2, cy + dy2, dark);
          }
        }
      }
    }

    // Reserve format info + dark module
    for (var f = 0; f < 9; f++) {
      if (!isFunc[8][f]) setFunc(f, 8, false);
      if (!isFunc[f][8]) setFunc(8, f, false);
    }
    for (var f2 = 0; f2 < 8; f2++) {
      setFunc(size - 1 - f2, 8, false);
      setFunc(8, size - 1 - f2, false);
    }
    setFunc(8, size - 8, true);

    // Version info for ver >= 7
    if (ver >= 7) {
      var vbits = bchVersion(ver);
      for (var vi = 0; vi < 18; vi++) {
        var bit = ((vbits >>> vi) & 1) === 1;
        var a = size - 11 + (vi % 3), b2 = Math.floor(vi / 3);
        setFunc(a, b2, bit);
        setFunc(b2, a, bit);
      }
    }

    // Place data bits (mask 0: (x+y)%2 == 0)
    var cwBits = [];
    for (var wi = 0; wi < codewords.length; wi++) {
      for (var wb = 7; wb >= 0; wb--) cwBits.push((codewords[wi] >>> wb) & 1);
    }
    var idx = 0, up = true;
    for (var col = size - 1; col > 0; col -= 2) {
      if (col === 6) col--;
      for (var step = 0; step < size; step++) {
        var y = up ? (size - 1 - step) : step;
        for (var dx3 = 0; dx3 < 2; dx3++) {
          var x = col - dx3;
          if (!isFunc[y][x]) {
            var db = idx < cwBits.length ? cwBits[idx++] : 0;
            mat[y][x] = db ^ (((x + y) % 2 === 0) ? 1 : 0);
          }
        }
      }
      up = !up;
    }

    // Format bits: ECC Level L = 01, Mask 0 = 000 => (01 << 3) | 000 = 8
    var fb = bchFormat(8);
    for (var fi = 0; fi <= 5; fi++) setFunc(8, fi, ((fb >>> fi) & 1) === 1);
    setFunc(8, 7, ((fb >>> 6) & 1) === 1);
    setFunc(8, 8, ((fb >>> 7) & 1) === 1);
    setFunc(7, 8, ((fb >>> 8) & 1) === 1);
    for (var fi2 = 9; fi2 < 15; fi2++) setFunc(14 - fi2, 8, ((fb >>> fi2) & 1) === 1);
    for (var fi3 = 0; fi3 < 8; fi3++) setFunc(size - 1 - fi3, 8, ((fb >>> fi3) & 1) === 1);
    for (var fi4 = 8; fi4 < 15; fi4++) setFunc(8, size - 15 + fi4, ((fb >>> fi4) & 1) === 1);

    return mat;
  }

  function renderQrSvg(text) {
    var mat = makeQrMatrix(String(text || "http://192.168.1.50:8080/noorhub/index.html"));
    var n = mat.length, quiet = 4, full = n + quiet * 2;
    var rects = [];
    for (var y = 0; y < n; y++) {
      for (var x = 0; x < n; x++) {
        if (mat[y][x]) rects.push('<rect x="' + (x + quiet) + '" y="' + (y + quiet) + '" width="1" height="1"/>');
      }
    }
    return '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + full + ' ' + full +
      '" shape-rendering="crispEdges"><rect width="' + full + '" height="' + full +
      '" fill="#ffffff"/><g fill="#000000">' + rects.join("") + "</g></svg>";
  }

  global.NoorQrSvg = renderQrSvg;
})(window);
