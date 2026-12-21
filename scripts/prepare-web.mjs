import { cp, mkdir, rm } from 'node:fs/promises';
const files = ['index.html', 'manifest.json', 'service-worker.js', 'css', 'js', 'assets'];
const output = new URL('../www', import.meta.url);
await rm(output, { recursive: true, force: true });
await mkdir(output, { recursive: true });
for (const file of files) {
  await cp(new URL(`../${file}`, import.meta.url), new URL(`../www/${file}`, import.meta.url), { recursive: true });
}
console.log('Prepared NEXORA AI Connector Hub web assets for Capacitor.');
