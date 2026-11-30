// Backdrop images: seed from quantisation, and the tone layer that makes them recessive.
import { execFileSync } from 'node:child_process';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const cache = new Map();

export function photoSeed(file) {
  if (!cache.has(file)) cache.set(file, JSON.parse(execFileSync('python3', ['-I', path.join(HERE, '..', 'quantise.py'), file]).toString()));
  return cache.get(file);
}

// Tone layer: the palette's backdrop tones over a blurred copy of the image.
// Light: 52 % at the top to 68 % at the bottom. Dark: 70 % to 82 %.
export function photoTone(pal, theme) {
  return theme === 'light'
    ? `linear-gradient(180deg, color-mix(in srgb, ${pal.bdTop} 52%, transparent), color-mix(in srgb, ${pal.bdBottom} 68%, transparent))`
    : `linear-gradient(180deg, color-mix(in srgb, ${pal.bdTop} 70%, transparent), color-mix(in srgb, ${pal.bdBottom} 82%, transparent))`;
}
