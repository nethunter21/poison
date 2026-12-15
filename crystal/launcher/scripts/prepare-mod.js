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
