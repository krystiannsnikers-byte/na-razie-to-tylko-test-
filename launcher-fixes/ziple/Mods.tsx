import { useCallback, useEffect, useRef, useState } from 'react';
import { useApp, type Profile, type Loader } from '../state';

type Kind = 'mod' | 'resourcepack' | 'shader' | 'datapack';
type Hit = { id: string; slug: string; title: string; description: string; icon?: string | null; downloads: number; author: string };
type Row = { file: string; enabled: boolean; name: string; version: string; id: string; icon?: string };
const api = () => (window.biki as any).mods;
const ziple = () => (window.biki as any).ziple;
const KINDS: { id: Kind; label: string }[] = [{ id: 'mod', label: 'Mody' }, { id: 'resourcepack', label: 'Paczki tekstur' }, { id: 'shader', label: 'Shadery' }, { id: 'datapack', label: 'Data packi' }];
const CATEGORIES: Record<Kind, [string, string][]> = {
  mod: [['optimization', 'Optymalizacja (FPS)'], ['utility', 'Przydatne'], ['decoration', 'Dekoracje'], ['adventure', 'Przygoda'], ['equipment', 'Ekwipunek'], ['mobs', 'Moby'], ['technology', 'Technologia'], ['magic', 'Magia'], ['worldgen', 'Generowanie świata'], ['storage', 'Magazynowanie']],
  resourcepack: [['16x', '16x'], ['32x', '32x'], ['64x', '64x'], ['simplistic', 'Proste'], ['realistic', 'Realistyczne'], ['themed', 'Tematyczne'], ['combat', 'PvP']],
  shader: [['potato', 'Na słaby PC'], ['low', 'Lekkie'], ['medium', 'Średnie'], ['realistic', 'Realistyczne'], ['fantasy', 'Fantasy'], ['cartoon', 'Kreskówkowe']],
  datapack: [['adventure', 'Przygoda'], ['utility', 'Przydatne'], ['worldgen', 'Generowanie świata'], ['mobs', 'Moby']],
};
const ERRORS: Record<string, string> = {
  'modrinth-network': 'Nie można połączyć się z Modrinth. Sprawdź internet.', 'download-network': 'Pobieranie zostało przerwane. Sprawdź internet.',
  checksum: 'Pobrany plik był uszkodzony, nie został zainstalowany.', 'no-compatible-version': 'Brak wydania dla tej wersji Minecraft i loadera.',
  'dependency-unavailable': 'Nie udało się znaleźć wymaganej zależności.', 'bad-profile': 'Nieprawidłowy profil. Wpisz nazwę i wersję, np. 1.21.1.',
  'bad-jvm-args': 'Każdy argument Javy musi zaczynać się od „-”.', 'bad-file': 'Ten plik nie jest obsługiwany.', 'too-large': 'Plik lub profil jest za duży.',
  'loader-unsupported': 'Ta paczka używa loadera, którego launcher nie obsługuje (działa Fabric).', 'bad-pack': 'To nie jest poprawna paczka.', 'bad-url': 'Paczka pobiera pliki z niedozwolonej strony.',
};
const unwrap = (r: any) => {
  if (r?.error) { const code = String(r.error); throw new Error(code.startsWith('incompatible:') ? 'Konflikt z zainstalowanym: ' + code.slice(13) : ERRORS[code] ?? 'Błąd: ' + code); }
  return r?.data ?? r;
};
const count = (n: number) => (n >= 1e6 ? (n / 1e6).toFixed(1) + ' mln' : n >= 1e3 ? (n / 1e3).toFixed(1) + ' tys.' : String(n));

export function Mods() {
  const { profiles, selected, saveProfiles, select, game } = useApp();
  const profile: Profile = selected ?? { id: '1.21.1-fabric', name: '1.21.1 fabric', mcVersion: '1.21.1', loader: 'fabric' };
  const { id: pid, mcVersion: mc } = profile;
  const loader = profile.loader === 'forge' ? 'forge' : 'fabric';
  const locked = game.state !== 'idle';
  const [tab, setTab] = useState<'installed' | 'search' | 'profiles'>('installed');
  const [kind, setKind] = useState<Kind>('mod');
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const [sort, setSort] = useState('downloads');
  const [hits, setHits] = useState<Hit[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<Row[]>([]);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [over, setOver] = useState(false);
  const [form, setForm] = useState({ name: '', mcVersion: mc, loader: 'fabric' as Loader, ramMb: '', jvmArgs: '' });
  const [editing, setEditing] = useState<string | null>(null);
  const [versions, setVersions] = useState<string[]>([]);
  const request = useRef(0);
  const bikiSupported = loader === 'fabric' && profile.loader === 'fabric' && /^1\.(20(\.[1-6])?|21(\.1)?)$/.test(mc);

  const run = async (work: () => Promise<void>) => {
    if (busy) return;
    setBusy(true); setError(''); setMessage('');
    try { await work(); } catch (e) { setError(e instanceof Error ? e.message : String(e)); } finally { setBusy(false); }
  };
  const refresh = useCallback(async () => {
    try { const r = unwrap(await api().list(pid, kind)); setRows(Array.isArray(r) ? r : []); }
    catch (e) { setError(e instanceof Error ? e.message : String(e)); }
  }, [pid, kind]);
  const reload = async () => {
    const [list, current] = await Promise.all([window.biki.store.get('profiles'), window.biki.store.get('selectedProfile')]);
    saveProfiles((list ?? []) as Profile[], current as string);
  };
  const search = useCallback(async (pageNo: number) => {
    const mine = ++request.current;
    setLoading(true); setError('');
    try {
      const r = unwrap(await api().search(query, mc, loader, kind, pageNo, sort, 'modrinth', category));
      if (mine !== request.current) return; // an older answer must not replace a newer one
      setHits(r?.hits ?? []); setTotal(r?.total ?? 0); setPage(pageNo);
    } catch (e) { if (mine === request.current) { setHits([]); setTotal(0); setError(e instanceof Error ? e.message : String(e)); } }
    finally { if (mine === request.current) setLoading(false); }
  }, [query, mc, loader, kind, sort, category]);

  useEffect(() => { setRows([]); void refresh(); }, [refresh]);
  // results follow what you type and every filter
  useEffect(() => { if (tab !== 'search') return; const t = setTimeout(() => void search(0), 350); return () => clearTimeout(t); }, [tab, search]);
  useEffect(() => {
    Promise.resolve((window.biki as any).versions.list()).then((r: any) => setVersions((r?.versions ?? []).filter((v: any) => /^\d+(\.\d+){1,2}$/.test(v.id) && (!v.type || v.type === 'release')).map((v: any) => v.id))).catch(() => {});
  }, []);
  useEffect(() => { // the Ziple mod is kept up to date in every profile that supports it
    if (bikiSupported && !locked) void api().installBiki(pid, mc, loader).then(() => refresh()).catch(() => {});
  }, [pid, mc, loader, bikiSupported]);

  const installed = (h: Hit) => rows.some((m) => m.name.toLowerCase() === h.title.toLowerCase() || m.file.toLowerCase().includes(h.slug.toLowerCase()));
  const install = (h: Hit) => run(async () => {
    setMessage('Pobieranie: ' + h.title + '…');
    const r = unwrap(await api().install(pid, mc, loader, h.id, kind, 'modrinth'));
    setMessage('Zainstalowano: ' + (r?.titles?.join(', ') || h.title) + (r?.needsIris ? '. Do shaderów doinstaluj jeszcze mod Iris.' : '') + (kind === 'datapack' ? '. Data pack trafił też do istniejących światów tego profilu.' : ''));
    await refresh();
  });
  const onDrop = (e: React.DragEvent) => {
    e.preventDefault(); setOver(false);
    if (locked) return;
    const files = Array.from(e.dataTransfer.files).map((f) => ziple().pathOf(f) as string).filter(Boolean);
    if (files.length) void run(async () => {
      const r = unwrap(await ziple().drop(pid, files));
      await reload(); await refresh();
      if (r.added.length) setMessage('Dodano: ' + r.added.join(', '));
      if (r.failed.length) setError('Nie dodano: ' + r.failed.join(', '));
    });
  };
  const submitProfile = () => run(async () => {
    const data = { name: form.name || `${form.mcVersion} ${form.loader}`, mcVersion: form.mcVersion, loader: form.loader, ramMb: Number(form.ramMb) || 0, jvmArgs: form.jvmArgs };
    unwrap(editing ? await ziple().edit(editing, data) : await ziple().create(data));
    await reload(); setMessage(editing ? 'Zapisano profil.' : 'Utworzono profil ' + data.name + '.'); setEditing(null);
    setForm({ ...form, name: '', ramMb: '', jvmArgs: '' });
  });

  return <div className={over ? 'page mods zp-over' : 'page mods'} onDragOver={(e) => { e.preventDefault(); setOver(true); }} onDragLeave={(e) => { if (!e.currentTarget.contains(e.relatedTarget as Node)) setOver(false); }} onDrop={onDrop}>
    <section className="mods-heading">
      <div><span className="mods-eyebrow">ZIPLE CLIENT / MODRINTH</span><h1>Mody</h1><p>Przeciągnij tu pliki .jar, .zip lub .mrpack albo wyszukaj dodatki.</p></div>
      <label className="zp-profile">Aktywny profil
        <select value={pid} onChange={(e) => select(e.target.value)}>
          {(profiles.length ? profiles : [profile]).map((p) => <option key={p.id} value={p.id}>{p.name} · {p.mcVersion} {p.loader}</option>)}
        </select>
      </label>
    </section>
    <div className="mods-discovery-tabs">
      <button className={tab === 'installed' ? 'active' : ''} onClick={() => { setTab('installed'); void refresh(); }}>Zainstalowane ({rows.length})</button>
      <button className={tab === 'search' ? 'active' : ''} onClick={() => setTab('search')}>Wyszukiwarka</button>
      <button className={tab === 'profiles' ? 'active' : ''} onClick={() => setTab('profiles')}>Profile ({profiles.length})</button>
    </div>
    {tab !== 'profiles' && <div className="mods-kind-tabs" role="tablist" aria-label="Rodzaj dodatków">
      {KINDS.map((k) => <button key={k.id} className={kind === k.id ? 'active' : ''} onClick={() => { setKind(k.id); setCategory(''); setHits([]); }}>{k.label}</button>)}
    </div>}
    {message && <p className="biki-mod-install-message" role="status">{message}</p>}
    {error && <p className="mods-error" role="alert">{error}</p>}

    {tab === 'installed' && <section className="mods-installed-panel">
      <div className="mods-panel-heading"><strong>W tym profilu</strong><div className="mods-profile-actions">
        <button className="btn small" onClick={() => void api().openFolder(pid, kind)}>Otwórz folder</button>
        <button className="btn small primary" disabled={locked || busy} onClick={() => void run(async () => { unwrap(await api().addFile(pid, kind)); await refresh(); })}>Dodaj pliki</button>
      </div></div>
      {rows.length ? <div className="mods-results">{rows.map((m) => <article className={m.enabled ? 'mods-result' : 'mods-result zp-off'} key={m.file}>
        <div className="mods-result-icon">{m.icon ? <img src={m.icon} alt="" /> : kind === 'mod' ? 'MOD' : 'ZIP'}</div>
        <div className="mods-result-copy"><strong>{m.name}</strong><small>{m.version ? m.version + ' · ' : ''}{m.file}</small></div>
        <label className="mods-switch" title={m.enabled ? 'Wyłącz' : 'Włącz'}>
          <input type="checkbox" checked={m.enabled} disabled={locked || busy} onChange={() => void run(async () => { unwrap(await api().toggle(pid, m.file, !m.enabled, kind)); await refresh(); })} />
          <span className="mods-switch-track"><i /></span><small>{m.enabled ? 'WŁ.' : 'WYŁ.'}</small>
        </label>
        <button className="btn small danger" disabled={locked || busy} onClick={() => void run(async () => { unwrap(await api().remove(pid, m.file, kind)); await refresh(); setMessage('Usunięto: ' + m.name); })}>Usuń</button>
      </article>)}</div> : <p className="mods-empty">Pusto. Przeciągnij tu plik albo przejdź do wyszukiwarki.</p>}
    </section>}

    {tab === 'search' && <section className="mods-search-panel">
      <div className="zp-filters">
        <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Szukaj… wyniki zmieniają się w trakcie pisania" autoFocus />
        <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Kategoria"><option value="">Wszystkie kategorie</option>{CATEGORIES[kind].map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select>
        <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sortowanie"><option value="downloads">Najpopularniejsze</option><option value="relevance">Najlepiej pasujące</option><option value="updated">Ostatnio aktualizowane</option><option value="newest">Najnowsze</option></select>
      </div>
      <p className="hint">{loading ? 'Szukam…' : `Wyników: ${total}`} · Minecraft {mc}{kind === 'mod' ? ' · ' + loader : ''} (zmienisz profilem)</p>
      <div className="mods-results">{hits.map((h) => <article className="mods-result" key={h.id}>
        <div className="mods-result-icon">{h.icon ? <img src={h.icon} alt="" loading="lazy" /> : 'MOD'}</div>
        <div className="mods-result-copy"><strong>{h.title}</strong><small>{h.author} · {count(h.downloads)} pobrań</small><p>{h.description}</p></div>
        {installed(h) ? <span className="mods-downloaded-label">POBRANO</span> : <button className="btn small primary" disabled={locked || busy} onClick={() => void install(h)}>Pobierz</button>}
      </article>)}{!loading && !hits.length && <p className="mods-empty">Brak wyników. Zmień frazę, kategorię albo profil.</p>}</div>
      <div className="mods-pagination"><button className="btn small" disabled={page <= 0 || loading} onClick={() => void search(page - 1)}>Poprzednie</button><span>Strona {page + 1}</span><button className="btn small" disabled={(page + 1) * 20 >= total || loading} onClick={() => void search(page + 1)}>Następne</button></div>
    </section>}

    {tab === 'profiles' && <section className="mods-installed-panel">
      <div className="mods-panel-heading"><strong>{editing ? 'Edycja profilu' : 'Nowy profil'}</strong>
        <button className="btn small" disabled={locked || busy} onClick={() => void run(async () => { const r = unwrap(await ziple().importProfile()); if (!r?.canceled) { await reload(); setMessage('Zaimportowano profil ' + r.name + '.'); } })}>Importuj .zip / .mrpack</button></div>
      <div className="zp-form">
        <input placeholder="Nazwa, np. FPS Boost 1.21" maxLength={40} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <select value={form.mcVersion} onChange={(e) => setForm({ ...form, mcVersion: e.target.value })} aria-label="Wersja Minecraft">
          {[...new Set([form.mcVersion, ...(versions.length ? versions : ['1.21.1', '1.20.4', '1.8.9'])])].map((v) => <option key={v} value={v}>{v}</option>)}
        </select>
        <select value={form.loader} onChange={(e) => setForm({ ...form, loader: e.target.value as Loader })} aria-label="Loader"><option value="fabric">Fabric</option><option value="forge">Forge</option><option value="vanilla">Vanilla</option></select>
        <input type="number" min={1024} step={512} placeholder="RAM w MB (puste = auto)" value={form.ramMb} onChange={(e) => setForm({ ...form, ramMb: e.target.value })} />
        <input className="zp-wide" placeholder="Argumenty Javy (puste = auto)" value={form.jvmArgs} onChange={(e) => setForm({ ...form, jvmArgs: e.target.value })} spellCheck={false} />
        <button className="btn primary" disabled={locked || busy} onClick={() => void submitProfile()}>{editing ? 'Zapisz' : 'Utwórz profil'}</button>
        {editing && <button className="btn" onClick={() => { setEditing(null); setForm({ ...form, name: '', ramMb: '', jvmArgs: '' }); }}>Anuluj</button>}
      </div>
      <div className="mods-results">{profiles.map((p) => <article className="mods-result" key={p.id}>
        <div className="mods-result-icon">MC</div>
        <div className="mods-result-copy"><strong>{p.name}</strong><small>{p.mcVersion} · {p.loader}{p.id === pid ? ' · aktywny' : ''}</small></div>
        <div className="zp-actions">
          <button className="btn small primary" disabled={p.id === pid} onClick={() => select(p.id)}>Wybierz</button>
          <button className="btn small" disabled={locked || busy} onClick={() => { const x = p as any; setEditing(p.id); setForm({ name: p.name, mcVersion: p.mcVersion, loader: p.loader, ramMb: x.ramMb ? String(x.ramMb) : '', jvmArgs: x.jvmArgs ?? '' }); }}>Edytuj</button>
          <button className="btn small" disabled={locked || busy} onClick={() => void run(async () => { unwrap(await ziple().duplicate(p.id)); await reload(); setMessage('Skopiowano profil.'); })}>Kopiuj</button>
          <button className="btn small" disabled={busy} onClick={() => void run(async () => { const r = unwrap(await ziple().exportProfile(p.id)); if (!r?.canceled) setMessage('Zapisano: ' + r.file); })}>Eksport</button>
          <button className="btn small danger" disabled={locked || busy} onClick={() => { if (window.confirm(`Usunąć profil „${p.name}”? Folder ze światami trafi do kosza.`)) void run(async () => { unwrap(await ziple().remove(p.id)); await reload(); }); }}>Usuń</button>
        </div>
      </article>)}{!profiles.length && <p className="mods-empty">Nie masz jeszcze profili.</p>}</div>
    </section>}
  </div>;
}
