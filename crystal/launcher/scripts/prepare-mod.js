/* Copies the built XX Crystal mod into build/mod so it ships inside the exe. */
const fs = require('fs');
const path = require('path');
const libs = path.join(__dirname, '..', '..', 'mod', 'build', 'libs');
const jar = fs.readdirSync(libs).filter((f) => /^xx-crystal-[\d.]+\.jar$/.test(f)).sort().pop();
if (!jar) throw new Error('Build the mod first: (cd crystal/mod && ./gradlew build)');
fs.mkdirSync(path.join(__dirname, '..', 'build', 'mod'), { recursive: true });
fs.copyFileSync(path.join(libs, jar), path.join(__dirname, '..', 'build', 'mod', 'xx-crystal.jar'));
require('./gen-schema');
console.log('bundled', jar);
// 1.21.5 build of the same client
const libs5 = path.join(__dirname, '..', '..', 'mod-1.21.5', 'build', 'libs');
const jar5 = fs.existsSync(libs5) && fs.readdirSync(libs5).filter((f) => /^xx-crystal-1\.21\.5-[\d.]+\.jar$/.test(f)).sort().pop();
if (!jar5) throw new Error('Build the 1.21.5 mod first: (cd crystal/mod-1.21.5 && ./gradlew build)');
fs.copyFileSync(path.join(libs5, jar5), path.join(__dirname, '..', 'build', 'mod', 'xx-crystal-1.21.5.jar'));
console.log('bundled', jar5);
