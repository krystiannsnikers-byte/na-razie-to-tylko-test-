import { useEffect, useState } from 'react';
import { useT, useLang, type Key } from '../i18n';
import { useApp, errKey } from '../state';
import { useBiki } from '../biki';
import { useSettings } from '../settings';
import type { NewsItem, Hardware } from '../global';
import { ServersPanel } from '../components/ServersPanel';
import * as Ic from '../components/icons';
import hero from '../assets/hero.jpg';
import logo from '../assets/logo.svg';
import { Head } from '../components/Head';
import { useAccountSkin } from '../skin';
import type { PageId } from '../components/Sidebar';

export function Home({ go }: { go: (p: PageId) => void }) {
  const t = useT(); const lang = useLang();
  const { auth, profiles, selected, select, game, play, stop, signIn, code } = useApp();
  const biki = useBiki();
  const [offlineNick, setOfflineNick] = useState('');
  useEffect(() => { window.biki.store.get('offlineNick').then((value) => setOfflineNick(typeof value === 'string' ? value : '')).catch(() => {}); }, []);
  const nickname = biki.me?.nickname ?? auth.profile?.name ?? (offlineNick || null);
  const accountSkin = useAccountSkin(nickname);
  const { settings, update } = useSettings();
  const [news, setNews] = useState<NewsItem[]>([]);
  const [hw, setHw] = useState<Hardware | null>(null);
  useEffect(() => { window.biki.perfScan().then((r) => setHw(r.data ?? null)); }, []); // hardware is read as soon as the launcher opens
  const [codeIn, setCodeIn] = useState(''); const [msg, setMsg] = useState<{ ok: boolean; text: string } | null>(null);
  useEffect(() => { if (biki.configured) window.biki.biki.news().then((r) => setNews(r.data?.news ?? [])); }, [biki.configured]);

  const busy = game.state !== 'idle';
  const premium = settings.playMode === 'premium';
  const statusText = game.state === 'running' ? t('home.running') : game.state === 'preparing' ? t(`prep.${game.message ?? 'files'}` as Key) : t('home.idle');
  const canOffline = !!biki.me?.nickname || !!offlineNick.trim();

  let action;
  if (game.state === 'running') action = <button className="play stop" onClick={stop}>{t('home.stop')}</button>;
  else if (busy) action = <button className="play" disabled><span className="spinner" />{statusText}</button>;
  else if (!selected) action = <button className="play" onClick={() => go('versions')}>{t('home.needProfile')}</button>;
  else if (premium && !auth.signedIn) action = <button className="play" onClick={signIn} disabled={!!code}>{t('home.needSignIn')}</button>;
  else if (!premium && !canOffline) action = <button className="play" onClick={() => biki.login()}>{t('biki.signIn')}</button>;
  else action = <button className="play" onClick={play}><Ic.Play />{t('home.play')}</button>;

  const redeem = async () => {
    const r = await window.biki.biki.redeem(codeIn);
    if (r.data) { setMsg({ ok: true, text: t('home.redeemed').replace('{n}', String(r.data.coins)) }); biki.setBalance(r.data.balance); setCodeIn(''); } else setMsg({ ok: false, text: t(errKey(r.error)) });
  };

  const tiles: { page: PageId; title: string; text: string; icon: JSX.Element }[] = [
    { page: 'mods', title: 'Mody', text: 'Szukaj, instaluj, profile', icon: <Ic.Cube /> },
    { page: 'store', title: 'Sklep', text: biki.me ? `${biki.me.balance} monet` : 'Peleryny, emotki, czapki', icon: <Ic.Store /> },
    { page: 'wardrobe', title: 'Garderoba', text: 'Skiny i kosmetyki', icon: <Ic.Shirt /> },
    { page: 'versions', title: 'Wersje', text: `Twoje profile: ${profiles.length}`, icon: <Ic.Play /> },
  ];

  return (
    <div className="page zhome">
      <section className="zhero" style={{ backgroundImage: `linear-gradient(100deg, rgba(5,12,8,.92) 0%, rgba(5,12,8,.55) 55%, rgba(5,12,8,.15) 100%), url(${hero})` }}>
        <div className="zhero-brand"><img src={logo} alt="" /><div><strong>ZIPLE CLIENT</strong><small>{game.state === 'running' ? 'Gra działa' : busy ? statusText : 'Gotowy do gry'}</small></div></div>
        <div className="zhero-hello">
          <Head skin={accountSkin} size={68} />
          <div><h1>{nickname ? `Cześć, ${nickname}!` : 'Cześć!'}</h1><p>{selected ? `${selected.mcVersion} · ${selected.loader}` : 'Wybierz wersję, żeby zacząć'}{hw ? ` · ${hw.recommendedRamMb} MB RAM` : ''}</p></div>
        </div>
        <div className="zlaunch">
          <label className="zpick"><span>Profil</span>
            <select value={selected?.id ?? ''} disabled={busy || !profiles.length} onChange={(e) => select(e.target.value)}>
              {!profiles.length && <option value="">{t('home.notSelected')}</option>}
              {profiles.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select></label>
          <div className="seg" role="radiogroup" aria-label={t('home.mode')}>
            <button role="radio" aria-checked={!premium} className={!premium ? 'on' : ''} onClick={() => update({ playMode: 'offline' })} disabled={busy}>{t('home.modeOffline')}</button>
            <button role="radio" aria-checked={premium} className={premium ? 'on' : ''} onClick={() => update({ playMode: 'premium' })} disabled={busy}>{t('home.modePremium')}</button>
          </div>
          {action}
        </div>
        {premium && !auth.signedIn && <p className="hint">{t('home.needMs')}</p>}
        {game.error && <p className="error" role="alert">{t(errKey(game.error))}</p>}
      </section>

      <nav className="ztiles">
        {tiles.map((x) => <button key={x.page} className="ztile" onClick={() => go(x.page)}><span>{x.icon}</span><strong>{x.title}</strong><small>{x.text}</small></button>)}
      </nav>

      <div className="zcols">
        <ServersPanel canPlay={!busy && ((premium && auth.signedIn) || (!premium && canOffline)) && !!selected} go={go} />
        {(news.length > 0 || biki.me) && <div className="zside">
          {news.length > 0 && <section className="panel"><h2>{t('home.news')}</h2>{news.map((n) => (
            <article key={n.id} className="news"><small>{n.kind}</small><strong>{lang === 'pl' ? n.title_pl : n.title_en}</strong><p>{lang === 'pl' ? n.body_pl : n.body_en}</p></article>))}</section>}
          {biki.me && <section className="panel redeem"><h2>{t('home.redeem')}</h2>
            <div className="dir"><input value={codeIn} onChange={(e) => setCodeIn(e.target.value)} placeholder="XXXXX-XXXXX-XXXXX" maxLength={24} />
              <button className="btn small primary" onClick={redeem} disabled={!codeIn.trim()}>{t('home.redeemBtn')}</button></div>
            {msg && <p className={msg.ok ? 'ok' : 'error'} role="status">{msg.text}</p>}</section>}
        </div>}
      </div>
    </div>
  );
}
