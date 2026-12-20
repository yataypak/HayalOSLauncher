"""HayCast UI runtime regression (Chromium + mock TV; no hardware required)."""
from pathlib import Path
import json
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
import threading
from playwright.sync_api import sync_playwright

root = Path("haycast-pwa").resolve()
calls = []
class Handler(SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs): super().__init__(*args, directory=str(root), **kwargs)
    def log_message(self, *args): pass
    def reply(self, obj):
        raw = json.dumps(obj).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)
    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/pairing-status": return self.reply({"approved": True, "connected": True, "scopes": ["remote","apps","player"], "token": "mock-token"})
        if path == "/installed-apps": return self.reply({"items":[{"packageName":"test.youtube","label":"YouTube"},{"packageName":"test.other","label":"Other TV App"}]})
        if path == "/status": return self.reply({"title":"Mock TV","playing":False})
        return super().do_GET()
    def do_POST(self):
        path = self.path.split("?")[0]
        raw = self.rfile.read(int(self.headers.get("Content-Length", "0")))
        calls.append((path,json.loads(raw or b"{}")))
        self.reply({"ok":True})

server=ThreadingHTTPServer(("127.0.0.1",0),Handler)
threading.Thread(target=server.serve_forever,daemon=True).start()
url=f"http://127.0.0.1:{server.server_port}/index.html?token=mock-token"
try:
    with sync_playwright() as p:
        browser=p.chromium.launch(headless=True,args=["--no-sandbox"])
        page=browser.new_page(viewport={"width":390,"height":844},service_workers="block")
        errors=[]
        page.on("pageerror",lambda e: errors.append(str(e)))
        page.goto(url)
        page.locator("#shortcuts button").first.wait_for()
        if page.locator('#haycastInstallNotice').is_visible(): page.locator('#haycastInstallLater').click()
        page.wait_for_function("document.getElementById('remoteFeedback').textContent.includes('Mock TV') || document.getElementById('remoteFeedback').textContent.includes('TV bağlı')")
        assert page.locator("#numbers button").all_text_contents()==["1","2","3","4","5","6","7","8","9","←","0","OK"]
        assert page.locator("#shortcuts button").count()==6
        assert page.locator("#inputFold").is_hidden()
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth")
        before=page.locator(".v8media").evaluate('(e) => e.offsetTop')
        page.locator("#inputToggle").click()
        page.locator("#inputFold").wait_for(state="visible")
        page.locator("#row1 button").first.click()
        assert page.locator("#text").input_value().lower()=="q"
        page.locator("#sendtext").click()
        page.wait_for_function("document.getElementById('text').value === ''")
        assert any(path=="/text" for path,_ in calls)
        assert page.locator(".v8media").evaluate("(e) => e.offsetTop")>before
        page.locator("#inputToggle").click()
        assert page.locator("#inputFold").is_hidden()
        page.locator("[data-action=home]").click()
        page.wait_for_function("document.getElementById('remoteFeedback').textContent.includes('Komut TV')")
        assert any(path=="/command" and body.get("action")=="home" for path,body in calls)
        page.locator("#pwaEdge").click()
        page.locator("#pwaShortcuts").click()
        page.locator("#shortcutEditor input").first.fill("Video")
        page.locator("#shortcutEditor select").first.select_option("test.other")
        page.locator("#saveShortcuts").click()
        page.locator("#close").click()
        assert page.locator("#shortcuts button").first.inner_text()=="Video"
        page.locator("#shortcuts button").first.click()
        page.wait_for_timeout(400)
        assert any(path=="/launch-app" and body.get("packageName")=="test.other" for path,body in calls)
        page.locator("#pwaEdge").click()
        page.locator("#pwaDrawer [data-open=settings]").click()
        page.locator("#v8SettingsTabs button").nth(1).click()
        page.locator("#pref_layout").select_option("en")
        page.locator("#savePwaPrefs").click()
        page.locator("#close").click()
        page.locator("#inputToggle").click()
        assert page.locator("#row1 button").count()==10
        page.locator("#inputToggle").click()
        page.set_viewport_size({"width":844,"height":390})
        page.locator("#pwaEdge").click()
        page.locator("#pwaDrawer [data-open=gamepad]").click()
        page.locator(".v8deck").wait_for(state="visible")
        assert page.locator(".v8stick").count()==2
        assert page.evaluate("document.getElementById('dialogBody').scrollWidth <= document.getElementById('dialogBody').clientWidth + 2")
        for _ in range(3): page.locator("#v8Profile").click()
        assert "OYUN" in page.locator("#v8Profile").inner_text()
        page.locator(".v8diamond [data-vp=a]").click()
        page.wait_for_timeout(400)
        assert any(path=="/command" and body.get("action")=="gamepad_a" for path,body in calls)
        page.locator("#close").click()
        page.locator("#pwaEdge").click()
        page.locator("#pwaUpdate").click()
        assert page.locator("#v8LastCheck").is_visible()
        assert not errors, errors
        browser.close()
        print("HayCast Chromium UI, keyboard, shortcuts, gamepad and update screen passed.")
finally:
    server.shutdown()
