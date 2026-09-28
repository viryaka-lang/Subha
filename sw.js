/**
 * Subha service worker.
 * - App shell is precached so the app works fully offline.
 * - Page navigations: network-first (fresh HTML when online), cached fallback offline.
 * - Other same-origin assets: stale-while-revalidate (instant load, updated in background).
 * - Google Fonts (CSS + font files): runtime-cached so the fonts also work offline.
 * Bump CACHE_VERSION on every release so old caches are cleaned up.
 */
const CACHE_VERSION = 'v5';
const APP_CACHE = `subha-app-${CACHE_VERSION}`;
const FONT_CACHE = `subha-fonts-${CACHE_VERSION}`;

const APP_SHELL = [
  './',
  './index.html',
  './css/style.css',
  './js/athkarData.js',
  './js/app.js',
  './manifest.json',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/maskable-512.png',
  './icons/apple-touch-icon.png'
];

const FONT_HOSTS = ['fonts.googleapis.com', 'fonts.gstatic.com'];

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(APP_CACHE);
    // Cache files individually so one failure doesn't leave the whole cache empty.
    await Promise.all(APP_SHELL.map(async (url) => {
      try {
        const response = await fetch(url, { cache: 'reload' });
        if (response.ok) await cache.put(url, response);
      } catch (err) {
        console.warn('Precache failed:', url, err);
      }
    }));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keep = new Set([APP_CACHE, FONT_CACHE]);
    const keys = await caches.keys();
    await Promise.all(keys.filter((key) => !keep.has(key)).map((key) => caches.delete(key)));
    await self.clients.claim();
  })());
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);

  if (FONT_HOSTS.includes(url.hostname)) {
    event.respondWith(staleWhileRevalidate(request, FONT_CACHE, true));
    return;
  }

  if (url.origin !== self.location.origin) return;

  if (request.mode === 'navigate') {
    event.respondWith(networkFirstNavigation(request));
    return;
  }

  event.respondWith(staleWhileRevalidate(request, APP_CACHE, false));
});

async function networkFirstNavigation(request) {
  const cache = await caches.open(APP_CACHE);
  try {
    const response = await fetch(request);
    if (response.ok) cache.put('./index.html', response.clone());
    return response;
  } catch (err) {
    return (await cache.match('./index.html')) ||
      (await cache.match(request, { ignoreSearch: true })) ||
      Response.error();
  }
}

async function staleWhileRevalidate(request, cacheName, allowOpaque) {
  const cache = await caches.open(cacheName);
  const cached = await cache.match(request, { ignoreSearch: !allowOpaque });

  const network = fetch(request).then((response) => {
    const cacheable = response.ok || (allowOpaque && response.type === 'opaque');
    if (cacheable) cache.put(request, response.clone());
    return response;
  }).catch(() => null);

  if (cached) return cached;
  const response = await network;
  return response || Response.error();
}
