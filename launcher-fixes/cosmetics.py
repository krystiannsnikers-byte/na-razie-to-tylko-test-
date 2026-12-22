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
patch("src/pages/Store.tsx", "has3D(open.category) ?", "has3D(open.category) && !open.id.startsWith('bk-') ?")
patch("src/pages/Wardrobe.tsx", "has3D(pick.category)", "has3D(pick.category) && !pick.id.startsWith('bk-')")
patch("src/pages/Wardrobe.tsx", "i.equipped && has3D(i.category)", "i.equipped && has3D(i.category) && !i.id.startsWith('bk-')")
patch("src/pages/Wardrobe.tsx", "{has3D(p.category) ?", "{has3D(p.category) && !p.id.startsWith('bk-') ?")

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
