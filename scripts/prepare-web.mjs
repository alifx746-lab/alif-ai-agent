import { cp, mkdir, rm } from 'node:fs/promises';
const files = ['index.html', 'manifest.json', 'service-worker.js', 'css', 'js', 'assets', 'data'];
await rm(new URL('../www', import.meta.url), { recursive: true, force: true });
await mkdir(new URL('../www', import.meta.url), { recursive: true });
for (const file of files) await cp(new URL(`../${file}`, import.meta.url), new URL(`../www/${file}`, import.meta.url), { recursive: true });
console.log('Prepared www/ web assets for Capacitor.');
