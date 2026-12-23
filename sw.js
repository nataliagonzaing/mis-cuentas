// Guarda la app en el celular para que abra sin internet.
// Al publicar cambios, subir el número de versión.
const V = 'mis-cuentas-10';
const FILES = ['./', 'index.html', 'font.css', 'manifest.json', 'icon-192.png', 'icon-512.png',
  'logos/galicia.png', 'logos/uala.png', 'logos/personalpay.png', 'logos/naranjax.png', 'logos/mercadopago.png', 'logos/provincia.png', 'logos/nacion.png', 'logos/macro.png', 'logos/hipotecario.png', 'logos/ciudad.png', 'logos/cabal.png', 'logos/maestro.png', 'logos/mastercard.png', 'logos/amex.png', 'logos/visa.png', 'logos/brubank.png', 'logos/patagonia.png', 'logos/supervielle.png', 'logos/icbc.png', 'logos/credicoop.png'];
self.addEventListener('install', e => e.waitUntil(caches.open(V).then(c => c.addAll(FILES)).then(() => self.skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k.startsWith('mis-cuentas-') && k !== V).map(k => caches.delete(k)))).then(() => self.clients.claim())));
self.addEventListener('fetch', e => { if (e.request.method === 'GET') e.respondWith(caches.match(e.request, { ignoreSearch: true }).then(r => r || fetch(e.request))); });
