#!/usr/bin/env python3
"""Capture real HayalOS screens from the installed APK on an Android TV emulator."""
import json, re, subprocess, sys, time
from pathlib import Path
from io import BytesIO
import xml.etree.ElementTree as ET
from PIL import Image

OUT=Path("docs/screenshots/tv-emulator")
OUT.mkdir(parents=True, exist_ok=True)
PKG="com.hayalos.launcher"
records=[]

def cmd(args, check=True, capture=False):
    p=subprocess.run(args, check=check, stdout=subprocess.PIPE if capture else None,
                     stderr=subprocess.PIPE if capture else None)
    return p.stdout if capture else b""

def launch():
    cmd(["adb","shell","am","force-stop",PKG],check=False)
    cmd(["adb","shell","am","start","-n",PKG+"/.MainActivity"],check=False)
    time.sleep(7)

def tree():
    cmd(["adb","shell","uiautomator","dump","/sdcard/hayalos-window.xml"],check=False)
    raw=cmd(["adb","shell","cat","/sdcard/hayalos-window.xml"],check=False,capture=True)
    try: root=ET.fromstring(raw.decode("utf-8","replace"))
    except Exception: return None,{}
    parents={child:parent for parent in root.iter() for child in list(parent)}
    return root,parents

def center(bounds):
    m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",bounds or "")
    if not m:return None
    x1,y1,x2,y2=map(int,m.groups())
    return ((x1+x2)//2,(y1+y2)//2) if x2>x1 and y2>y1 else None

def screen_size():
    raw=cmd(["adb","shell","wm","size"],check=False,capture=True).decode("utf-8","replace")
    m=re.search(r"(?:Physical|Override) size:\\s*(\\d+)x(\\d+)",raw)
    return tuple(map(int,m.groups())) if m else (1920,1080)

def tap(label, timeout=8):
    end=time.time()+timeout
    attempt=0
    width,height=screen_size()
    while time.time()<end:
        root,parents=tree()
        if root is not None:
            exact=[]; partial=[]
            for n in root.iter("node"):
                value=(n.attrib.get("text") or n.attrib.get("content-desc") or "").strip()
                if value.casefold()==label.casefold():exact.append(n)
                elif label.casefold() in value.casefold():partial.append(n)
            for n in exact or partial:
                cur=n; chosen=n
                while cur is not None:
                    if cur.attrib.get("clickable")=="true" and center(cur.attrib.get("bounds")):
                        chosen=cur; break
                    cur=parents.get(cur)
                pt=center(chosen.attrib.get("bounds"))
                if pt:
                    cmd(["adb","shell","input","tap",str(pt[0]),str(pt[1])])
                    time.sleep(2); return True
        # Kaydırılabilir ayar kategori listesi veya sağ içerik paneli içinde
        # görünmeyen menü öğelerini sırayla görünür alana getir.
        if attempt % 2 == 0:
            x=max(80,int(width*0.10))
        else:
            x=int(width*0.62)
        cmd(["adb","shell","input","swipe",str(x),str(int(height*0.82)),
             str(x),str(int(height*0.34)),"350"],check=False)
        attempt+=1
        time.sleep(0.5)
    print("WARN: label not found: "+label)
    return False

def shot(name,note):
    time.sleep(1)
    raw=cmd(["adb","exec-out","screencap","-p"],capture=True)
    try:
        im=Image.open(BytesIO(raw)).convert("RGB")
        if im.width>1440:
            im=im.resize((1440,round(im.height*1440/im.width)),Image.Resampling.LANCZOS)
        path=OUT/(name+".webp")
        im.save(path,"WEBP",quality=86,method=6)
        records.append({"file":path.name,"capture":"Android TV emulator / real HayalOS APK",
                        "resolution":f"{im.width}x{im.height}","note":note})
        print("CAPTURED "+str(path))
        return True
    except Exception as e:
        print("WARN screenshot "+name+": "+str(e)); return False

def settings():
    launch()
    return tap("Ayarlar",12)

def subpage(category,row,name,note):
    if not settings():return
    if category and not tap(category,5):return
    if tap(row,8):shot(name,note)

launch()
shot("01-ana-ekran","HayalOS uygulaması açıldıktan sonraki ana ekran.")
cmd(["adb","shell","input","keyevent","82"],check=False); time.sleep(2)
shot("02-kontrol-merkezi","Kumandadaki MENU tuşuyla açılan Kontrol Merkezi.")
settings()
shot("03-ayarlar-genel","Ayarlar ekranının genel görünümü.")
cats=[
("Görünüm","04-gorunum","Tema ve ana görünüm tercihleri."),
("Ana ekran","05-ana-ekran","Saat biçimi, tarih ve ana ekran önizlemesi."),
("Widget'ler","06-widgetler","Namaz ve Kur'an widget seçenekleri."),
("Uygulamalar","07-uygulamalar","Uygulama merkezi, sıralama ve favori seçenekleri."),
("Dock","08-dock","Dock yönü, satır sayısı, simge ve arka plan ayarları."),
("Akıllı sahneler","09-akilli-sahneler","Sinema, Oyun, Gece, Minimal ve Tasarruf sahneleri."),
("Profiller ve güvenlik","10-profiller","Profil ve güvenlik ayarları."),
("Kumanda","11-kumanda","Tuş eşleme ve test ayarları."),
("Ses ve medya","12-ses-medya","Ses profili, açılış sesi ve medya merkezi."),
("Bildirimler","13-bildirimler","Bildirim merkezi ayarları."),
("İzinler","14-izinler","Uygulama izin ve erişim ekranları."),
("Güncellemeler","15-guncellemeler","Update Center erişimi."),
("Yedekleme","16-yedekleme","JSON yedekleme ve geri yükleme."),
("Sistem","17-sistem","Varsayılan HOME, modüller ve performans araçları."),
("IPTV / Akış","18-iptv","IPTV kaynak ayarları."),
("Oyunlar","19-oyunlar","Oyun merkezi ayarları.")
]
for label,name,note in cats:
    if tap(label,5):shot(name,note)

subpage("Görünüm","Duvar kâğıdı","20-wallpaper-center","Wallpaper Center: görsel kataloğu ve kişisel görsel seçimi.")
subpage("Widget'ler","Widget Studio","21-widget-studio","Widget Studio: Namaz ve Kur'an kartlarının düzenlenmesi.")
subpage("Widget'ler","Namaz ve ezan ayarları","22-namaz-ezan","Namaz şehri, vakitler ve ezan ayarları.")
subpage("Uygulamalar","Uygulama merkezi","23-uygulama-merkezi","Cihazdaki uygulamaların gerçek listesi.")
subpage("Uygulamalar","Icon Studio","24-icon-studio","Uygulama simgelerini özelleştirme ekranı.")
subpage("Profiller ve güvenlik","Profiller ve ebeveyn PIN'i","25-profil-pin","Profil seçimi, PIN ve çocuk uygulama izinleri.")
subpage("Kumanda","Kumanda tuş eşleme","26-kumanda-esleme","Kumanda profili, tuş yakalama ve basış türleri.")
subpage("İzinler","İzin ve erişim merkezi","27-izin-merkezi","Android özel izinlerinin yönetildiği ekran.")
subpage("Güncellemeler","Update Center","28-update-center","Uygulama içi güncelleme ekranı.")
subpage("Sistem","Performance Lab","29-performance-lab","RAM, süreç belleği ve açılış süresi ölçümleri.")
subpage("Sistem","Modüler özellik yönetimi","30-modul-yonetimi","Yaşam, namaz, haber, spor, finans ve medya modülleri.")
subpage("Sistem","HayalOS kullanım kılavuzu","31-uygulama-ici-kilavuz","Uygulama içindeki kılavuz ve mevcut ekran kartları.")
subpage("IPTV / Akış","IPTV / Akış Merkezi","32-iptv-kaynak-yonetimi","Playlist ve Xtream kaynak yönetimi; test cihazında kişisel kaynak yok.")
subpage("IPTV / Akış","Canlı TV","33-iptv-canli-tv","Canlı TV arayüzü; test cihazında özel yayın kaynağı eklenmemiş.")

# Kaynak ekleme penceresi: sahte adres/parola yazmadan boş formun gerçek görünümü.
if settings() and tap("IPTV / Akış",6) and tap("IPTV / Akış Merkezi",8):
    if tap("Kaynak ekle",6):
        shot("34-iptv-kaynak-ekle","IPTV kaynağı ekleme penceresi; test için gerçek abonelik/adres girilmemiş.")
        cmd(["adb","shell","input","keyevent","4"],check=False)
        time.sleep(1)

# Kontrol Merkezi'nin sistem uygulama geçişi ve bildirim girişleri.
launch()
cmd(["adb","shell","input","keyevent","82"],check=False); time.sleep(2)
if tap("Açık uygulamalar",5):shot("35-son-uygulamalar","HayalOS tarafından takip edilen son açılan uygulamalar.")
launch()
cmd(["adb","shell","input","keyevent","82"],check=False); time.sleep(2)
if tap("Bildirimler",5):shot("36-bildirim-merkezi","Android Bildirim Erişimi üzerinden gelen bildirimlerin listesi; test emülatöründe boş olabilir.")

launch()
if tap("Uygulamalar",5):shot("37-uygulamalar-menu","Ana gezinme menüsünden uygulama listesi.")
launch()
if tap("Favoriler",5):shot("38-favoriler","Favoriler ekranı; ilk kurulumda boş olabilir.")
launch()
if tap("Kütüphane",5):shot("39-medya-kutuphanesi","Medya merkezi / Devam et alanı.")
launch()
if tap("Oyunlar",5):shot("40-oyun-merkezi","Oyun Merkezi ekranı.")

(OUT/"screenshots.json").write_text(json.dumps({
 "source":"Real HayalOS debug APK launched on Android TV emulator",
 "branch":"4.2.0","screenshots":records
},ensure_ascii=False,indent=2),encoding="utf-8")
print("TOTAL_SCREENSHOTS="+str(len(records)))
if len(records)<10: sys.exit("Too few screenshots captured; accessibility navigation needs adjustment.")
