const CACHE = 'islamic-app-v65';
const FILES = ['./', './index.html', './manifest.json', './icon-192.png', './icon-512.png', './config.js', './quran-lines.json', './fonts/AmiriQuran.woff2', './fonts/kfgqpc_hafs_uthmanic_script.ttf', './fonts/naskh-var.woff2', './fonts/plex-400.woff2', './fonts/plex-500.woff2', './fonts/plex-600.woff2', './fonts/plex-700.woff2'];
self.addEventListener('install', e => {
  // one missing optional file must never block the update: cache what we can, then take over
  e.waitUntil(caches.open(CACHE).then(c => Promise.all(FILES.map(f =>
    fetch(new Request(f, {cache: 'reload'})).then(r => { if (r.ok) return c.put(f, r); }).catch(() => null)
  ))));
  self.skipWaiting();
});
self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys().then(ks => {
      const stale = ks.filter(k => k !== CACHE);
      // a cache from an older version means this is an update, not a first visit;
      // only an update may reload the open windows, because on a first visit the page is still loading
      const isUpdate = stale.length > 0;
      return Promise.all(stale.map(k => caches.delete(k))).then(() => {
        if (!isUpdate) return null;
        return self.clients.matchAll({type: 'window'}).then(list => {
          list.forEach(c => { try { c.navigate(c.url); } catch (err) { /* the tab is gone */ } });
        });
      });
    })
  );
  self.clients.claim();
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  const url = new URL(e.request.url);
  if (url.origin !== location.origin) return;            // never touch calls to the database
  if (url.pathname.endsWith('/admin.html') || url.pathname.endsWith('/default-adhkar.json')) return;
  if (e.request.mode === 'navigate') {                     // pages: network first, cache only when offline
    // 'no-cache' revalidates against the server (cheap 304 when unchanged) instead of trusting the
    // browser's max-age=600 copy, so a new deploy shows up on the next open, not ten minutes later
    e.respondWith(fetch(e.request, {cache: 'no-cache'}).then(r => { const c = r.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return r; }).catch(() => caches.match(e.request).then(r => r || caches.match('./index.html'))));
    return;
  }
  if (url.pathname.indexOf('/audio/') >= 0) {              // adhan: cache on first play, then offline
    e.respondWith(caches.match(e.request).then(r => r || fetch(e.request).then(resp => { const c = resp.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return resp; }).catch(() => r)));
    return;
  }
  if (url.pathname.indexOf('/mushaf/') >= 0) {             // page images: cache first, fill on first view
    e.respondWith(caches.match(e.request).then(r => r || fetch(e.request).then(resp => { const c = resp.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return resp; }).catch(() => r)));
    return;
  }
  if (url.pathname.indexOf('/tafsir/') >= 0) {             // tafsir chunks: cache first, fill on first read
    e.respondWith(caches.match(e.request).then(r => r || fetch(e.request).then(resp => { const c = resp.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return resp; }).catch(() => r)));
    return;
  }
  if (url.pathname.indexOf('/fonts/') >= 0) {              // fonts: show the cached copy, refresh it in the background
    e.respondWith(caches.match(e.request).then(r => {
      const fresh = fetch(e.request, {cache: 'no-cache'}).then(resp => {
        if (resp && resp.ok) { const c = resp.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); }
        return resp;
      }).catch(() => r);
      return r || fresh;
    }));
    return;
  }
  if (url.pathname.endsWith('/config.js')) {              // settings: network first, cache as fallback
    e.respondWith(fetch(e.request, {cache: 'no-cache'}).then(r => { const c = r.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return r; }).catch(() => caches.match(e.request)));
    return;
  }
  if (/\/data\/.*manifest\.json$/.test(url.pathname)) {   // manifests: network decides, cache is only for offline
    e.respondWith(fetch(e.request, {cache: 'no-cache'}).then(r => { const c = r.clone(); caches.open(CACHE).then(x => x.put(e.request, c)); return r; }).catch(() => caches.match(e.request)));
    return;
  }
  e.respondWith(caches.match(e.request).then(r => r || fetch(e.request).catch(() => caches.match('./index.html'))));
});
