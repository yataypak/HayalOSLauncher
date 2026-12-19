const PREFIX = "haycast-shell:" + self.registration.scope + ":";
const CACHE = PREFIX + "v55";
const SHELL = ["./", "./index.html", "./manifest.webmanifest", "./icon.svg"];
self.addEventListener("install", event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(SHELL.map(path => new Request(new URL(path,self.registration.scope),{cache:"reload"})))));
});
self.addEventListener("message", event => {
  if (event.data?.type === "HAYCAST_SKIP_WAITING") event.waitUntil(self.skipWaiting());
});
self.addEventListener("activate", event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(key => key.startsWith(PREFIX) && key !== CACHE).map(key => caches.delete(key)))).then(()=>self.clients.claim()));
});
self.addEventListener("fetch", event => {
  const request = event.request;
  if(request.method !== "GET") return;
  const url = new URL(request.url), scope = new URL(self.registration.scope);
  if(url.origin!==scope.origin||!url.pathname.startsWith(scope.pathname))return;
  const path=url.pathname.slice(scope.pathname.length);
  if(request.mode==="navigate" && (path===""||path==="index.html")){
    event.respondWith(fetch(request).catch(()=>caches.open(CACHE).then(cache=>cache.match(new URL("./index.html",scope)))));
    return;
  }
  if(["index.html","manifest.webmanifest","icon.svg"].includes(path)){
    event.respondWith(caches.open(CACHE).then(cache=>fetch(request).then(response=>{if(response.ok)cache.put(request,response.clone());return response}).catch(()=>cache.match(request))));
  }
  // Authenticated API calls and media always use the network.
});
