/*
 * Song tags + automatic synced lyrics.
 * Reads title/artist/duration from OGG, FLAC, MP3 (ID3v2) and WAV files (or "Artist - Title"
 * file names), then looks the song up on LRCLIB (free, community synced-lyrics database, any
 * language) and saves a matching .lrc next to the song, which the in-game player picks up.
 */
const fs = require('fs');
const path = require('path');

const API = 'https://lrclib.net/api';
const UA = 'POISON-Client/1.6';
// Electron's net.fetch honours the system proxy; plain fetch when run under Node (tests)
const doFetch = (() => { try { const e = require('electron'); return e && e.net && e.net.fetch ? e.net.fetch.bind(e.net) : fetch; } catch { return fetch; } })();

/* ------------------------------------------------------------------ tags */
function vorbisComments(buf, at) {
  const tags = {};
  try {
    let p = at;
    const vlen = buf.readUInt32LE(p); p += 4 + vlen;
    const n = buf.readUInt32LE(p); p += 4;
    for (let i = 0; i < n && p < buf.length; i++) {
      const len = buf.readUInt32LE(p); p += 4;
      const s = buf.toString('utf8', p, p + len); p += len;
      const eq = s.indexOf('=');
      if (eq > 0) tags[s.slice(0, eq).toUpperCase()] = s.slice(eq + 1);
    }
  } catch { /* truncated */ }
  return tags;
}

function readOgg(buf) {
  const out = {};
  const id = buf.indexOf('\x01vorbis', 0, 'latin1');
  const rate = id >= 0 ? buf.readUInt32LE(id + 12) : 0;
  const cm = buf.indexOf('\x03vorbis', 0, 'latin1');
  if (cm >= 0) { const t = vorbisComments(buf, cm + 7); out.title = t.TITLE; out.artist = t.ARTIST; }
  const last = buf.lastIndexOf('OggS', buf.length, 'latin1');
  if (rate && last >= 0) out.duration = Number(buf.readBigUInt64LE(last + 6)) / rate;
  return out;
}

function readFlac(buf) {
  const out = {};
  let p = 4;
  for (let guard = 0; guard < 64 && p + 4 <= buf.length; guard++) {
    const hdr = buf[p], type = hdr & 0x7f, len = buf.readUIntBE(p + 1, 3);
    const d = p + 4;
    if (type === 0) {
      const rate = (buf[d + 10] << 12) | (buf[d + 11] << 4) | (buf[d + 12] >> 4);
      const total = ((buf[d + 13] & 0x0f) * 2 ** 32) + buf.readUInt32BE(d + 14);
      if (rate) out.duration = total / rate;
    } else if (type === 4) {
      const t = vorbisComments(buf, d); out.title = t.TITLE; out.artist = t.ARTIST;
    }
    if (hdr & 0x80) break;
    p = d + len;
  }
  return out;
}

function id3Text(b) {
  const enc = b[0], body = b.subarray(1);
  let s;
  if (enc === 0) s = body.toString('latin1');
  else if (enc === 3) s = body.toString('utf8');
  else if (enc === 2) s = Buffer.from(body).swap16().toString('utf16le');
  else {
    const be = body[0] === 0xfe && body[1] === 0xff;
    const raw = body.subarray(2);
    s = be ? Buffer.from(raw.subarray(0, raw.length & ~1)).swap16().toString('utf16le') : raw.toString('utf16le');
  }
  return s.replace(/\0+$/, '').split('\0')[0].trim();
}

function readMp3(buf) {
  const out = {};
  if (buf.toString('latin1', 0, 3) !== 'ID3') return out;
  const ver = buf[3];
  const syncsafe = (o) => (buf[o] << 21) | (buf[o + 1] << 14) | (buf[o + 2] << 7) | buf[o + 3];
  const end = 10 + syncsafe(6);
  let p = 10;
  while (p + 10 < end && p + 10 < buf.length) {
    const id = buf.toString('latin1', p, p + 4);
    if (!/^[A-Z0-9]{4}$/.test(id)) break;
    const size = ver >= 4 ? syncsafe(p + 4) : buf.readUInt32BE(p + 4);
    const body = buf.subarray(p + 10, p + 10 + size);
    if (id === 'TIT2') out.title = id3Text(body);
    if (id === 'TPE1') out.artist = id3Text(body);
    if (id === 'TLEN') out.duration = (parseInt(id3Text(body), 10) || 0) / 1000 || undefined;
    p += 10 + size;
  }
  return out;
}

function readWav(buf) {
  const out = {};
  let p = 12, byteRate = 0;
  while (p + 8 <= buf.length) {
    const id = buf.toString('latin1', p, p + 4), len = buf.readUInt32LE(p + 4);
    if (id === 'fmt ') byteRate = buf.readUInt32LE(p + 16);
    if (id === 'data' && byteRate) out.duration = len / byteRate;
    if (id === 'LIST' && buf.toString('latin1', p + 8, p + 12) === 'INFO') {
      let q = p + 12;
      while (q + 8 <= p + 8 + len) {
        const k = buf.toString('latin1', q, q + 4), l = buf.readUInt32LE(q + 4);
        const v = buf.toString('utf8', q + 8, q + 8 + l).replace(/\0+$/, '');
        if (k === 'INAM') out.title = v;
        if (k === 'IART') out.artist = v;
        q += 8 + l + (l & 1);
      }
    }
    p += 8 + len + (len & 1);
  }
  return out;
}

/** "Artist - Title (Official Video) [Lyrics]" -> { artist, title } */
function fromName(file) {
  let base = path.basename(file).replace(/\.[^.]+$/, '');
  base = base.replace(/^\d{1,3}[\s._-]+/, '') // track numbers
    .replace(/[([][^)\]]*(official|video|audio|lyric|lyrics|visuali[sz]er|hd|hq|4k|remaster|explicit|clip|текст|клип)[^)\]]*[)\]]/gi, '')
    .replace(/_/g, ' ').replace(/\s+/g, ' ').trim();
  const m = /^(.+?)\s+[-–—]\s+(.+)$/.exec(base);
  return m ? { artist: m[1].trim(), title: m[2].trim() } : { title: base };
}

/** Best-effort tags for any supported file. */
function readTags(file) {
  let tags = {};
  try {
    const fd = fs.openSync(file, 'r');
    const size = fs.fstatSync(fd).size;
    const ext = path.extname(file).toLowerCase();
    // tags live at the start; OGG duration needs the last page too
    const headLen = Math.min(size, ext === '.wav' ? 1 << 20 : 4 << 20);
    const head = Buffer.alloc(headLen);
    fs.readSync(fd, head, 0, headLen, 0);
    if (ext === '.ogg') {
      tags = readOgg(head);
      const tailLen = Math.min(size, 65536);
      const tail = Buffer.alloc(tailLen);
      fs.readSync(fd, tail, 0, tailLen, size - tailLen);
      const t = readOgg(Buffer.concat([head.subarray(0, 4096), tail]));
      if (t.duration) tags.duration = t.duration;
    } else if (ext === '.flac') tags = readFlac(head);
    else if (ext === '.mp3') tags = readMp3(head);
    else if (ext === '.wav') tags = readWav(head);
    fs.closeSync(fd);
  } catch { /* unreadable -> name only */ }
  const n = fromName(file);
  return { title: tags.title || n.title, artist: tags.artist || n.artist || '', duration: tags.duration || 0 };
}

/* ------------------------------------------------------------------ LRCLIB */
async function api(pathAndQuery) {
  const res = await doFetch(API + pathAndQuery, { headers: { 'User-Agent': UA, 'Lrclib-Client': UA } });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`lyrics service answered ${res.status}`);
  return res.json();
}

function pick(list, duration) {
  if (!Array.isArray(list) || !list.length) return null;
  const score = (r) => (r.syncedLyrics ? 0 : 100) + (duration && r.duration ? Math.abs(r.duration - duration) : 30) + (r.instrumental ? 500 : 0);
  return [...list].sort((a, b) => score(a) - score(b))[0];
}

/** Find lyrics for {title, artist, duration}. Returns { synced, plain } or null. */
async function find(meta) {
  const q = (o) => '?' + new URLSearchParams(Object.entries(o).filter(([, v]) => v)).toString();
  let hit = null;
  if (meta.artist && meta.title && meta.duration) {
    hit = await api('/get' + q({ artist_name: meta.artist, track_name: meta.title, duration: Math.round(meta.duration) })).catch(() => null);
  }
  if (!hit || (!hit.syncedLyrics && !hit.plainLyrics)) {
    hit = pick(await api('/search' + q({ track_name: meta.title, artist_name: meta.artist })), meta.duration) || hit;
  }
  if (!hit || (!hit.syncedLyrics && !hit.plainLyrics)) {
    hit = pick(await api('/search' + q({ q: `${meta.artist || ''} ${meta.title}`.trim() })), meta.duration) || hit;
  }
  if (!hit || hit.instrumental) return null;
  return { synced: hit.syncedLyrics || null, plain: hit.plainLyrics || null, title: hit.trackName, artist: hit.artistName };
}

/** Plain (unsynced) lyrics: spread the lines evenly over the song so they still scroll in game. */
function spread(plain, duration) {
  const lines = plain.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const d = duration || lines.length * 3.5;
  const start = d * 0.06, span = d * 0.88;
  const ts = (t) => `[${String(Math.floor(t / 60)).padStart(2, '0')}:${(t % 60).toFixed(2).padStart(5, '0')}]`;
  return '[re:POISON auto-spread]\n' + lines.map((l, i) => ts(start + (span * i) / lines.length) + l).join('\n') + '\n';
}

const lrcPath = (file) => file.replace(/\.[^.]+$/, '.lrc');

/** Status of a song's lyrics file: synced | approx | none */
function status(file) {
  const p = lrcPath(file);
  if (!fs.existsSync(p)) return 'none';
  const head = fs.readFileSync(p, 'utf8').slice(0, 64);
  return head.includes('auto-spread') ? 'approx' : 'synced';
}

/** Fetch + save lyrics for a song file. Returns the new status. */
async function fetchFor(file, meta) {
  meta = meta || readTags(file);
  const r = await find(meta);
  if (!r) return 'none';
  const header = `[ti:${r.title || meta.title}]\n[ar:${r.artist || meta.artist}]\n`;
  if (r.synced) fs.writeFileSync(lrcPath(file), header + r.synced + '\n', 'utf8');
  else fs.writeFileSync(lrcPath(file), header.replace(/^/, '') + spread(r.plain, meta.duration), 'utf8');
  return status(file);
}

module.exports = { readTags, fromName, find, fetchFor, status, lrcPath, spread };
