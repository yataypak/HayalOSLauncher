#!/usr/bin/env python3
"""Capture actual HayalOS UI screens from the installed APK on an Android TV emulator."""
import json, re, subprocess, sys, time
from pathlib import Path
from io import BytesIO
import xml.etree.ElementTree as ET
from PIL import Image

OUT = Path("docs/screenshots/tv-emulator")
OUT.mkdir(parents=True, exist_ok=True)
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

# 1. Real home and control center.
launch()
shot("01-ana-ekran", "HayalOS debug APK Android TV emülatöründe açıldıktan sonraki gerçek ana ekran.")
menu()
shot("02-kontrol-merkezi", "Fiziksel MENU keyevent ile açılan gerçek Kontrol Merkezi.")
menu()
if not enter_settings():
    # If Control Center did not close, return to home and retry once.
    back()
    enter_settings()
shot("03-ayarlar-genel", "Ayarlar ana ekranı ve kategori gezinme alanı.")

# 2. Each settings category, without restarting the app.
categories = [
    ("Görünüm", "04-gorunum", "Tema, cam yüzeyi, odak, yazı ve açılış animasyonu ayarları."),
    ("Ana ekran", "05-ana-ekran", "Saat biçimi, tarih ve ana ekran tercihleri."),
    ("Widget'ler", "06-widgetler", "Widget grubu ve Namaz/Kur'an kartı kontrolleri."),
    ("Uygulamalar", "07-uygulamalar", "Uygulama sıralaması, favoriler ve uygulama merkezi ayarları."),
    ("Dock", "08-dock", "Dock yönü, satır sayısı, simge boyutu, etiket ve arka plan."),
    ("Akıllı sahneler", "09-akilli-sahneler", "Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan."),
    ("Profiller ve güvenlik", "10-profiller", "Ana, Çocuk ve Misafir profilleri ile güvenlik ayarları."),
    ("Kumanda", "11-kumanda", "Kumanda profili, tuş eşleme ve test girişleri."),
    ("Ses ve medya", "12-ses-medya", "Ses profili, açılış sesi ve medya merkezi."),
    ("Bildirimler", "13-bildirimler", "Bildirim merkezi ayarları."),
    ("İzinler", "14-izinler", "İzin ve erişim yönetimi girişleri."),
    ("Güncellemeler", "15-guncellemeler", "Update Center bağlantısı."),
    ("Yedekleme", "16-yedekleme", "JSON yedek alma ve geri yükleme."),
    ("Sistem", "17-sistem", "HOME varsayılanı, modül yönetimi, Performance Lab ve yardım."),
    ("IPTV / Akış", "18-iptv", "IPTV kaynak yöneticisi ve Canlı TV girişleri."),
    ("Oyunlar", "19-oyunlar", "Oyun Merkezi ayarları.")
]
for label, name, note in categories:
    capture_setting(label, name, note)

# 3. Important subpages; BACK returns to Settings, preserving current app session.
subpages = [
    ("Görünüm", "Duvar kâğıdı", "20-wallpaper-center", "Wallpaper Center: görsel kataloğu ve cihazdan görsel seçme."),
    ("Widget'ler", "Widget Studio", "21-widget-studio", "Widget Studio: Namaz ve Kur'an kartı ayarları."),
    ("Widget'ler", "Namaz ve ezan ayarları", "22-namaz-ezan", "Şehir, namaz vakitleri ve ezan ayarları."),
    ("Uygulamalar", "Uygulama merkezi", "23-uygulama-merkezi", "Android tarafından başlatılabilir uygulamaların gerçek listesi."),
    ("Uygulamalar", "Icon Studio", "24-icon-studio", "Uygulama başına özel simge atama ekranı."),
    ("Profiller ve güvenlik", "Profiller ve ebeveyn PIN'i", "25-profil-pin", "Profil seçimi, ebeveyn PIN'i ve çocuk uygulama izinleri."),
    ("Kumanda", "Kumanda tuş eşleme", "26-kumanda-esleme", "Tuş yakalama ve kısa/uzun basış eşleme arayüzü."),
    ("İzinler", "İzin ve erişim merkezi", "27-izin-merkezi", "Bildirim, medya, konum ve erişilebilirlik izinleri."),
    ("Güncellemeler", "Update Center", "28-update-center", "Uygulama içi sürüm ve güncelleme ekranı."),
    ("Sistem", "Performance Lab", "29-performance-lab", "Gerçek sistem RAM, süreç belleği ve açılış ölçümleri."),
    ("Sistem", "Modüler özellik yönetimi", "30-modul-yonetimi", "Yaşam, Namaz/Kur'an, haber, spor, finans ve medya modülleri."),
    ("Sistem", "HayalOS kullanım kılavuzu", "31-uygulama-ici-kilavuz", "Uygulama içi yardım sayfası ve gerçek ekran kartları."),
    ("IPTV / Akış", "IPTV / Akış Merkezi", "32-iptv-kaynak-yonetimi", "Playlist ve Xtream kaynaklarının yönetildiği ekran.")
]
for category, row, name, note in subpages:
    capture_subpage(category, row, name, note)

# IPTV source-add form, with no personal provider address or credentials.
if tap("IPTV / Akış", 7) and tap("IPTV / Akış Merkezi", 7) and tap("Kaynak ekle", 7):
    shot("33-iptv-kaynak-ekle", "M3U/Xtream/JSON kaynak ekleme formu; kişisel URL veya parola girilmemiştir.")
    back()

# Optional Live TV screen; with a clean test profile it should show the empty-source state.
capture_subpage("IPTV / Akış", "Canlı TV", "34-iptv-canli-tv",
                "Canlı TV görünümü; test emülatörüne kullanıcı aboneliği veya özel playlist yüklenmemiştir.")

# 4. Home-level pages and the Control Center destinations.
back()  # Settings -> Home
if tap("Uygulamalar", 6):
    shot("35-uygulama-merkezi", "Ana gezinmedeki Uygulamalar sayfası.")
if tap("Favoriler", 6):
    shot("36-favoriler", "Favoriler sayfası; temiz kurulumda boş olabilir.")
if tap("Kütüphane", 6):
    shot("37-medya-kutuphanesi", "Medya Merkezi ve Devam Et alanı.")
if tap("Oyunlar", 6):
    shot("38-oyun-merkezi", "Oyun Merkezi ana ekranı.")

# Return Home, then try Control Center entries.
back()
menu()
if tap("Açık uygulamalar", 6) or tap("Son uygulamalar", 6):
    shot("39-son-uygulamalar", "HayalOS'un son açılan uygulama geçmişi.")
menu()
if tap("Bildirimler", 6):
    shot("40-bildirim-merkezi", "HayalOS Bildirim Merkezi; test emülatöründe bildirim yoksa boş durum gösterir.")

manifest = {
    "source": "Actual HayalOS debug APK installed and launched on Android emulator at 1920x1080 landscape resolution for TV layout",
    "branch": "4.2.0",
    "app_package": PKG,
    "resolution": f"{WIDTH}x{HEIGHT}",
    "screenshots": records
}
(OUT / "screenshots.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
print("TOTAL_SCREENSHOTS=" + str(len(records)))
if len(records) < 8:
    sys.exit("Fewer than eight screens captured; inspect UI navigation.")
