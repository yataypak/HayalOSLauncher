#!/usr/bin/env python3
"""Capture actual HayalOS UI screens from the installed APK on an Android TV emulator."""
import json, re, subprocess, sys, time
from pathlib import Path
from io import BytesIO
import xml.etree.ElementTree as ET
from PIL import Image

OUT = Path("docs/screenshots/tv-emulator")
OUT.mkdir(parents=True, exist_ok=True)
for stale in OUT.iterdir():
    if stale.is_file():
        stale.unlink()
PKG = "com.hayalos.launcher.debug"
ACTIVITY = "com.hayalos.launcher.MainActivity"
COMPONENT = PKG + "/" + ACTIVITY
records = []

def adb(args, capture=False, check=True, timeout=20):
    proc = subprocess.run(["adb", *args], stdout=subprocess.PIPE if capture else None,
                          stderr=subprocess.PIPE if capture else None, timeout=timeout)
    if check and proc.returncode:
        raise subprocess.CalledProcessError(proc.returncode, proc.args, proc.stdout, proc.stderr)
    return proc.stdout if capture else b""

def screen_size():
    raw = adb(["shell", "wm", "size"], capture=True, check=False).decode("utf-8", "replace")
    match = re.search(r"(?:Physical|Override) size:\s*(\d+)x(\d+)", raw)
    return tuple(map(int, match.groups())) if match else (1920, 1080)

WIDTH, HEIGHT = screen_size()

def ui_tree():
    try:
        adb(["shell", "uiautomator", "dump", "/sdcard/hayalos-window.xml"], timeout=18)
        raw = adb(["shell", "cat", "/sdcard/hayalos-window.xml"], capture=True, timeout=8)
        root = ET.fromstring(raw.decode("utf-8", "replace"))
        parents = {child: parent for parent in root.iter() for child in list(parent)}
        return root, parents
    except Exception as exc:
        print("WARN UI tree:", str(exc)[:180])
        return None, {}

def center(bounds):
    match = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
    if not match:
        return None
    x1, y1, x2, y2 = map(int, match.groups())
    return ((x1+x2)//2, (y1+y2)//2) if x2 > x1 and y2 > y1 else None

def scroll_column(attempt):
    # Settings uses a left category rail and a separate scrollable content pane.
    x = int(WIDTH * (0.12 if attempt % 2 == 0 else 0.68))
    adb(["shell", "input", "swipe", str(x), str(int(HEIGHT*.82)),
         str(x), str(int(HEIGHT*.33)), "300"], check=False, timeout=8)

def tap(label, timeout=7):
    current = foreground_component()
    if not current.startswith(PKG + "/"):
        adb(["shell", "input", "keyevent", "4"], check=False, timeout=8)
        adb(["shell", "am", "start", "-W", "-n", COMPONENT], check=False, timeout=30)
        time.sleep(1.5)
    deadline = time.monotonic() + timeout
    attempt = 0
    while time.monotonic() < deadline:
        root, parents = ui_tree()
        if root is not None:
            exact, partial = [], []
            for node in root.iter("node"):
                value = (node.attrib.get("text") or node.attrib.get("content-desc") or "").strip()
                if value.casefold() == label.casefold():
                    exact.append(node)
                elif label.casefold() in value.casefold():
                    partial.append(node)
            for node in exact or partial:
                current, chosen = node, node
                while current is not None:
                    if current.attrib.get("clickable") == "true" and center(current.attrib.get("bounds")):
                        chosen = current
                        break
                    current = parents.get(current)
                point = center(chosen.attrib.get("bounds"))
                if point:
                    adb(["shell", "input", "tap", str(point[0]), str(point[1])], timeout=8)
                    time.sleep(1.1)
                    print("TAPPED", label)
                    return True
        scroll_column(attempt)
        attempt += 1
        time.sleep(0.25)
    print("WARN label not found:", label)
    return False

def back():
    adb(["shell", "input", "keyevent", "4"], check=False, timeout=8)
    time.sleep(1.0)

def menu():
    adb(["shell", "input", "keyevent", "82"], check=False, timeout=8)
    time.sleep(1.3)

def foreground_component():
    # Read the actual focused/resumed component, not a package mention elsewhere.
    checks = [
        (["shell", "dumpsys", "window"], r"mCurrentFocus=.*?\s([A-Za-z0-9_.]+/[A-Za-z0-9_.$]+)"),
        (["shell", "dumpsys", "activity", "activities"], r"(?:mResumedActivity|topResumedActivity).*?([A-Za-z0-9_.]+/[A-Za-z0-9_.$]+)")
    ]
    for command, pattern in checks:
        try:
            output = adb(command, capture=True, check=False, timeout=30).decode("utf-8", "replace")
            match = re.search(pattern, output)
            if match:
                return match.group(1)
        except Exception as exc:
            print("WARN foreground check:", str(exc)[:160])
    return ""

def launch():
    # Android TV HOME role + package HOME assignment, as in proven TV launcher CI.
    component = COMPONENT
    adb(["shell", "cmd", "role", "add-role-holder", "--user", "0",
         "android.app.role.HOME", PKG], check=False, timeout=30)
    adb(["shell", "cmd", "package", "set-home-activity", component],
        check=False, timeout=30)
    adb(["shell", "am", "force-stop", PKG], check=False, timeout=15)
    adb(["shell", "input", "keyevent", "KEYCODE_HOME"], check=False, timeout=15)

    deadline = time.monotonic() + 45
    while time.monotonic() < deadline:
        current = foreground_component()
        if current.startswith(PKG + "/"):
            print("VERIFIED_FOREGROUND", current)
            return
        time.sleep(2)

    print("WARN HOME did not foreground HayalOS; trying explicit activity.")
    adb(["shell", "am", "start", "-W", "-n", component], check=False, timeout=45)
    deadline = time.monotonic() + 30
    while time.monotonic() < deadline:
        current = foreground_component()
        if current.startswith(PKG + "/"):
            print("VERIFIED_FOREGROUND", current)
            return
        if "permissioncontroller" in current.lower() or "grantpermissions" in current.lower():
            adb(["shell", "input", "keyevent", "4"], check=False, timeout=8)
            time.sleep(1)
            adb(["shell", "am", "start", "-W", "-n", component], check=False, timeout=30)
        time.sleep(2)

    current = foreground_component()
    print("ERROR HayalOS is not foreground:", current or "unknown")
    raise RuntimeError("HayalOS ön planda doğrulanamadı; sahte ekran görüntüsü kaydedilmeyecek.")

def shot(name, note):
    try:
        current = foreground_component()
        if not current.startswith(PKG + "/"):
            raise RuntimeError("Önde HayalOS yok: " + (current or "unknown"))
        raw = adb(["exec-out", "screencap", "-p"], capture=True, timeout=30)
        image = Image.open(BytesIO(raw)).convert("RGB")
        if image.width < 640 or image.height < 360:
            raise RuntimeError(f"Beklenmeyen ekran boyutu: {image.width}x{image.height}")
        if image.width > 1440:
            image = image.resize((1440, round(image.height * 1440 / image.width)), Image.Resampling.LANCZOS)
        path = OUT / (name + ".webp")
        image.save(path, "WEBP", quality=86, method=6)
        records.append({"file": path.name, "capture": "Android emulator 1920x1080 landscape / real HayalOS APK / TV layout",
                        "resolution": f"{image.width}x{image.height}", "note": note})
        print("CAPTURED", path.name, f"{image.width}x{image.height}")
        return True
    except Exception as exc:
        print("WARN screenshot", name, str(exc)[:180])
        return False

def enter_settings():
    return tap("Ayarlar", 10)

def capture_setting(label, name, note):
    if tap(label, 7):
        shot(name, note)

def capture_subpage(category, row, name, note):
    if not tap(category, 7):
        return
    if tap(row, 7):
        shot(name, note)
        back()

# Only capture screens reached by the verified TV navigation path.
# Avoid guessed category names: duplicate labels can otherwise capture the wrong page.
launch()
menu()
shot("02-kontrol-merkezi", "Gerçek Kontrol Merkezi; ana ekrandan kumandanın MENU tuşuyla açıldı.")
menu()

if not enter_settings():
    back()
    if not enter_settings():
        raise RuntimeError("Ayarlar ekranına ulaşılamadı.")

shot("03-ayarlar-genel", "HayalOS Ayarlar ana ekranı ve kategori gezinme alanı.")

# The left navigation item returns to the actual home page.
if tap("Ana ekran", 8):
    shot("05-ana-ekran", "Gerçek HayalOS ana ekranı; sol ana gezinme alanı ve uygulama rafları.")
else:
    print("WARN Ana ekrana dönülemedi; ana ekran görüntüsü atlandı.")

if tap("Uygulamalar", 8):
    shot("35-uygulama-merkezi", "Ana gezinmeden açılan gerçek Uygulama Merkezi; temiz test cihazındaki kurulu uygulamalar.")
else:
    print("WARN Uygulama Merkezi açılamadı; bu görüntü atlandı.")

if tap("Favoriler", 8):
    shot("36-favoriler", "Gerçek Favoriler ekranı; ilk kurulumda henüz favori eklenmediyse boş görünür.")
else:
    print("WARN Favoriler ekranı açılamadı; bu görüntü atlandı.")

# Additional first-level TV pages. These are real app screens; empty states are retained as-is.
if tap("Ana ekran", 8):
    if tap("Oyunlar", 8):
        shot("37-oyun-merkezi", "HayalOS yerleşik Oyun Merkezi; dört yerel oyunun gerçek seçim ekranı.")
    else:
        print("WARN Oyun Merkezi açılamadı; bu görüntü atlandı.")

if tap("Ana ekran", 8):
    if tap("Canlı TV", 8):
        shot("38-canli-tv", "Canlı TV / IPTV ekranı; test ortamında kişisel yayın kaynağı eklenmemiştir.")
    else:
        print("WARN Canlı TV açılamadı; bu görüntü atlandı.")

if tap("Ana ekran", 8):
    if tap("Kütüphane", 8):
        shot("39-medya-kutuphanesi", "Medya Merkezi / Kütüphane ekranı; test ortamında medya oturumu bulunmayabilir.")
    else:
        print("WARN Kütüphane açılamadı; bu görüntü atlandı.")

manifest = {
    "source": "Actual HayalOS debug APK installed and launched on Android TV profile emulator",
    "branch": "4.2.0",
    "app_package": PKG,
    "resolution": f"{WIDTH}x{HEIGHT}",
    "screenshots": records
}
(OUT / "screenshots.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
print("TOTAL_SCREENSHOTS=" + str(len(records)))
if len(records) < 5:
    sys.exit("Beşten az doğrulanmış TV ekranı yakalandı; iş akışı başarısız sayılacak.")
