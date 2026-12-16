const SCOPES = ["remote", "screen", "apps", "player", "content", "media"];
const ROUTES = [
  [/^\/(command|text|tap|swipe)(\?|$)/, "remote"],
  [/^\/status(\?|$)/, "player"],
  [/^\/(content|play)(\?|$)/, "content"],
  [/^\/screen(\?|$)/, "screen"],
  [/^\/cast(\?|$)/, "media"],
  [/^\/transfer\/(status|start|chunk|complete|cancel|download)(\?|$)/, "media"],
  [/^\/disconnect(\?|$)/, "remote"]
];
const MAX_BODY = 780000;
export class HayCastRoom {
  constructor(state) { this.state = state; }
  async fetch(request) {
    const url = new URL(request.url), role = url.searchParams.get("role");
    if (request.headers.get("Upgrade")?.toLowerCase() === "websocket") {
      const pair = new WebSocketPair(), client = pair[0], server = pair[1];
      if (role === "tv") {
        const secret = request.headers.get("Authorization")?.replace(/^Bearer\s+/i, "") || "";
        if (secret.length < 40) return new Response("Unauthorized", { status: 401 });
        const hash = await this.hash(secret), saved = await this.state.storage.get("tvHash");
        if (saved && saved !== hash) return new Response("Unauthorized", { status: 401 });
        if (!saved) await this.state.storage.put("tvHash", hash);
        for (const old of this.state.getWebSockets("tv")) try { old.close(4001, "TV reconnected"); } catch {}
        server.serializeAttachment({ role: "tv" });
        this.state.acceptWebSocket(server, ["tv"]);
        return new Response(null, { status: 101, webSocket: client });
      }
      if (role === "phone") {
        const code = url.searchParams.get("pairCode") || "";
        if (code) {
          const pairData = await this.state.storage.get("pair");
          if (!pairData || pairData.expires < Date.now() || pairData.code !== code) return new Response("Pair code expired", { status: 403 });
          const requestId = crypto.randomUUID(), name = (url.searchParams.get("name") || "Telefon / tablet").slice(0, 80);
          server.serializeAttachment({ role: "pending", requestId, name });
          this.state.acceptWebSocket(server, ["pending:" + requestId]);
          const tv = this.state.getWebSockets("tv")[0];
          if (!tv) { server.close(1013, "TV offline"); return new Response("TV offline", { status: 503 }); }
          tv.send(JSON.stringify({ type: "pair_request", requestId, deviceName: name }));
          return new Response(null, { status: 101, webSocket: client });
        }
        const token = url.searchParams.get("token") || "";
        if (token.length < 40) return new Response("Unauthorized", { status: 401 });
        const hash = await this.hash(token), record = await this.state.storage.get("phone:" + hash);
        if (!record || record.revoked || record.expires < Date.now()) return new Response("Unauthorized", { status: 401 });
        server.serializeAttachment({ role: "phone", hash, scopes: record.scopes || ["remote"], pending: {} });
        this.state.acceptWebSocket(server, ["phone"]);
        return new Response(null, { status: 101, webSocket: client });
      }
      return new Response("Invalid role", { status: 400 });
    }
    if (request.method === "POST" && url.pathname === "/pair/open") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), code = String(body.code || "");
      if (code.length < 24 || code.length > 128) return new Response("Invalid code", { status: 400 });
      await this.state.storage.put("pair", { code, expires: Date.now() + 180000 });
      return Response.json({ ok: true, expiresIn: 180 });
    }
    if (request.method === "POST" && url.pathname === "/pair/approve") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({}));
      const pending = this.state.getWebSockets("pending:" + String(body.requestId || ""))[0];
      if (!pending) return Response.json({ ok: false, error: "Bekleyen cihaz bulunamadı." }, { status: 404 });
      const scopes = Array.isArray(body.scopes) ? body.scopes.filter(x => SCOPES.includes(x)) : ["remote"];
      if (!scopes.length) return Response.json({ ok: false, error: "En az bir izin seçilmelidir." }, { status: 400 });
      const token = this.randomToken(), hash = await this.hash(token), attachment = pending.deserializeAttachment() || {};
      await this.state.storage.put("phone:" + hash, {
        name: attachment.name || "Telefon / tablet", created: Date.now(),
        expires: Date.now() + 2592000000, revoked: false, scopes
      });
      pending.send(JSON.stringify({ type: "approved", token, scopes }));
      pending.close(4000, "Reconnect with approved token");
      return Response.json({ ok: true });
    }
    if (request.method === "POST" && url.pathname === "/pair/reject") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), pending = this.state.getWebSockets("pending:" + String(body.requestId || ""))[0];
      if (pending) pending.close(4003, "Rejected by TV");
      return Response.json({ ok: true });
    }
    if (request.method === "GET" && url.pathname === "/devices") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const entries = await this.state.storage.list({ prefix: "phone:" });
      return Response.json({ devices: Array.from(entries, ([key, value]) => ({
        id: key.slice(6), name: value.name, scopes: value.scopes || [], created: value.created,
        expires: value.expires, revoked: !!value.revoked
      })) });
    }
    if (request.method === "POST" && url.pathname === "/phone/revoke") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), hash = String(body.tokenHash || "");
      if (!/^[a-f0-9]{64}$/i.test(hash)) return new Response("Invalid device id", { status: 400 });
      const record = await this.state.storage.get("phone:" + hash);
      if (record) await this.state.storage.put("phone:" + hash, { ...record, revoked: true });
      for (const phone of this.state.getWebSockets("phone")) if ((phone.deserializeAttachment() || {}).hash === hash) phone.close(4003, "Revoked by TV");
      return Response.json({ ok: true });
    }
    if (url.pathname === "/health") return Response.json({ ok: true, service: "HayCast Relay", protocol: 2 });
    return new Response("Not found", { status: 404 });
  }
  async authorizeTv(request) {
    const secret = (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "");
    const saved = await this.state.storage.get("tvHash");
    return secret.length >= 40 && !!saved && saved === await this.hash(secret);
  }
  async hash(value) {
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
    return Array.from(new Uint8Array(digest), b => b.toString(16).padStart(2, "0")).join("");
  }
  randomToken() { return Array.from(crypto.getRandomValues(new Uint8Array(32)), b => b.toString(16).padStart(2, "0")).join(""); }
  async webSocketMessage(socket, message) {
    const attachment = socket.deserializeAttachment() || {};
    let data;
    try { data = JSON.parse(typeof message === "string" ? message : new TextDecoder().decode(message)); }
    catch { socket.close(4000, "Invalid message"); return; }
    if (attachment.role === "tv" && data.type === "rpc_response" && typeof data.id === "string") {
      for (const phone of this.state.getWebSockets("phone")) {
        const state = phone.deserializeAttachment() || {}, pending = state.pending || {};
        const target = pending[data.id];
        if (target) {
          phone.send(JSON.stringify({ type: "rpc_response", id: data.id, status: Number(data.status) || 502, headers: data.headers || {}, body: String(data.body || "").slice(0, MAX_BODY) }));
          delete pending[data.id]; state.pending = pending; phone.serializeAttachment(state);
        }
      }
      return;
    }
    if (attachment.role !== "phone" || data.type !== "rpc") return;
    const id = String(data.id || ""), method = String(data.method || "GET").toUpperCase();
    const path = String(data.path || ""), body = String(data.body || "");
    const permission = ROUTES.find(([pattern]) => pattern.test(path))?.[1];
    if (!id || id.length > 100 || !["GET", "POST"].includes(method) || !permission ||
        !attachment.scopes?.includes(permission) || path.startsWith("//") || path.length > 2048 || body.length > MAX_BODY) {
      socket.send(JSON.stringify({ type: "rpc_response", id, status: 403, headers: {}, body: "İstek veya izin geçersiz." }));
      return;
    }
    const tv = this.state.getWebSockets("tv")[0];
    if (!tv) { socket.send(JSON.stringify({ type: "rpc_response", id, status: 503, headers: {}, body: "TV çevrimdışı." })); return; }
    const pending = attachment.pending || {};
    if (Object.keys(pending).length >= 8) { socket.send(JSON.stringify({ type: "rpc_response", id, status: 429, headers: {}, body: "Çok fazla eşzamanlı istek." })); return; }
    pending[id] = true; attachment.pending = pending; socket.serializeAttachment(attachment);
    tv.send(JSON.stringify({ type: "rpc", id, method, path, headers: data.headers || {}, body }));
  }
  async webSocketClose(socket) { try { socket.close(); } catch {} }
  async webSocketError(socket) { try { socket.close(1011, "Socket error"); } catch {} }
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url), match = url.pathname.match(/^\/v1\/([a-f0-9]{32})(\/.*)?$/i);
    if (!match) return url.pathname === "/health" ? Response.json({ ok: true, service: "HayCast Relay", protocol: 2 }) : new Response("Not found", { status: 404 });
    const id = env.HAYCAST_ROOMS.idFromName(match[1].toLowerCase()), stub = env.HAYCAST_ROOMS.get(id), target = new URL(request.url);
    target.pathname = match[2] || "/";
    return stub.fetch(new Request(target, request));
  }
};