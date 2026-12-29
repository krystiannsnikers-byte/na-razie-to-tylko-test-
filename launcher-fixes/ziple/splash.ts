import { BrowserWindow } from 'electron';

// A small square that appears the moment the .exe starts: the logo and a loading bar.
let splash: BrowserWindow | null = null;
let shownAt = 0;
const LOGO = '__LOGO__';

export function showSplash() {
  const html = `<!doctype html><meta charset="utf-8"><style>
html,body{margin:0;height:100%;overflow:hidden;background:transparent;font-family:'Segoe UI',system-ui,sans-serif;user-select:none}
.box{position:absolute;inset:0;border-radius:26px;border:1px solid #2b5c3b;background:radial-gradient(circle at 50% 38%,#17442a 0%,#0c1b11 55%,#070d09 100%);display:flex;flex-direction:column;align-items:center;justify-content:center;overflow:hidden}
img{width:96px;height:96px;margin-top:-14px;filter:drop-shadow(0 8px 24px rgba(46,238,110,.45));animation:in .45s ease-out both,pulse 1.8s ease-in-out .45s infinite}
h1{margin:14px 0 0;color:#d8f5e2;font-size:13px;font-weight:700;letter-spacing:.42em;padding-left:.42em;animation:in .5s ease-out .1s both}
.bar{position:absolute;left:30px;right:30px;bottom:28px;height:6px;border-radius:9px;background:#163021;overflow:hidden}
.bar i{position:absolute;left:0;top:0;bottom:0;width:100%;border-radius:9px;background:linear-gradient(90deg,#24c95c,#8dfbb2);transform-origin:left;animation:fill 3.2s cubic-bezier(.15,.7,.25,1) both}
.bar i:after{content:'';position:absolute;inset:0;background:linear-gradient(90deg,transparent,rgba(255,255,255,.55),transparent);animation:shine 1.1s linear infinite}
@keyframes in{from{opacity:0;transform:translateY(8px) scale(.92)}to{opacity:1;transform:none}}
@keyframes pulse{50%{filter:drop-shadow(0 8px 34px rgba(46,238,110,.8))}}
@keyframes fill{from{transform:scaleX(.04)}to{transform:scaleX(.96)}}
@keyframes shine{from{transform:translateX(-100%)}to{transform:translateX(100%)}}
</style><body><div class="box"><img src="data:image/png;base64,${LOGO}" alt=""><h1>ZIPLE</h1><div class="bar"><i></i></div></div></body>`;
  splash = new BrowserWindow({ width: 240, height: 240, frame: false, transparent: true, hasShadow: false, resizable: false, show: false, alwaysOnTop: true, skipTaskbar: true, center: true, webPreferences: { sandbox: true, javascript: false } });
  splash.once('ready-to-show', () => { shownAt = Date.now(); splash?.show(); });
  splash.loadURL('data:text/html;charset=utf-8,' + encodeURIComponent(html));
}

// Closed once the main window is ready (kept briefly so it never just flashes).
export function closeSplash() {
  if (!splash) return;
  const w = splash; splash = null;
  setTimeout(() => { if (!w.isDestroyed()) w.destroy(); }, Math.max(0, 500 - (Date.now() - shownAt)));
}
