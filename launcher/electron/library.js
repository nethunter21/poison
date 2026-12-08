/*
 * Music library shared by every POISON instance: <game root>/music. The game is started with
 * -Dpoison.music=<that folder>, so songs added in the launcher play in 1.7.10, 1.8.9 and 1.21.4.
 * Formats the game can't decode (mp3, m4a, flac, ...) are converted to WAV by the launcher UI.
 */
const fs = require('fs');
const path = require('path');
const lyrics = require('./lyrics');

const PLAYABLE = ['.ogg', '.wav'];
const IMPORTABLE = ['.ogg', '.wav', '.mp3', '.m4a', '.aac', '.flac', '.opus', '.webm', '.wma'];

function list(dir) {
  fs.mkdirSync(dir, { recursive: true });
  return fs.readdirSync(dir)
    .filter((f) => PLAYABLE.includes(path.extname(f).toLowerCase()))
    .map((f) => {
      const file = path.join(dir, f);
      const meta = lyrics.readTags(file);
      return { file, name: f, title: meta.title, artist: meta.artist, duration: meta.duration, size: fs.statSync(file).size, lyrics: lyrics.status(file) };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

/** Unique destination name inside the library. */
function dest(dir, name) {
  const ext = path.extname(name), base = path.basename(name, ext).replace(/[<>:"/\\|?*\x00-\x1f]/g, '_').trim() || 'song';
  let p = path.join(dir, base + ext), i = 2;
  while (fs.existsSync(p)) p = path.join(dir, `${base} (${i++})${ext}`);
  return p;
}

/** Copy playable files in; returns { added: [file], convert: [source paths needing conversion] }. */
function add(dir, sources) {
  fs.mkdirSync(dir, { recursive: true });
  const added = [], convert = [];
  for (const src of sources) {
    const ext = path.extname(src).toLowerCase();
    if (!IMPORTABLE.includes(ext)) continue;
    if (PLAYABLE.includes(ext)) {
      const d = dest(dir, path.basename(src));
      fs.copyFileSync(src, d);
      const lrc = src.replace(/\.[^.]+$/, '.lrc'); // keep a user's own lyrics file
      if (fs.existsSync(lrc)) fs.copyFileSync(lrc, lyrics.lrcPath(d));
      added.push(d);
    } else convert.push(src);
  }
  return { added, convert };
}

/** Save a WAV the UI converted. Tags of the original are passed along for the lyrics lookup. */
function saveConverted(dir, original, wav) {
  const d = dest(dir, path.basename(original).replace(/\.[^.]+$/, '.wav'));
  fs.writeFileSync(d, Buffer.from(wav));
  const lrc = original.replace(/\.[^.]+$/, '.lrc');
  if (fs.existsSync(lrc)) fs.copyFileSync(lrc, lyrics.lrcPath(d));
  return d;
}

function remove(dir, file) {
  const f = path.resolve(file);
  if (path.dirname(f) !== path.resolve(dir)) throw new Error('not in the music library');
  fs.rmSync(f, { force: true });
  fs.rmSync(lyrics.lrcPath(f), { force: true });
}

module.exports = { list, add, saveConverted, remove, PLAYABLE, IMPORTABLE };
