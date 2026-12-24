"""Art for the new cosmetics and keeping the player's mod settings between launches."""
import os, shutil
from pathlib import Path

def patch(path, old, new, count=1):
    p = Path(path)
    s = p.read_text(encoding="utf-8")
    if s.count(old) < count:
        raise SystemExit(f"Nie znaleziono fragmentu w {path}: {old[:60]}")
    p.write_text(s.replace(old, new), encoding="utf-8")

shutil.copy(Path(os.environ["GITHUB_WORKSPACE"]) / "launcher-fixes" / "bkart.ts", "src/bkart.ts")
patch("src/art.ts", "export function storeArtwork(rawId: string, category: string): string {\n",
      "export function storeArtwork(rawId: string, category: string): string {\n const bk = bikiArt(rawId.replace(/[^a-z0-9-]/gi, '')); if (bk) return bk;\n")
art = Path("src/art.ts")
art.write_text("import { bikiArt } from './bkart';\n" + art.read_text(encoding="utf-8"), encoding="utf-8")

patch("src/pages/Store.tsx", "p.id !== 'biki-walk' && ", "")
# 3D models of the new cosmetics: still pictures on the store cards, a rotating model in the preview.
shutil.copy(Path(os.environ["GITHUB_WORKSPACE"]) / "launcher-fixes" / "bk3d.ts", "src/bk3d.ts")
patch("src/preview3d.ts", "export const has3D = (category: string) => ['capes', 'wings', 'animations', 'hats']",
      "export const has3D = (category: string) => ['capes', 'wings', 'animations', 'hats', 'auras']")
patch("src/preview3d.ts", "    try {\n      v.animation = new IdleAnimation();\n",
      "    try {\n      if (category === 'none') bkClear(v);\n      if (bkHas(id)) { await bkDress(THREE, { IdleAnimation, SkinViewer }, v, id, true); return; }\n      v.animation = new IdleAnimation();\n")
patch("src/preview3d.ts", "import * as THREE from 'three';\n", "import * as THREE from 'three';\nimport { bkHas, bkDress, bkClear } from './bk3d';\n")
Path("src/components/ProductImage.tsx").write_text("""import { useEffect, useState } from 'react';
import * as THREE from 'three';
import { SkinViewer, IdleAnimation } from 'skinview3d';
import { storeArtwork } from '../art';
import { bkHas, bkThumb } from '../bk3d';
import { webglOk } from '../webgl';
import defaultSkin from '../assets/default-skin.png?inline';

const SINGULAR: Record<string, string> = { capes: 'cape', wings: 'wings', animations: 'animation', auras: 'aura', accessories: 'accessory', hats: 'hat', bundles: 'bundle' };

// A 3D picture of the cosmetic on a player; the flat drawing is shown until it is ready or without WebGL.
export function ProductImage({ id, category }: { id: string; category: string }) {
  const [shot, setShot] = useState<string | null>(null);
  useEffect(() => {
    let alive = true;
    setShot(null);
    if (webglOk && bkHas(id)) bkThumb(THREE, { SkinViewer, IdleAnimation }, id, defaultSkin).then((url: string) => { if (alive) setShot(url); }).catch(() => {});
    return () => { alive = false; };
  }, [id]);
  return shot
    ? <div className="product-img art bk-shot" aria-hidden><img src={shot} alt="" /></div>
    : <div className="product-img art" aria-hidden dangerouslySetInnerHTML={{ __html: storeArtwork(id, SINGULAR[category] ?? category) }} />;
}
""", encoding="utf-8")

# BIKI MOD is built for several Minecraft versions; each profile gets its own file.
BUILDS = "const BIKI_BUILDS: Record<string, string> = { '1.20': '1.20.1', '1.20.1': '1.20.1', '1.20.3': '1.20.4', '1.20.4': '1.20.4', '1.21': '1.21.1', '1.21.1': '1.21.1' };\n"
M = "electron/mods.ts"
patch(M, "let bikiLatestPromise: Promise<{ version: string; filename: string; bytes: Buffer }> | null = null;\nasync function fetchLatestBikiMod()",
      BUILDS + "const bikiLatest = new Map<string, Promise<{ version: string; filename: string; bytes: Buffer }>>();\nasync function fetchLatestBikiMod(build: string)")
patch(M, r"/^biki-mod-fabric-1\.21\.1-\d+\.\d+\.\d+\.jar$/i.test(String(item.name ?? ''))",
      r"new RegExp('^biki-mod-fabric-' + build.split('.').join('\\.') + '-\\d+\\.\\d+\\.\\d+\\.jar$', 'i').test(String(item.name ?? ''))")
patch(M, "async function resolveBikiMod()", "async function resolveBikiMod(build: string)")
patch(M, "  if (!bikiLatestPromise) bikiLatestPromise = fetchLatestBikiMod();\n  try { return await bikiLatestPromise; }",
      "  let pending = bikiLatest.get(build);\n  if (!pending) { pending = fetchLatestBikiMod(build); bikiLatest.set(build, pending); }\n  try { return await pending; }")
patch(M, "    bikiLatestPromise = null;\n", "    bikiLatest.delete(build);\n    if (build !== '1.21.1') throw error; // the installer only carries the 1.21.1 file\n")
patch(M, "profile.loader !== 'fabric' || !['1.21', '1.21.1'].includes(profile.mcVersion)) return;\n  const latest = await resolveBikiMod();",
      "profile.loader !== 'fabric' || !BIKI_BUILDS[profile.mcVersion]) return;\n  const latest = await resolveBikiMod(BIKI_BUILDS[profile.mcVersion]);")
patch(M, "file.startsWith('biki-mod-fabric-1.21.1-') &&", "file.startsWith('biki-mod-fabric-') &&")
patch(M, "profile.loader === 'fabric' && ['1.21', '1.21.1'].includes(profile.mcVersion);", "profile.loader === 'fabric' && !!BIKI_BUILDS[profile.mcVersion];")
patch(M, "name.startsWith('biki-mod-fabric-1.21.1-') &&", "name.startsWith('biki-mod-fabric-') &&")
patch(M, "!mcVersion || !['1.21', '1.21.1'].includes(mcVersion)) continue;", "!mcVersion || !BIKI_BUILDS[mcVersion]) continue;")

U = "src/pages/Mods.tsx"
patch(U, "['1.21', '1.21.1'].includes(mc)", "['1.20', '1.20.1', '1.20.3', '1.20.4', '1.21', '1.21.1'].includes(mc)")
patch(U, "Fabric 1.21–1.21.1 · Java 21", "Fabric 1.20 · 1.20.1 · 1.20.3 · 1.20.4 · 1.21 · 1.21.1")
patch(U, "'WYMAGA FABRIC 1.21–1.21.1'", "'WYBIERZ FABRIC 1.20–1.21.1'")
patch(U, "'BIKI MOD wymaga Fabric 1.21 lub 1.21.1.'", "'BIKI MOD działa na Fabric 1.20, 1.20.1, 1.20.3, 1.20.4, 1.21 i 1.21.1.'")

# More performance mods (the same family Feather ships); the new cache key installs them on the next launch.
patch("electron/perf.ts", "['sodium', 'lithium', 'ferrite-core', 'modernfix', 'dynamic-fps']",
      "['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix', 'dynamic-fps', 'ebe', 'badoptimizations']")
patch("electron/perf.ts", "['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix'];",
      "['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix', 'dynamic-fps', 'ebe', 'badoptimizations'];")
patch("electron/mods.ts", "key = `${profile.mcVersion}-${profile.loader}`;", "key = `${profile.mcVersion}-${profile.loader}-v2`;")

# The mod config used to be overwritten on every launch, which reset the settings chosen in game.
p = Path("electron/game.ts")
s = p.read_text(encoding="utf-8")
start = s.index("    fs.writeFileSync(path.join(modConfigDir, 'biki-mod.json')")
end = s.index("}, null, 2));", start) + len("}, null, 2));")
s = s[:start] + """    const modConfigFile = path.join(modConfigDir, 'biki-mod.json');
    let saved: Record<string, unknown> = {};
    try { saved = JSON.parse(fs.readFileSync(modConfigFile, 'utf8')) ?? {}; } catch { /* first launch or broken file */ }
    fs.writeFileSync(modConfigFile, JSON.stringify({
      hudEnabled: false,
      showLogo: true,
      performanceEnabled: true,
      performancePreset: 'LOW',
      ...saved,
      apiUrl: api.status().base,
      uuid: account.uuid,
      nickname: account.name
    }, null, 2));""" + s[end:]
p.write_text(s, encoding="utf-8")
print("OK: grafiki kosmetykow i zachowanie ustawien moda")
