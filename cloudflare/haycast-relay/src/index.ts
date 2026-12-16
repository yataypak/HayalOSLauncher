export class HayCastRoom {
  constructor(state) { this.state = state; }
  async fetch(request) {
    const url = new URL(request.url);
    const role = url.searchParams.get("role");
    if (request.headers.get("Upgrade")?.toLowerCase() === "websocket") {
      const pair = new WebSocketPair(), client = pair[0], server = pair[1];
      if (role === "tv") {
        const secret = url.searchParams.get("secret") || "";
        if (secret.length < 40) return new Response("Unauthorized", { status: 401 });
        const hash = await this.hash(secret), saved = await this.state.storage.get("tvHash");
        if (saved && saved !== hash) return new Response("Unauthorized", { status: 401 });
        if (!saved) await this.state.storage.put("tvHash", hash);
        for (const old of this.state.getWebSockets("tv")) try { old.close(4001, "TV reconnected"); } catch {}
        server.serializeAttachment({ role: "tv" }); this.state.acceptWebSocket(server, ["tv"]);
        return new Response(null, { status: 101, webSocket: client });
      }
      if (role === "phone") {
        const code = url.searchParams.get("pairCode") || "", token = url.searchParams.get("token") || "";
        if (code) {
          const pairData = await this.state.storage.get("pair");
          if (!pairData || pairData.expires < Date.now() || pairData.code !== code) return new Response("Pair code expired", { status: 403 });
          const requestId = crypto.randomUUID(), name = (url.searchParams.get("name") || "Device").slice(0, 80);
          server.serializeAttachment({ role: "pending", requestId, name }); this.state.acceptWebSocket(server, ["pending:" + requestId]);
          const tv = this.state.getWebSockets("tv")[0];
          if (!tv) return new Response("TV offline", { status: 503 });
          tv.send(JSON.stringify({ type: "pair_request", requestId, deviceName: name }));
          return new Response(null, { status: 101, webSocket: client });
        }
        if (token.length < 40) return new Response("Unauthorized", { status: 401 });
        const hash = await this.hash(token), record = await this.state.storage.get("phone:" + hash);
        if (!record || record.revoked || record.expires < Date.now()) return new Response("Unauthorized", { status: 401 });
        server.serializeAttachment({ role: "phone", hash }); this.state.acceptWebSocket(server, ["phone"]);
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
      if (!pending) return Response.json({ ok: false, error: "Pending device not found" }, { status: 404 });
      const token = this.randomToken(), hash = await this.hash(token), attachment = pending.deserializeAttachment() || {};
      await this.state.storage.put("phone:" + hash, { name: attachment.name || "Device", created: Date.now(), expires: Date.now() + 2592000000, revoked: false });
      pending.send(JSON.stringify({ type: "approved", token }));
      pending.close(4000, "Reconnect with issued token");
      return Response.json({ ok: true });
    }
    if (request.method === "POST" && url.pathname === "/pair/reject") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), pending = this.state.getWebSockets("pending:" + String(body.requestId || ""))[0];
      if (pending) pending.close(4003, "Rejected by TV");
      return Response.json({ ok: true });
    }
    if (request.method === "POST" && url.pathname === "/phone/revoke") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), hash = String(body.tokenHash || ""), record = await this.state.storage.get("phone:" + hash);
      if (record) await this.state.storage.put("phone:" + hash, { ...record, revoked: true });
      for (const phone of this.state.getWebSockets("phone")) if ((phone.deserializeAttachment() || {}).hash === hash) phone.close(4003, "Revoked");
      return Response.json({ ok: true });
    }
    if (url.pathname === "/health") return Response.json({ ok: true, service: "HayCast Relay", protocol: 1 });
    return new Response("Not found", { status: 404 });
  }
  async authorizeTv(request) {
    const header = request.headers.get("Authorization") || "", secret = header.startsWith("Bearer ") ? header.slice(7) : "";
    const saved = await this.state.storage.get("tvHash");
    return secret.length >= 40 && !!saved && saved === await this.hash(secret);
  }
  async hash(value) {
    const digest = await crypto.subtle.digest("SHA-256", new Uint8Array([...value].map(c => c.charCodeAt(0))));
    return Array.from(new Uint8Array(digest), b => b.toString(16).padStart(2, "0")).join("");
  }
  randomToken() { return Array.from(crypto.getRandomValues(new Uint8Array(32)), b => b.toString(16).padStart(2, "0")).join(""); }
  async webSocketMessage(socket, message) {
    const attachment = socket.deserializeAttachment() || {};
    let data; try { data = JSON.parse(typeof message === "string" ? message : new TextDecoder().decode(message)); } catch { socket.close(4000, "Invalid message"); return; }
    if (attachment.role === "tv" && data.type === "rpc_response") {
      for (const phone of this.state.getWebSockets("phone")) {
        const p = phone.deserializeAttachment() || {};
        if (p.pendingRpc === data.id) {
          phone.send(JSON.stringify({ type: "rpc_response", id: data.id, status: data.status || 502, headers: data.headers || {}, body: String(data.body || "").slice(0, 780000) }));
          p.pendingRpc = null; phone.serializeAttachment(p);
        }
      }
    }
    if (attachment.role === "phone" && data.type === "rpc") {
      const method = String(data.method || "GET").toUpperCase(), path = String(data.path || ""), body = String(data.body || "");
      const allow = /^\/(command|text|cast|status|pairing-status|transfer\/status|transfer\/start|transfer\/chunk|transfer\/complete|transfer\/cancel|transfer\/download|screen|content|disconnect)(\?|$|\/)/;
      if (!["GET", "POST"].includes(method) || !allow.test(path) || path.startsWith("//") || path.length > 2048 || body.length > 780000) {
        socket.send(JSON.stringify({ type: "rpc_response", id: data.id, status: 400, headers: {}, body: "Invalid relay request" })); return;
      }
      const tv = this.state.getWebSockets("tv")[0];
      if (!tv) { socket.send(JSON.stringify({ type: "rpc_response", id: data.id, status: 503, headers: {}, body: "TV offline" })); return; }
      const p = socket.deserializeAttachment() || {}; p.pendingRpc = String(data.id); socket.serializeAttachment(p);
      tv.send(JSON.stringify({ type: "rpc", id: data.id, method, path, headers: data.headers || {}, body }));
    }
  }
  async webSocketClose(socket) { try { socket.close(); } catch {} }
  async webSocketError(socket) { try { socket.close(1011, "Socket error"); } catch {} }
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url), match = url.pathname.match(/^\/v1\/([a-f0-9]{32})(\/.*)?$/i);
    if (!match) return url.pathname === "/health" ? Response.json({ ok: true, service: "HayCast Relay", protocol: 1 }) : new Response("Not found", { status: 404 });
    const id = env.HAYCAST_ROOMS.idFromName(match[1].toLowerCase()), stub = env.HAYCAST_ROOMS.get(id), target = new URL(request.url);
    target.pathname = match[2] || "/";
    return stub.fetch(new Request(target, request));
  }
};