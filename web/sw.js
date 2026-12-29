const CACHE_NAME = 'shajara-web-v12';
const APP_SHELL = [
  './',
  './index.html',
  './styles.css',
  './manifest.json',
  './assets/logo.jpg',
  './assets/hero.jpg',
  './js/config.js',
  './js/firebase-api.js',
  './js/tree-engine.js',
  './js/ui-components.js',
  './js/tree-viewer.js',
  './js/views-secondary.js',
  './js/main.js'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL)).catch(() => {})
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.endsWith('firebase-config.js')) {
    event.respondWith(fetch(req, { cache: 'no-store' }).catch(() => new Response('window.SHAJARA_FIREBASE_CONFIG=null;', { headers: { 'content-type': 'application/javascript' } })));
    return;
  }
  const isCode = req.mode === 'navigate' || /\.(html|js|css)$/i.test(url.pathname);
  event.respondWith(
    fetch(req, isCode ? { cache: 'no-store' } : undefined)
      .then((res) => {
        if (res && res.status === 200) {
          const copy = res.clone();
          caches.open(CACHE_NAME).then((c) => c.put(req, copy));
        }
        return res;
      })
      .catch(() => caches.match(req))
  );
});
