// Ziple profiles: every profile is its own game folder. Copy, delete, export, import and drag & drop.
import { app, shell } from 'electron';
import fs from 'fs';
import path from 'path';
import zlib from 'zlib';
import crypto from 'crypto';
import { getStore, setStore } from './storage';
import * as mods from './mods';

export type Profile = { id: string; name: string; mcVersion: string; loader: string; ramMb?: number; jvmArgs?: string };
const fail = (code: string): never => { throw new Error(code); };
const LOADERS = ['vanilla', 'fabric', 'forge'];
const profiles = (): Profile[] => (getStore('profiles') as Profile[] | null) ?? [];
const save = (list: Profile[], selected?: string) => { setStore('profiles', list); if (selected) setStore('selectedProfile', selected); };
const newId = () => 'p-' + crypto.randomBytes(4).toString('hex');
const base = () => (getStore('settings') as any)?.gameDir || path.join(app.getPath('userData'), 'instances');
function dirOf(id: string) {
  if (!/^[A-Za-z0-9._\-]{1,80}$/.test(id) || id === '.' || id === '..') fail('bad-profile');
  return path.join(base(), id);
}
const find = (id: string) => profiles().find((p) => p.id === id) ?? fail('bad-profile');

function clean(input: Partial<Profile>): Omit<Profile, 'id'> {
  const name = String(input.name ?? '').trim().slice(0, 40), mcVersion = String(input.mcVersion ?? ''), loader = String(input.loader ?? '');
  if (!name || !/^\d+(\.\d+){1,2}$/.test(mcVersion) || !LOADERS.includes(loader)) fail('bad-profile');
  const ram = Math.floor(Number(input.ramMb) || 0), jvm = String(input.jvmArgs ?? '').trim().slice(0, 500);
  if (jvm && jvm.split(/\s+/).some((a) => !a.startsWith('-'))) fail('bad-jvm-args');
  return { name, mcVersion, loader, ...(ram >= 1024 ? { ramMb: Math.min(ram, 32768) } : {}), ...(jvm ? { jvmArgs: jvm } : {}) };
}

export function create(input: Partial<Profile>): Profile {
  const profile = { id: newId(), ...clean(input) };
  fs.mkdirSync(path.join(dirOf(profile.id), 'mods'), { recursive: true });
  save([...profiles(), profile], profile.id);
  return profile;
}
export function edit(id: string, input: Partial<Profile>): Profile {
  const profile = { id, ...clean({ ...find(id), ...input }) };
  save(profiles().map((p) => (p.id === id ? profile : p)));
  return profile;
}
export function duplicate(id: string): Profile {
  const source = find(id), copy = { ...source, id: newId(), name: (source.name + ' (kopia)').slice(0, 40) };
  if (fs.existsSync(dirOf(id))) fs.cpSync(dirOf(id), dirOf(copy.id), { recursive: true });
  save([...profiles(), copy], copy.id);
  return copy;
}
/** The folder (with worlds) goes to the Recycle Bin, so a mistake can be undone. */
export async function remove(id: string) {
  find(id);
  const dir = dirOf(id);
  if (fs.existsSync(dir)) await shell.trashItem(dir);
  const left = profiles().filter((p) => p.id !== id);
  save(left, left[0]?.id);
}

// ---------- export / import ----------
const CRC = Array.from({ length: 256 }, (_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; return c >>> 0; });
const crc32 = (b: Buffer) => { let c = 0xffffffff; for (let i = 0; i < b.length; i++) c = CRC[(c ^ b[i]) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
function writeZip(file: string, entries: { name: string; data: Buffer }[]) {
  const parts: Buffer[] = [], central: Buffer[] = [];
  let offset = 0;
  for (const e of entries) {
    const name = Buffer.from(e.name, 'utf8'), packed = zlib.deflateRawSync(e.data), crc = crc32(e.data);
    const head = Buffer.alloc(30);
    head.writeUInt32LE(0x04034b50, 0); head.writeUInt16LE(20, 4); head.writeUInt16LE(0x800, 6); head.writeUInt16LE(8, 8);
    head.writeUInt32LE(crc, 14); head.writeUInt32LE(packed.length, 18); head.writeUInt32LE(e.data.length, 22); head.writeUInt16LE(name.length, 26);
    const dir = Buffer.alloc(46);
    dir.writeUInt32LE(0x02014b50, 0); dir.writeUInt16LE(20, 4); dir.writeUInt16LE(20, 6); dir.writeUInt16LE(0x800, 8); dir.writeUInt16LE(8, 10);
    dir.writeUInt32LE(crc, 16); dir.writeUInt32LE(packed.length, 20); dir.writeUInt32LE(e.data.length, 24); dir.writeUInt16LE(name.length, 28); dir.writeUInt32LE(offset, 42);
    parts.push(head, name, packed); central.push(dir, name);
    offset += 30 + name.length + packed.length;
  }
  const table = Buffer.concat(central), end = Buffer.alloc(22);
  end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(entries.length, 8); end.writeUInt16LE(entries.length, 10); end.writeUInt32LE(table.length, 12); end.writeUInt32LE(offset, 16);
  fs.writeFileSync(file, Buffer.concat([...parts, table, end]));
}

const EXPORTED = ['mods', 'resourcepacks', 'shaderpacks', 'datapacks', 'config'];
export const fileName = (id: string) => find(id).name.replace(/[^\p{L}\p{N} _.-]/gu, '').trim() || 'profil';
/** A .zip with the profile settings, mods, packs and config. Worlds and account data stay on this computer. */
export function exportTo(id: string, target: string) {
  const profile = find(id), root = dirOf(id), entries: { name: string; data: Buffer }[] = [];
  let total = 0;
  const walk = (rel: string) => {
    const full = path.join(root, rel);
    if (!fs.existsSync(full)) return;
    for (const e of fs.readdirSync(full, { withFileTypes: true })) {
      const child = rel + '/' + e.name;
      if (e.isDirectory()) walk(child);
      else if (e.isFile() && child !== 'config/biki-mod.json') { // holds the nickname and UUID of this computer
        const data = fs.readFileSync(path.join(root, child));
        total += data.length;
        if (total > 1024 * 1024 * 1024 || entries.length >= 60000) fail('too-large');
        entries.push({ name: 'files/' + child, data });
      }
    }
  };
  EXPORTED.forEach(walk);
  const { id: _id, ...meta } = profile;
  entries.unshift({ name: 'ziple-profile.json', data: Buffer.from(JSON.stringify(meta, null, 2)) });
  writeZip(target, entries);
}

/** Reads a Ziple .zip or a Modrinth .mrpack and makes a new profile from it. */
export async function importFrom(file: string): Promise<Profile> {
  if (!/\.(zip|mrpack)$/i.test(file)) fail('bad-file');
  if (fs.statSync(file).size > 600 * 1024 * 1024) fail('too-large');
  const buf = fs.readFileSync(file), list = mods.zipList(buf);
  const own = list.find((e) => e.name === 'ziple-profile.json');
  if (own) {
    const meta = clean(JSON.parse(mods.zipRead(buf, own)!.toString('utf8')));
    const profile = { id: newId(), ...meta }, root = path.resolve(dirOf(profile.id));
    delete profile.jvmArgs; // Java arguments from somebody else's file are never run
    for (const e of list) {
      const m = /^files\/(.+)$/.exec(e.name);
      if (!m || e.name.endsWith('/')) continue;
      const dest = path.resolve(root, m[1]);
      if (!dest.startsWith(root + path.sep) || !EXPORTED.includes(m[1].split('/')[0])) fail('bad-path');
      const data = mods.zipRead(buf, e);
      if (data) { fs.mkdirSync(path.dirname(dest), { recursive: true }); fs.writeFileSync(dest, data); }
    }
    save([...profiles(), profile], profile.id);
    return profile;
  }
  const id = newId(), info = await mods.installPackBuffer(id, buf);
  const profile = { id, name: info.name, mcVersion: info.mcVersion, loader: info.loader };
  save([...profiles(), profile], id);
  return profile;
}

// ---------- drag & drop ----------
export function detect(file: string): 'mod' | 'resourcepack' | 'shader' | 'datapack' | 'profile' {
  if (/\.jar$/i.test(file)) return 'mod';
  if (/\.mrpack$/i.test(file)) return 'profile';
  if (!/\.zip$/i.test(file) || fs.statSync(file).size > 600 * 1024 * 1024) return fail('bad-file');
  const names = mods.zipList(fs.readFileSync(file)).map((e) => e.name);
  if (names.includes('ziple-profile.json') || names.includes('modrinth.index.json')) return 'profile';
  if (names.some((n) => n.startsWith('shaders/'))) return 'shader';
  if (names.includes('pack.mcmeta')) return names.some((n) => n.startsWith('data/')) && !names.some((n) => n.startsWith('assets/')) ? 'datapack' : 'resourcepack';
  return fail('bad-file');
}
export async function drop(profileId: string, files: string[]) {
  const added: string[] = [], failed: string[] = [];
  for (const file of files.slice(0, 50)) {
    const name = path.basename(file);
    try {
      const kind = detect(file);
      if (kind === 'profile') { const p = await importFrom(file); added.push(`profil „${p.name}”`); continue; }
      mods.addFile(profileId, file, kind);
      added.push(name);
    } catch (e: any) { failed.push(`${name} (${e?.message === 'exists' ? 'już jest' : 'nieobsługiwany plik'})`); }
  }
  return { added, failed };
}
