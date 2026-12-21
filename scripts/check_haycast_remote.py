"""Check both remote distributions and the server-side action/permission contract."""
from pathlib import Path
import re

base = Path("haycast-pwa")
embedded = Path("app/src/main/assets/haycast")
for name in ("index.html", "sw.js", "manifest.webmanifest", "icon.svg"):
    assert (base / name).read_bytes() == (embedded / name).read_bytes(), f"HayCast copies differ: {name}"
html = (base / "index.html").read_text(encoding="utf-8")
server = Path("app/src/main/java/com/hayalos/launcher/HayTvPhoneRemote.kt").read_text(encoding="utf-8")
def kotlin_set(name):
    match = re.search(r"\b" + name + r"\s*=\s*setOf\(([^)]*)\)", server)
    assert match, name
    return set(re.findall(r'"([^"]+)"', match.group(1)))
allowed = kotlin_set("ALLOWED_ACTIONS")
buttons = set(re.findall(r'data-action="([a-z_]+)"', html))
assert buttons <= allowed, f"Unrecognized button commands: {buttons - allowed}"
scope = re.search(r"const playerCommandScopes=new Set\(\[([^\]]*)\]\)", html)
assert scope
assert set(re.findall(r"'([^']+)'", scope.group(1))) == kotlin_set("PLAYER_ACTIONS"), "Player scope mismatch"
assert "command('digit_'+i)" in html
assert 'action.startsWith("digit_")' in server
assert "mutableCommands.subscriptionCount.value == 0" in server
scripts = re.findall(r"<script>(.*?)</script>", html, flags=re.S)
assert len(scripts) in (1, 2)
Path("/tmp/haycast-inline.js").write_text("\n;\n".join(scripts), encoding="utf-8")
import json
worker = Path("cloudflare/haycast-relay/src/index.ts").read_text(encoding="utf-8")
for constant, filename in (("UI_HTML", "index.html"), ("UI_MANIFEST", "manifest.webmanifest"), ("UI_SW", "sw.js"), ("UI_ICON", "icon.svg")):
    line = next(line for line in worker.splitlines() if line.startswith("const " + constant + " = "))
    assert json.loads(line.split(" = ", 1)[1].removesuffix(";")) == (base / filename).read_text(encoding="utf-8"), f"Relay serves stale {filename}"
assert "beforeinstallprompt" in html and "appinstalled" in html and "updateViaCache" in html
print(f"Validated {len(buttons)} static controls, numeric keys, permission scopes and matching PWA copies.")

# PWA settings and drawer controls have concrete bindings, not demo-only callbacks.
for button in ("pwaClose","pwaRemote","pwaFull","pwaShortcuts","pwaUpdate","pwaInstall","pwaPermissions","pwaAbout","pwaGuide","pwaContact","pwaReport"):
    assert f'id="{button}"' in html and f"$('{button}').onclick=" in html, f"Unbound drawer button: {button}"
for preference in ("size","radius","gap","style","theme","background","labels","motion","haptics","layout","padHeight","keyHeight","openInput","longPress","doubleTap","deadzone","repeat","reconnect","autoUpdate","physicalKeys"):
    assert f"'{preference}'," in html, f"Missing settings editor: {preference}"
assert "localStorage.setItem(prefsKey" in html and "normalizePrefs" in html and "applyPrefs()" in html
assert "v62" in (base / "sw.js").read_text(encoding="utf-8")
print("Validated advanced preferences, local persistence and drawer bindings.")

# V8 groups, keyboard and Android section routes.
for token in ('v8system','v8main','v8split','v8numbers','v8apps','v8input','v8media','v8tools','v8deck','v8lcd','v8SettingsTabs','v8LastCheck'):
    assert token in html, token
assert "[1,2,3,4,5,6,7,8,9,'←',0,'OK']" in html
for action in ('open_haytv','open_hayapps','open_haygame','open_hayfeed'):
    assert action in allowed and action in buttons, action
assert set(re.findall(r'data-vp="([a-z_0-9]+)"',html)) <= allowed | kotlin_set("NATIVE_GAMEPAD_ACTIONS")
print("Validated V8 grouping, numeric order, gamepad actions and section shortcuts.")

assert "isNativeGamepadAction" in server and "dispatchNativeRemoteGamepad" in Path("app/src/main/java/com/hayalos/launcher/MainActivity.kt").read_text(encoding="utf-8")
assert "gamepad_l3" in html and "axis_" in html
