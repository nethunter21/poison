/*
 * Song search + download from free, legal sources (no account needed):
 *   - Internet Archive audio (public domain / Creative Commons / netlabel releases)
 *   - ccMixter (Creative Commons remixes and originals)
 * Playlist import (Spotify / SoundCloud links) only reads the track names from the public page,
 * then looks each one up on the sources above. Nothing is ripped from Spotify, SoundCloud or YouTube.
 */
const fs = require('fs');
const path = require('path');
const { fetchJson, fetchBuffer } = require('./net');

let doFetch = globalThis.fetch;
try { const { net } = require('electron'); if (net && net.fetch) doFetch = (u, o) => net.fetch(u, o); } catch { /* node */ }
const UA = { 'User-Agent': 'XX-Client-Launcher/2.0' };
const fetchText = async (url) => { const r = await doFetch(url, { headers: UA }); if (!r.ok) throw new Error('HTTP ' + r.status); return r.text(); };

const clean = (s) => String(s || '').replace(/\s+/g, ' ').trim();
const norm = (s) => clean(s).toLowerCase().normalize('NFKD').replace(/[̀-ͯ]/g, '').replace(/\(.*?\)|\[.*?\]|feat\..*$|ft\..*$/g, '').replace(/[^\p{L}\p{N} ]/gu, ' ').replace(/\s+/g, ' ').trim();

async function searchArchive(q) {
  const query = `(${q.replace(/[():"]/g, ' ')}) AND mediatype:(audio) AND NOT collection:(podcasts OR radioprograms OR oldtimeradio)`;
  const url = 'https://archive.org/advancedsearch.php?q=' + encodeURIComponent(query) +
    '&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads&fl[]=licenseurl&sort[]=downloads+desc&rows=25&output=json';
  const j = await fetchJson(url, { headers: UA });
  return (j.response && j.response.docs || []).map((d) => ({
    source: 'archive', ref: d.identifier, title: clean(Array.isArray(d.title) ? d.title[0] : d.title) || d.identifier,
    artist: clean(Array.isArray(d.creator) ? d.creator[0] : d.creator), license: d.licenseurl ? 'Creative Commons' : 'Internet Archive',
  }));
}

async function searchCcMixter(q) {
  const j = await fetchJson('https://ccmixter.org/api/query?f=json&limit=15&search_type=all&search=' + encodeURIComponent(q), { headers: UA });
  return (Array.isArray(j) ? j : []).map((u) => {
    const file = (u.files || []).find((f) => /\.mp3$/i.test(f.download_url || '')) || (u.files || [])[0];
    return file && { source: 'ccmixter', ref: file.download_url, title: clean(u.upload_name), artist: clean(u.user_name), license: clean(u.license_name) || 'Creative Commons' };
  }).filter(Boolean);
}

/** Search every source; each result can be passed to download(). */
async function search(q) {
  q = clean(q).slice(0, 120);
  if (!q) return { ok: true, results: [] };
  const settled = await Promise.allSettled([searchArchive(q), searchCcMixter(q)]);
  const results = settled.flatMap((s) => (s.status === 'fulfilled' ? s.value : []));
  // rank: titles that contain every query word first
  const words = norm(q).split(' ').filter(Boolean);
  const score = (r) => { const t = norm(r.artist + ' ' + r.title); return words.filter((w) => t.includes(w)).length / Math.max(1, words.length); };
  results.sort((a, b) => score(b) - score(a));
  const failed = settled.filter((s) => s.status === 'rejected').length;
  return { ok: results.length > 0 || failed < settled.length, results: results.slice(0, 30), message: failed === settled.length ? 'Could not reach the music sources. Check your internet connection.' : '' };
}

/** Pick the best audio file of an Internet Archive item. */
async function archiveFile(id, wantTitle) {
  const meta = await fetchJson('https://archive.org/metadata/' + encodeURIComponent(id), { headers: UA });
  const files = (meta.files || []).filter((f) => /mp3|ogg vorbis|flac/i.test(f.format || '') && !/_sample|64kb/i.test(f.name));
  if (!files.length) throw new Error('No audio file in this item');
  const w = norm(wantTitle);
  files.sort((a, b) => {
    const ma = norm(a.title || a.name).includes(w) ? 0 : 1, mb = norm(b.title || b.name).includes(w) ? 0 : 1;
    if (ma !== mb) return ma - mb;
    const pa = /vbr mp3/i.test(a.format) ? 0 : /mp3/i.test(a.format) ? 1 : 2, pb = /vbr mp3/i.test(b.format) ? 0 : /mp3/i.test(b.format) ? 1 : 2;
    return pa - pb;
  });
  const f = files[0];
  return { url: `https://archive.org/download/${encodeURIComponent(id)}/${f.name.split('/').map(encodeURIComponent).join('/')}`, ext: path.extname(f.name) || '.mp3', size: +f.size || 0 };
}

/** Download a search result into a temp folder; the UI then imports it like a dropped file. */
async function download(item, tmpDir) {
  if (!item || !item.ref) throw new Error('Nothing to download');
  let url, ext = '.mp3';
  if (item.source === 'archive') ({ url, ext } = await archiveFile(item.ref, item.title));
  else if (item.source === 'ccmixter') { url = item.ref; ext = path.extname(new URL(url).pathname) || '.mp3'; }
  else throw new Error('Unknown source');
  if (!/^https:\/\/([a-z0-9-]+\.)*(archive\.org|ccmixter\.org)\//i.test(url)) throw new Error('Blocked download host');
  const buf = await fetchBuffer(url, { headers: UA });
  if (buf.length > 120 * 1024 * 1024) throw new Error('File too large');
  fs.mkdirSync(tmpDir, { recursive: true });
  const name = (item.artist ? item.artist + ' - ' : '') + item.title;
  const file = path.join(tmpDir, name.replace(/[<>:"/\\|?*\x00-\x1f]/g, '_').slice(0, 120) + ext);
  fs.writeFileSync(file, buf);
  return file;
}

/** Read track names from a public Spotify or SoundCloud playlist / album page. */
async function playlist(link) {
  let u;
  try { u = new URL(clean(link)); } catch { throw new Error('Paste a Spotify or SoundCloud link'); }
  const host = u.hostname.replace(/^www\.|^m\./, '');
  if (host === 'open.spotify.com') {
    const m = /\/(playlist|album|track)\/([A-Za-z0-9]+)/.exec(u.pathname);
    if (!m) throw new Error('Not a Spotify playlist, album or track link');
    const html = await fetchText(`https://open.spotify.com/embed/${m[1]}/${m[2]}`);
    const data = /<script id="__NEXT_DATA__" type="application\/json">([\s\S]*?)<\/script>/.exec(html);
    if (!data) throw new Error('Could not read this Spotify page');
    const j = JSON.parse(data[1]);
    const ent = j.props && j.props.pageProps && j.props.pageProps.state && j.props.pageProps.state.data && j.props.pageProps.state.data.entity;
    if (!ent) throw new Error('Could not read this Spotify page');
    const list = ent.trackList || [{ title: ent.name || ent.title, subtitle: (ent.artists || []).map((a) => a.name).join(', ') }];
    return { name: clean(ent.name || ent.title), tracks: list.map((t) => ({ title: clean(t.title), artist: clean(t.subtitle).split(',')[0] })) };
  }
  if (host === 'soundcloud.com' || host === 'on.soundcloud.com') {
    const html = await fetchText(u.href);
    const name = clean((/<meta property="og:title" content="([^"]*)"/.exec(html) || [])[1]);
    const tracks = [];
    // the server-rendered <noscript> list holds every track of a set
    for (const m of html.matchAll(/<article itemprop="track"[\s\S]*?<a itemprop="url" href="\/([^/"]+)\/[^"]*">([^<]*)<\/a>[\s\S]*?<\/article>/g)) tracks.push({ title: decode(m[2]), artist: m[1] });
    if (!tracks.length && name) tracks.push({ title: decode(name), artist: decode(clean((/<meta property="soundcloud:creator" content="([^"]*)"/.exec(html) || [])[1])) });
    if (!tracks.length) throw new Error('Could not read this SoundCloud page');
    return { name: decode(name), tracks };
  }
  throw new Error('Only Spotify and SoundCloud links are supported');
}
const decode = (s) => clean(s).replace(/&amp;/g, '&').replace(/&#x27;|&#39;/g, "'").replace(/&quot;/g, '"').replace(/&lt;/g, '<').replace(/&gt;/g, '>');

/** Best free match for one playlist track, or null. */
async function match(track) {
  const r = await search(`${track.artist} ${track.title}`);
  const want = norm(track.title);
  return r.results.find((x) => norm(x.title).includes(want) || want.includes(norm(x.title))) || null;
}

module.exports = { search, download, playlist, match };
