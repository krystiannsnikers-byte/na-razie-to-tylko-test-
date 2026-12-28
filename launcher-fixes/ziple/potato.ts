// Weak PC mode: what the launcher can safely do before the game starts. Everything here can be undone.
import fs from 'fs';
import path from 'path';
import { execFile } from 'child_process';
import { log } from './log';
import type { Hardware } from './perf';

export const wanted = (setting: unknown, hw: Hardware) => (typeof setting === 'boolean' ? setting : hw.ramMb <= 6200 || hw.cores <= 2 || hw.legacyGpu);

const OPTIONS: Record<string, string> = {
  renderDistance: '4', simulationDistance: '5', maxFps: '260', enableVsync: 'false', particles: '2', graphicsMode: '0', fancyGraphics: 'false',
  entityDistanceScaling: '0.5', biomeBlendRadius: '0', mipmapLevels: '0', ao: 'false', entityShadows: 'false', renderClouds: '"false"',
  bobView: 'false', screenEffectScale: '0.0', fovEffectScale: '0.0',
};

export function apply(gameDir: string, on: boolean) {
  const marker = path.join(gameDir, '.ziple-potato'), options = path.join(gameDir, 'options.txt'), before = options + '.ziple-backup';
  if (!on) { // bring back what was there before the mode
    if (fs.existsSync(marker)) { if (fs.existsSync(before)) fs.copyFileSync(before, options); fs.rmSync(marker, { force: true }); }
    return;
  }
  if (!fs.existsSync(marker)) {
    const map = new Map<string, string>();
    if (fs.existsSync(options)) {
      fs.copyFileSync(options, before);
      for (const line of fs.readFileSync(options, 'utf8').split(/\r?\n/)) { const i = line.indexOf(':'); if (i > 0) map.set(line.slice(0, i), line.slice(i + 1)); }
    }
    for (const [k, v] of Object.entries(OPTIONS)) map.set(k, v);
    fs.writeFileSync(options, [...map].map(([k, v]) => `${k}:${v}`).join('\n') + '\n');
    fs.writeFileSync(marker, '1');
  }
  const iris = path.join(gameDir, 'config', 'iris.properties'); // shaders are the most expensive thing on a weak card
  if (fs.existsSync(iris)) fs.writeFileSync(iris, fs.readFileSync(iris, 'utf8').replace(/enableShaders=true/g, 'enableShaders=false'));
}

/** Windows setting "Graphics performance: high" for the game's Java, so laptops use the stronger graphics card. */
export function preferStrongGpu(javaPath: string) {
  if (process.platform !== 'win32' || !/javaw?\.exe$/i.test(javaPath)) return;
  execFile('reg.exe', ['add', 'HKCU\\Software\\Microsoft\\DirectX\\UserGpuPreferences', '/v', path.resolve(javaPath), '/t', 'REG_SZ', '/d', 'GpuPreference=2;', '/f'],
    { windowsHide: true }, (error) => { if (error) log('potato', 'gpu preference: ' + error.message); });
}
