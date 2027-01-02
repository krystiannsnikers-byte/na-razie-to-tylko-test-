"""Ziple Client: rename, green look, mod search, profiles and weak PC mode. Runs on the unpacked launcher, after all other patches."""
import json, os, re, shutil, sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from green import recolor

def edit(file, old, new, count=1):
    p = Path(file)
    s = p.read_text(encoding='utf-8-sig')
    if old not in s:
        raise SystemExit(f'ziple: brak fragmentu w {file}: {old[:80]!r}')
    p.write_text(s.replace(old, new, count), encoding='utf-8')

def regex(file, pattern, new):
    p = Path(file)
    s, n = re.subn(pattern, lambda m: new, p.read_text(encoding='utf-8-sig'), count=1, flags=re.S)
    if not n:
        raise SystemExit(f'ziple: brak wzorca w {file}: {pattern[:80]}')
    p.write_text(s, encoding='utf-8')

shutil.copy(HERE / 'instances.ts', 'electron/instances.ts')
shutil.copy(HERE / 'potato.ts', 'electron/potato.ts')
shutil.copy(HERE / 'Mods.tsx', 'src/pages/Mods.tsx')
shutil.copy(HERE / 'Home.tsx', 'src/pages/Home.tsx')

# ---- mods.ts: data packs, categories, named profiles, local .mrpack
m = 'electron/mods.ts'
edit(m, "export type Kind = 'mod' | 'resourcepack' | 'shader' | 'modpack';", "export type Kind = 'mod' | 'resourcepack' | 'shader' | 'modpack' | 'datapack';")
edit(m, "shader: 'shaderpacks' };", "shader: 'shaderpacks', datapack: 'datapacks' };")
edit(m, "function zipList(", "export function zipList(")
edit(m, "function zipRead(", "export function zipRead(")
edit(m, "const mcOfProfile = (id: string) => /^([0-9.]+)-(fabric|forge)$/.exec(id)?.[1] ?? null;",
     "const mcOfProfile = (id: string): string | null => ((getStore('profiles') as any[] | null) ?? []).find((p) => p.id === id)?.mcVersion ?? /^([0-9.]+)-(fabric|forge)$/.exec(id)?.[1] ?? null;")
edit(m, "page = 0, sort = '') {", "page = 0, sort = '', category = '') {")
edit(m, "!['mod', 'resourcepack', 'shader', 'modpack'].includes(kind)) fail('bad-request');", "!['mod', 'resourcepack', 'shader', 'modpack', 'datapack'].includes(kind)) fail('bad-request');")
edit(m, "const facets: string[][] = [[`project_type:${kind}`], compatVersions(mc).map((v) => `versions:${v}`)];",
     "const facets: string[][] = [kind === 'datapack' ? ['project_type:datapack', 'categories:datapack'] : [`project_type:${kind}`], compatVersions(mc).map((v) => `versions:${v}`)];\n  if (/^[a-z0-9-]{1,30}$/.test(category)) facets.push([`categories:${category}`]);")
edit(m, "if (kind !== 'resourcepack' && kind !== 'shader') fail('bad-request');", "if (kind !== 'resourcepack' && kind !== 'shader' && kind !== 'datapack') fail('bad-request');")
edit(m, "version?game_versions=${encodeURIComponent(JSON.stringify(compatVersions(mc)))}`);\n  const ver = pickVersion(vs, mc);\n  if (!ver) fail('no-compatible-version');\n  const file",
     "version?game_versions=${encodeURIComponent(JSON.stringify(compatVersions(mc)))}${kind === 'datapack' ? '&loaders=' + encodeURIComponent('[\"datapack\"]') : ''}`);\n  const ver = pickVersion(vs, mc);\n  if (!ver) fail('no-compatible-version');\n  const file")
edit(m, "fs.writeFileSync(dest + '.part', buf); fs.renameSync(dest + '.part', dest);\n  { const mdir", "fs.writeFileSync(dest + '.part', buf); fs.renameSync(dest + '.part', dest);\n  if (kind === 'datapack') syncWorlds(profileId, file.filename, true);\n  { const mdir")
# data packs work per world, so switching and removing follows into the worlds
edit(m, "if (from !== to) fs.renameSync(from, to);", "if (from !== to) fs.renameSync(from, to);\n  if (kind === 'datapack') syncWorlds(profileId, file.replace(/\\.disabled$/, ''), enabled);")
edit(m, "const dir = kindDir(profileId, kind); fs.rmSync(safeFile(dir, file, kind), { force: true });", "const dir = kindDir(profileId, kind); fs.rmSync(safeFile(dir, file, kind), { force: true });\n  if (kind === 'datapack') syncWorlds(profileId, file.replace(/\\.disabled$/, ''), false);")
edit(m, "  fs.copyFileSync(source, dest);\n}", """  fs.copyFileSync(source, dest);
  if (kind === 'datapack') syncWorlds(profileId, name, true);
}
function syncWorlds(profileId: string, name: string, present: boolean) {
  if (!ZIP_RE.test(name) || path.basename(name) !== name) return;
  const root = path.dirname(modsDir(profileId)), saves = path.join(root, 'saves'), source = path.join(root, 'datapacks', name);
  if (!fs.existsSync(saves)) return;
  for (const world of fs.readdirSync(saves, { withFileTypes: true }).filter((e) => e.isDirectory())) {
    const dest = path.join(saves, world.name, 'datapacks', name);
    if (!present) fs.rmSync(dest, { force: true });
    else if (fs.existsSync(source)) { fs.mkdirSync(path.dirname(dest), { recursive: true }); fs.copyFileSync(source, dest); }
  }
}""")
# the .mrpack reader works both for Modrinth downloads and for files from disk
s = Path(m).read_text(encoding='utf-8')
a = s.index("  const raw = zipEntry(pack, 'modrinth.index.json');")
b = s.index("export function installedIds(", a)
body = s[a:b]
head = body[:body.index("  const id = ('pack-'")]
rest = body[body.index("  const root = path.dirname(modsDir(id));"):]
rest = rest.replace("return { profile: { id, name: String(index.name ?? proj.title).slice(0, 40), mcVersion: dep.minecraft as string, loader: loader as string }, files: n };",
                    "return { name: String(index.name ?? 'Paczka').slice(0, 40), mcVersion: dep.minecraft as string, loader: loader as string, files: n };")
s = s[:a] + """  const id = ('pack-' + String(proj.slug).replace(/[^a-z0-9-]/gi, '').toLowerCase()).slice(0, 60);
  const info = await installPackBuffer(id, pack);
  return { profile: { id, name: info.name, mcVersion: info.mcVersion, loader: info.loader }, files: info.files };
}

export async function installPackBuffer(id: string, pack: Buffer): Promise<{ name: string; mcVersion: string; loader: string; files: number }> {
""" + head + "  if (!ID_RE.test(id)) fail('bad-profile');\n" + rest + s[b:]
Path(m).write_text(s, encoding='utf-8')

# ---- main process
main = 'electron/main.ts'
edit(main, "const KINDS = new Set(['mod', 'resourcepack', 'shader']);", "const KINDS = new Set(['mod', 'resourcepack', 'shader', 'datapack']);")
edit(main, "sort: string, source: string) => source === 'curseforge'", "sort: string, source: string, category: string) => source === 'curseforge'")
edit(main, "Number(page) || 0, String(sort || ''))));", "Number(page) || 0, String(sort || ''), String(category || ''))));")
edit(main, "if (k === 'resourcepack' || k === 'shader') {", "if (k === 'resourcepack' || k === 'shader' || k === 'datapack') {")
Path(main).write_text(Path(main).read_text(encoding='utf-8') + """
// ---- Ziple profiles and drag & drop ----
const idle = () => { if (game.getStatus().state !== 'idle') throw new Error('busy'); };
ipcMain.handle('ziple:create', wrap(async (input: any) => ziple.create(input ?? {})));
ipcMain.handle('ziple:edit', wrap(async (id: string, input: any) => { idle(); return ziple.edit(String(id), input ?? {}); }));
ipcMain.handle('ziple:duplicate', wrap(async (id: string) => { idle(); return ziple.duplicate(String(id)); }));
ipcMain.handle('ziple:remove', wrap(async (id: string) => { idle(); await ziple.remove(String(id)); return {}; }));
ipcMain.handle('ziple:drop', wrap(async (id: string, files: string[]) => { idle(); return ziple.drop(String(id), (Array.isArray(files) ? files : []).map(String)); }));
ipcMain.handle('ziple:export', wrap(async (id: string) => {
  if (!win) throw new Error('no-window');
  const r = await dialog.showSaveDialog(win, { defaultPath: ziple.fileName(String(id)) + '.zip', filters: [{ name: 'Profil Ziple (.zip)', extensions: ['zip'] }] });
  if (r.canceled || !r.filePath) return { canceled: true };
  ziple.exportTo(String(id), r.filePath);
  return { file: r.filePath };
}));
ipcMain.handle('ziple:import', wrap(async () => {
  idle();
  if (!win) throw new Error('no-window');
  const r = await dialog.showOpenDialog(win, { properties: ['openFile'], filters: [{ name: 'Profil (.zip, .mrpack)', extensions: ['zip', 'mrpack'] }] });
  if (r.canceled || !r.filePaths[0]) return { canceled: true };
  return ziple.importFrom(r.filePaths[0]);
}));
""", encoding='utf-8')
edit(main, "ipcMain.handle(", "import * as ziple from './instances';\nipcMain.handle(")

pre = 'electron/preload.ts'
edit(pre, "import { contextBridge, ipcRenderer } from 'electron';", "import { contextBridge, ipcRenderer, webUtils } from 'electron';")
edit(pre, "sort: string, source: string) => ipcRenderer.invoke('mods:search', q, mc, l, k, page, sort, source)", "sort: string, source: string, category?: string) => ipcRenderer.invoke('mods:search', q, mc, l, k, page, sort, source, category)")
edit(pre, "  skinLookup:", """  ziple: {
    pathOf: (file: File) => webUtils.getPathForFile(file),
    create: (input: unknown) => ipcRenderer.invoke('ziple:create', input), edit: (id: string, input: unknown) => ipcRenderer.invoke('ziple:edit', id, input),
    duplicate: (id: string) => ipcRenderer.invoke('ziple:duplicate', id), remove: (id: string) => ipcRenderer.invoke('ziple:remove', id),
    drop: (id: string, files: string[]) => ipcRenderer.invoke('ziple:drop', id, files),
    exportProfile: (id: string) => ipcRenderer.invoke('ziple:export', id), importProfile: () => ipcRenderer.invoke('ziple:import'),
  },
  skinLookup:""")

# ---- game start: per profile memory and Java arguments, weak PC mode
g = 'electron/game.ts'
edit(g, "import { applyFpsProfile } from './boost';", "import { applyFpsProfile } from './boost';\nimport * as potato from './potato';")
edit(g, "      ...saved,\n      apiUrl", "      ...saved,\n      ...potatoMode(st.weakPc, await scanHardware(), saved),\n      apiUrl")
edit(g, "const customArgs = String(st.jvmArgs).trim() ? String(st.jvmArgs).split(/\\s+/).filter(Boolean)", "const ownArgs = String((profile as any).jvmArgs || st.jvmArgs).trim();\n    const customArgs = ownArgs ? ownArgs.split(/\\s+/).filter(Boolean)")
edit(g, "const ram = auto ? hw.recommendedRamMb :", "const ownRam = Number((profile as any).ramMb) || 0;\n    const ram = ownRam >= 1024 ? ownRam : auto ? hw.recommendedRamMb :")
edit(g, "    const customArgs = ownArgs", "    const weak = potato.wanted(st.weakPc, hw);\n    potato.apply(gameDirectory, weak);\n    if (weak) potato.preferStrongGpu(javaPath);\n\n    const customArgs = ownArgs")
edit(g, "window: { width: st.width, height: st.height, fullscreen: st.fullscreen },", "window: weak ? { width: 854, height: 480, fullscreen: false } : { width: st.width, height: st.height, fullscreen: st.fullscreen },")
edit(g, "// Quick connect:", """// The mod's own preset follows the launcher switch, without overriding a preset you picked yourself.
function potatoMode(setting: unknown, hw: Awaited<ReturnType<typeof scanHardware>>, saved: Record<string, unknown>) {
  if (potato.wanted(setting, hw)) return { performanceEnabled: true, performancePreset: 'POTATO' };
  return saved.performancePreset === 'POTATO' && setting === false ? { performancePreset: 'LOW' } : {};
}

// Quick connect:""")

# ---- bought cosmetics work on every nick: the mod gets the list from your account at each start
edit(g, "      nickname: account.name\n    }, null, 2));", "      nickname: account.name,\n      ...await accountCosmetics(),\n    }, null, 2));")
edit(g, "// Quick connect:", """// Never delays the start for more than a few seconds; signed out or offline means an empty list.
async function accountCosmetics() {
  try {
    const inv = await Promise.race([api.inventory(), new Promise<never>((_, no) => setTimeout(() => no(new Error('timeout')), 5000))]);
    const items = inv.items as { id: string; category: string; equipped: boolean }[];
    return { owned: items.map((i) => i.id), worn: items.filter((i) => i.equipped).map((i) => ({ id: i.id, category: i.category })) };
  } catch { return { owned: [] as string[], worn: [] as unknown[] }; }
}

// Quick connect:""")
edit('electron/api.ts', "const r = await call('GET', '/api/store', undefined, false);", "const r = await call('GET', '/api/store', undefined, !!loadToken()).catch(() => call('GET', '/api/store', undefined, false));")

edit('src/settings.tsx', "compatGpu: boolean; minimizeOnLaunch: boolean;", "compatGpu: boolean; minimizeOnLaunch: boolean; weakPc?: boolean;")
sp = 'src/pages/Settings.tsx'
edit(sp, "        <Toggle label={t('set.autoOpt')}", """        <Toggle label="Tryb słabego PC (4 chunki, okno 854×480, bez shaderów i ozdób)" checked={s.weakPc ?? (!!hw && (hw.ramMb <= 6200 || hw.cores <= 2 || hw.legacyGpu))} onChange={(weakPc) => update({ weakPc })} />
        <Toggle label={t('set.autoOpt')}""")

# ---- two free mask cosmetics: kept by the launcher itself, because the website does not sell them
a = 'electron/api.ts'
edit(a, "// Emotes are not sold in the launcher.", """const MASKS = [
  { id: 'bk-mask-ninja', name: 'Maska Ninja', description: 'Czarna chusta na twarz i czerwona opaska. Za darmo.', category: 'accessory', price: 0 },
  { id: 'bk-mask-devil', name: 'Maska Diabła', description: 'Czerwona maska z rogami. Za darmo.', category: 'accessory', price: 0 },
];
const wornMask = () => String(getStore('mask') ?? '');
const masks = () => MASKS.map((m) => shape(m, true, wornMask() === m.id));

// Emotes are not sold in the launcher.""")
edit(a, ".map((p) => shape(p, owned.has(p.id))), categories: [] };", ".map((p) => shape(p, owned.has(p.id))).concat(masks()), categories: [] };")
edit(a, ".map((p) => shape(p, true, !!p.equipped)) };", ".map((p) => shape(p, true, !!p.equipped)).concat(masks()) };")
edit(a, "export const equip = (productId: string, equipped: boolean) => call('POST', '/api/equip', { productId: String(productId), equipped: !!equipped });", """export async function equip(productId: string, equipped: boolean) {
  const id = String(productId);
  if (MASKS.some((m) => m.id === id)) { // one mask at a time
    if (equipped) setStore('mask', id); else if (wornMask() === id) setStore('mask', '');
  } else await call('POST', '/api/equip', { productId: id, equipped: !!equipped });
  return inventory(); // the wardrobe shows the returned list
}""")
edit(a, "import { log } from './log';", "import { log } from './log';\nimport { getStore, setStore } from './storage';")

# the 3D preview shows masks and auras too, and what you took off disappears
edit('src/preview3d.ts', "['capes', 'wings', 'animations', 'hats', 'auras']", "['capes', 'wings', 'animations', 'hats', 'auras', 'accessories']")
wd = 'src/pages/Wardrobe.tsx'
edit(wd, "const order = ['capes', 'wings', 'hats', 'animations'];", "const order = ['capes', 'wings', 'hats', 'animations', 'auras', 'accessories'];\n    void applyCosmetic(v, 'none', '');")

# ---- shop: owned things can be put on right there
st = 'src/pages/Store.tsx'
edit(st, "  const [open, setOpen] = useState<Product | null>(null);\n", """  const [open, setOpen] = useState<Product | null>(null);
  const [worn, setWorn] = useState<Set<string>>(new Set());
  const [wearing, setWearing] = useState(false);
  const wear = async (p: Product) => {
    const on = !worn.has(p.id);
    setWearing(true); setMsg(null);
    const r = await window.biki.biki.equip(p.id, on);
    if (r.data) {
      const i = await window.biki.biki.inventory();
      if (i.data?.items) setWorn(new Set(i.data.items.filter((x) => x.equipped).map((x) => x.id)));
      setMsg({ ok: true, text: on ? 'Założone. W grze zobaczysz to po następnym uruchomieniu.' : 'Zdjęte.' });
    } else setMsg({ ok: false, text: t(errKey(r.error)) });
    setWearing(false);
  };
""")
edit(st, "if (i.data?.items) setOwned(new Set([...catalogueOwned, ...i.data.items.map((x) => x.id)]));",
     "if (i.data?.items) { setOwned(new Set([...catalogueOwned, ...i.data.items.map((x) => x.id)])); setWorn(new Set(i.data.items.filter((x) => x.equipped).map((x) => x.id))); }")
edit(st, """{owned.has(open.id) ? <span className="price owned">{t('store.owned')}</span>""",
     """{owned.has(open.id) ? <><span className="price owned">{t('store.owned')}</span>
                {open.category === 'animations' ? <span className="hint">W grze naciśnij V i wybierz z koła.</span>
                  : open.category !== 'bundles' && <button className="btn primary" disabled={wearing} onClick={() => wear(open)}>{wearing ? <span className="spinner" /> : worn.has(open.id) ? t('ward.unequip') : t('ward.equip')}</button>}</>""")

# ---- start-up: small square splash with a loading bar
import base64
Path('electron/splash.ts').write_text((HERE / 'splash.ts').read_text(encoding='utf-8').replace('__LOGO__', base64.b64encode((HERE / 'splash-logo.png').read_bytes()).decode()), encoding='utf-8')

# ---- faster game start: ask for cosmetics while files are prepared, fall back to the last answer
edit(g, "    const hardwarePromise = scanHardware();\n", "    const hardwarePromise = scanHardware();\n    const cosmeticsPromise = accountCosmetics();\n")
edit(g, "      ...await accountCosmetics(),\n", "      ...await cosmeticsPromise,\n")
regex(g, r"async function accountCosmetics\(\) \{.*?\n\}\n", """async function accountCosmetics() {
  const none = { owned: [] as string[], worn: [] as unknown[] };
  const last = getStore('cosmeticsCache') as typeof none | null;
  const fresh = api.inventory().then((inv) => {
    const items = inv.items as { id: string; category: string; equipped: boolean }[];
    const value = { owned: items.map((i) => i.id), worn: items.filter((i) => i.equipped).map((i) => ({ id: i.id, category: i.category })) as unknown[] };
    setStore('cosmeticsCache', value);
    return value;
  }, (e: any) => (String(e?.message).includes('unauthorized') ? none : last ?? none));
  // With a remembered answer the start waits 1.2 s at most; the very first time up to 4 s.
  const answer = await Promise.race([fresh, new Promise<typeof none>((done) => setTimeout(() => done(last ?? none), last ? 1200 : 4000))]);
  // The mask is chosen in the launcher itself, so it does not depend on the website's answer.
  const mask = String(getStore('mask') ?? '');
  const worn = (answer.worn as { id: string }[]).filter((w) => !w.id.startsWith('bk-mask-')) as unknown[];
  if (mask) worn.push({ id: mask, category: 'accessories' });
  return { ...answer, worn };
}
""")

# the Fabric profile is asked for at most once a day
v = 'electron/versions.ts'
edit(v, "  if (!SAFE.test(mc)) throw new Error('bad-version');\n  const list: any[] = await getJson(`${META[loader]}/${mc}`);", """  if (!SAFE.test(mc)) throw new Error('bad-version');
  const versions = path.join(root, 'versions');
  const ready = fs.existsSync(versions) ? fs.readdirSync(versions).filter((id) => id.startsWith('fabric-loader-') && id.endsWith('-' + mc))
    .map((id) => ({ id, file: path.join(versions, id, id + '.json') })).filter((x) => fs.existsSync(x.file))
    .map((x) => ({ id: x.id, time: fs.statSync(x.file).mtimeMs })).sort((a, b) => b.time - a.time)[0] : undefined;
  if (ready && Date.now() - ready.time < 86400_000) return ready.id;
  const list: any[] = await getJson(`${META[loader]}/${mc}`);""")

# Fabric API already there: no network round trip. The mod file is downloaded only when it changed.
edit(m, "if (profile.loader === 'fabric') await installMod(", "const hasApi = fs.readdirSync(dir).some((f) => /^fabric-api-.*\\.jar$/i.test(f) && satisfiesMc(readMeta(path.join(dir, f))?.mc, profile.mcVersion));\n    if (profile.loader === 'fabric' && !hasApi) await installMod(")
edit(m, "perfFiles?: string[] };", "perfFiles?: string[]; viaAdded?: boolean };")
edit(m, "perfFiles: Array.isArray(j.perfFiles) ? j.perfFiles : [] };", "perfFiles: Array.isArray(j.perfFiles) ? j.perfFiles : [], viaAdded: j.viaAdded === true };")
# other server versions: ViaFabricPlus (ViaFabric where it does not exist), added once; a user who removes or disables it keeps that choice
edit(m, "  const bikiConfigPath = path.join(path.dirname(dir), 'config', 'biki-mod.json');", """  if (profile.loader === 'fabric' && !idxAtStart.viaAdded) {
    try {
      onStep('mods');
      if (!fs.readdirSync(dir).some((f) => /^via(fabric|fabricplus)[-_+. 0-9]/i.test(f))) {
        await installMod(profile.id, profile.mcVersion, 'fabric', 'viafabricplus').catch((e) => {
          if (e?.message !== 'no-compatible-version') throw e;
          return installMod(profile.id, profile.mcVersion, 'fabric', 'viafabric');
        });
      }
      const via = readIndex(dir); via.viaAdded = true; writeIndex(dir, via);
    } catch (e: any) { log('mods', `viafabricplus: ${e?.message}`); }
  }
  const bikiConfigPath = path.join(path.dirname(dir), 'config', 'biki-mod.json');""")
edit(m, "  const jarResponse = await fetch(asset.browser_download_url,", """  const cacheDir = path.join(app.getPath('userData'), 'mod-cache');
  const cacheFile = path.join(cacheDir, path.basename(String(asset.name)));
  if (fs.existsSync(cacheFile) && fs.statSync(cacheFile).size === Number(asset.size)) {
    return { version: String(release.tag_name).replace(/^biki-mod-v/, ''), filename: String(asset.name), bytes: fs.readFileSync(cacheFile) };
  }
  const jarResponse = await fetch(asset.browser_download_url,""")
edit(m, "throw new Error('invalid-biki-jar');\n", "throw new Error('invalid-biki-jar');\n  try { fs.mkdirSync(cacheDir, { recursive: true }); fs.writeFileSync(cacheFile, bytes); } catch { /* cache is optional */ }\n")

# G1 tuned for short pauses on weak PCs
edit('electron/perf.ts', "jvmArgs: tier === 'low' ? base : full", "jvmArgs: tier === 'low' ? [...base.filter((a) => !a.startsWith('-XX:MaxGCPauseMillis')), '-XX:MaxGCPauseMillis=50', '-XX:+UnlockExperimentalVMOptions', '-XX:G1NewSizePercent=20', '-XX:G1ReservePercent=20'] : full")

# the shop no longer empties itself every time the account refreshes
edit(st, "setError(null); setProducts(null);", "setError(null);")

# ---- name, colours, logo
pkg = json.loads(Path('package.json').read_text(encoding='utf-8-sig'))
# productName and appId stay: they decide where accounts and profiles are stored and how updates install.
pkg['build'].setdefault('nsis', {}).update({'shortcutName': 'Ziple Client', 'uninstallDisplayName': 'Ziple Client ${version}'})
pkg['build']['artifactName'] = 'Ziple-Client-Setup-${version}.${ext}'
Path('package.json').write_text(json.dumps(pkg, indent=2) + '\n', encoding='utf-8')

NAMES = [('BIKI LAUNCHER', 'ZIPLE CLIENT'), ('BIKI Launcher', 'Ziple Client'), ('Biki Launcher', 'Ziple Client'), ('BIKI MOD', 'Ziple Mod'), ('BIKI Coins', 'Ziple Coins')]
skip = {'art.ts', 'bkart.ts', 'bk3d.ts', 'capeart.ts'} # product art keeps its own colours
for f in [Path('index.html'), *Path('src').rglob('*'), *Path('electron').rglob('*.ts')]:
    if f.suffix not in ('.ts', '.tsx', '.css', '.html') or not f.is_file():
        continue
    s = old = f.read_text(encoding='utf-8-sig')
    for a, b in NAMES:
        s = s.replace(a, b)
    s = re.sub(r'(?<![\w./-])BIKI(?![\w-])', 'Ziple', s)
    if f.name not in skip:
        s = recolor(s)
    if s != old:
        f.write_text(s, encoding='utf-8')
with open('src/styles.css', 'a', encoding='utf-8') as f:
    f.write(recolor((HERE / 'extra.css').read_text(encoding='utf-8')))
# the boot splash letters
css = Path('src/styles.css')
css.write_text(css.read_text(encoding='utf-8').replace("content:'Ziple'", "content:'Z'"), encoding='utf-8')
logo = HERE.parent.parent / 'launcher-logo.svg'
for target in ('src/assets/logo.svg', 'public/logo.svg'):
    if Path(target).parent.is_dir():
        shutil.copy(logo, target)
Path('build').mkdir(exist_ok=True)
shutil.copy(HERE / 'icon.png', 'build/icon.png')
shutil.copy(HERE / 'icon.ico', 'build/icon.ico')
shutil.copy(HERE / 'hero.jpg', 'src/assets/hero.jpg')
print('ziple: OK')
