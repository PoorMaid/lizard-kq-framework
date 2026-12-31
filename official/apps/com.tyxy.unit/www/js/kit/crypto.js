function b64(bytes) {
  var s = '';
  var a = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (var i = 0; i < a.length; i += 8192) s += String.fromCharCode.apply(null, a.subarray(i, Math.min(i + 8192, a.length)));
  return btoa(s);
}

function unb64(s) {
  var bin = atob(String(s || ''));
  var out = new Uint8Array(bin.length);
  for (var i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

export function randomB64(n) {
  var a = new Uint8Array(n || 16);
  if (window.crypto && crypto.getRandomValues) crypto.getRandomValues(a);
  else for (var i = 0; i < a.length; i++) a[i] = Math.floor(Math.random() * 256);
  return b64(a);
}

export function hasWebCrypto() {
  return !!(window.crypto && crypto.subtle && crypto.subtle.importKey);
}

var K = [
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
  0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
  0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
  0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
  0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
  0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
  0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
  0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
];

function rotr(x, n) {
  return (x >>> n) | (x << (32 - n));
}

export function sha256Bytes(msg) {
  var bytes = msg instanceof Uint8Array ? msg : new Uint8Array(msg);
  var l = bytes.length;
  var withOne = l + 9;
  var total = ((withOne + 63) >> 6) << 6;
  var buf = new Uint8Array(total);
  buf.set(bytes);
  buf[l] = 0x80;
  var bitLen = l * 8;
  buf[total - 4] = (bitLen >>> 24) & 255;
  buf[total - 3] = (bitLen >>> 16) & 255;
  buf[total - 2] = (bitLen >>> 8) & 255;
  buf[total - 1] = bitLen & 255;
  var H = [0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19];
  var W = new Array(64);
  for (var off = 0; off < total; off += 64) {
    for (var i = 0; i < 16; i++) {
      W[i] = (buf[off + i * 4] << 24) | (buf[off + i * 4 + 1] << 16) | (buf[off + i * 4 + 2] << 8) | buf[off + i * 4 + 3];
    }
    for (i = 16; i < 64; i++) {
      var s0 = rotr(W[i - 15], 7) ^ rotr(W[i - 15], 18) ^ (W[i - 15] >>> 3);
      var s1 = rotr(W[i - 2], 17) ^ rotr(W[i - 2], 19) ^ (W[i - 2] >>> 10);
      W[i] = (W[i - 16] + s0 + W[i - 7] + s1) | 0;
    }
    var a = H[0], b = H[1], c = H[2], d = H[3], e = H[4], f = H[5], g = H[6], h = H[7];
    for (i = 0; i < 64; i++) {
      var S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
      var ch = (e & f) ^ (~e & g);
      var t1 = (h + S1 + ch + K[i] + W[i]) | 0;
      var S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
      var maj = (a & b) ^ (a & c) ^ (b & c);
      var t2 = (S0 + maj) | 0;
      h = g; g = f; f = e; e = (d + t1) | 0;
      d = c; c = b; b = a; a = (t1 + t2) | 0;
    }
    H[0] = (H[0] + a) | 0; H[1] = (H[1] + b) | 0; H[2] = (H[2] + c) | 0; H[3] = (H[3] + d) | 0;
    H[4] = (H[4] + e) | 0; H[5] = (H[5] + f) | 0; H[6] = (H[6] + g) | 0; H[7] = (H[7] + h) | 0;
  }
  var out = new Uint8Array(32);
  for (i = 0; i < 8; i++) {
    out[i * 4] = (H[i] >>> 24) & 255;
    out[i * 4 + 1] = (H[i] >>> 16) & 255;
    out[i * 4 + 2] = (H[i] >>> 8) & 255;
    out[i * 4 + 3] = H[i] & 255;
  }
  return out;
}

export function sha256Hex(text) {
  var bytes = typeof TextEncoder !== 'undefined' ? new TextEncoder().encode(String(text)) : unb64(btoa(unescape(encodeURIComponent(String(text)))));
  var h = sha256Bytes(bytes);
  var s = '';
  for (var i = 0; i < h.length; i++) s += ('0' + h[i].toString(16)).slice(-2);
  return s;
}

function hmacSha256(key, msg) {
  var k = key instanceof Uint8Array ? key : new Uint8Array(key);
  if (k.length > 64) k = sha256Bytes(k);
  var ipad = new Uint8Array(64);
  var opad = new Uint8Array(64);
  for (var i = 0; i < 64; i++) {
    var b = i < k.length ? k[i] : 0;
    ipad[i] = b ^ 0x36;
    opad[i] = b ^ 0x5c;
  }
  var inner = sha256Bytes(concat(ipad, msg));
  return sha256Bytes(concat(opad, inner));
}

function concat(a, b) {
  var out = new Uint8Array(a.length + b.length);
  out.set(a);
  out.set(b, a.length);
  return out;
}

function pbkdf2(pass, salt, iter, len) {
  var p = new TextEncoder().encode(pass);
  var out = new Uint8Array(len);
  var blocks = Math.ceil(len / 32);
  for (var i = 1; i <= blocks; i++) {
    var msg = concat(salt, new Uint8Array([(i >>> 24) & 255, (i >>> 16) & 255, (i >>> 8) & 255, i & 255]));
    var u = hmacSha256(p, msg);
    var t = u.slice();
    for (var j = 1; j < iter; j++) {
      u = hmacSha256(p, u);
      for (var x = 0; x < t.length; x++) t[x] ^= u[x];
    }
    out.set(t.subarray(0, Math.min(32, len - (i - 1) * 32)), (i - 1) * 32);
  }
  return out;
}

function keystream(key, nonce, len) {
  var out = new Uint8Array(len);
  var pos = 0;
  var ctr = 0;
  while (pos < len) {
    var c = new Uint8Array([(ctr >>> 24) & 255, (ctr >>> 16) & 255, (ctr >>> 8) & 255, ctr & 255]);
    var block = hmacSha256(key, concat(nonce, c));
    out.set(block.subarray(0, Math.min(32, len - pos)), pos);
    pos += 32;
    ctr++;
  }
  return out;
}

function xor(a, b) {
  var out = new Uint8Array(a.length);
  for (var i = 0; i < a.length; i++) out[i] = a[i] ^ b[i];
  return out;
}

export async function createVaultKey(pass, saltB64, iter) {
  var salt = unb64(saltB64);
  iter = iter || 120000;
  if (hasWebCrypto()) {
    var base = await crypto.subtle.importKey('raw', new TextEncoder().encode(pass), { name: 'PBKDF2' }, false, ['deriveKey']);
    var key = await crypto.subtle.deriveKey(
      { name: 'PBKDF2', salt: salt, iterations: iter, hash: 'SHA-256' },
      base,
      { name: 'AES-GCM', length: 256 },
      false,
      ['encrypt', 'decrypt']
    );
    return { mode: 'gcm', key: key, salt: saltB64, iter: iter };
  }
  var raw = pbkdf2(pass, salt, 24000, 64);
  return { mode: 'hs', enc: raw.subarray(0, 32), mac: raw.subarray(32, 64), salt: saltB64, iter: 24000 };
}

export async function seal(keyObj, text) {
  var data = new TextEncoder().encode(String(text));
  if (keyObj.mode === 'gcm') {
    var iv = new Uint8Array(12);
    crypto.getRandomValues(iv);
    var ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv: iv }, keyObj.key, data));
    return { v: 1, m: 'gcm', iv: b64(iv), ct: b64(ct), salt: keyObj.salt, iter: keyObj.iter };
  }
  var iv2 = unb64(randomB64(16));
  var ct2 = xor(data, keystream(keyObj.enc, iv2, data.length));
  var tag = hmacSha256(keyObj.mac, concat(iv2, ct2)).subarray(0, 16);
  return { v: 1, m: 'hs', iv: b64(iv2), ct: b64(ct2), tag: b64(tag), salt: keyObj.salt, iter: keyObj.iter };
}

export async function open(keyObj, box) {
  var iv = unb64(box.iv);
  var ct = unb64(box.ct);
  if (box.m === 'gcm') {
    var buf = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: iv }, keyObj.key, ct);
    return new TextDecoder().decode(new Uint8Array(buf));
  }
  var tag = hmacSha256(keyObj.mac, concat(iv, ct)).subarray(0, 16);
  var want = unb64(box.tag || '');
  var ok = tag.length === want.length;
  for (var i = 0; ok && i < tag.length; i++) if (tag[i] !== want[i]) ok = false;
  if (!ok) throw new Error('数据校验失败，可能被改动过');
  return new TextDecoder().decode(xor(ct, keystream(keyObj.enc, iv, ct.length)));
}

export function strength(pass) {
  var s = String(pass || '');
  var score = 0;
  if (s.length >= 8) score++;
  if (s.length >= 12) score++;
  if (/[a-z]/.test(s) && /[A-Z]/.test(s)) score++;
  if (/[0-9]/.test(s)) score++;
  if (/[^A-Za-z0-9]/.test(s)) score++;
  if (s.length < 6) score = Math.min(score, 1);
  return Math.min(4, score);
}
