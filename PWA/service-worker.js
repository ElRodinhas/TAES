/* Caches only the app shell; household data remains in localStorage. */
const CACHE_NAME = 'smart-pantry-shell-v12';
const APP_FILES = [
  './', './index.html', './styles.css', './js/shared/window-switching-menu.js', './js/household/app.js', './js/household/profiles.js', './js/scanner/barcode-validation.js', './js/backup/import-export.js', './manifest.webmanifest',
  './icons/icon-192.png', './icons/icon-512.png',
  './scan.html', './js/scanner/scanner.js', './pantry.html', './js/pantry/pantry.js', './js/shared/ingredient-units.js',
  './recipes.html', './js/recipes/recipes.js', './js/recipes/generated-recipes.js', './js/shared/date-utils.js',
  './saved-recipes.html', './js/recipes/recipe-book.js', './shopping-list.html', './js/shopping-list/shopping-list.js'
];

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_FILES)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) => Promise.all(keys.filter((key) => key.startsWith('smart-pantry-shell-') && key !== CACHE_NAME).map((key) => caches.delete(key))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (event.request.method !== 'GET' || url.origin !== self.location.origin || url.pathname.startsWith('/api/')) return;
  event.respondWith(
    fetch(event.request)
      .then((response) => {
        if (response.ok) {
          const copy = response.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        }
        return response;
      })
      .catch(() => caches.match(event.request))
  );
});
