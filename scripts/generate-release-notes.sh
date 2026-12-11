#!/usr/bin/env bash
set -euo pipefail

TAG="${1:-unknown}"
TARGET_SHA="${2:-HEAD}"
OUTPUT_FILE="${3:-$RUNNER_TEMP/hayalos-release-notes.md}"
PREVIOUS_TAG="${4:-}"

git fetch --tags --force origin
FEATURES="$RUNNER_TEMP/hayalos-notes-features.txt"
ADDED="$RUNNER_TEMP/hayalos-notes-added.txt"
FIXES="$RUNNER_TEMP/hayalos-notes-fixes.txt"
IMPROVEMENTS="$RUNNER_TEMP/hayalos-notes-improvements.txt"
: > "$FEATURES"
: > "$ADDED"
: > "$FIXES"
: > "$IMPROVEMENTS"

if [ -n "$PREVIOUS_TAG" ] && git rev-parse -q --verify "refs/tags/$PREVIOUS_TAG" >/dev/null; then
  RANGE="$PREVIOUS_TAG..$TARGET_SHA"
else
  RANGE="$TARGET_SHA~20..$TARGET_SHA"
fi

git log --reverse --no-merges --format='%H%x09%s' "$RANGE" | while IFS=$'\t' read -r SHA SUBJECT; do
  LOWER=$(printf '%s' "$SUBJECT" | tr '[:upper:]' '[:lower:]')
  FILES=$(git show --pretty='' --name-only "$SHA" | tr '\n' ' ')
  CATEGORY="İyileştirmeler"
  DESCRIPTION=""

  case "$LOWER" in
    *"make update checks explicit"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Ağ tetikleyicisi kaldırıldı: Wi-Fi veya mobil veri açılıp kapatıldığında kendiliğinden sürüm taraması başlatılmıyor; kontrol zamanlanmış görev veya kullanıcı isteğiyle yapılıyor." ;;
    *"successful self-updates"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Kurulum sonucu doğrulaması eklendi: Android uygulama paketini değiştirdiğinde HayalOS güncellemenin gerçekten tamamlandığını kaydediyor." ;;
    *"disable update checks triggered by wi-fi"*|*"make update checks explicit"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Wi-Fi veya mobil veri açılıp kapatıldığında otomatik güncelleme kontrolü başlatılması devre dışı bırakıldı. Kontrol yalnızca zamanlanmış görev, uygulama açılışı veya kullanıcının isteğiyle çalışır." ;;
    *"automatically resume apk download"*|*"exponential retry backoff"*|*"retry only temporary download failures"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Ağ kesintisi dayanıklılığı: Wi-Fi ile mobil veri arasında geçişte veya bağlantı kesildiğinde geçici indirme hataları yeniden denenir; kısmi APK dosyası HTTP Range ile kaldığı bayttan sürdürülür. Kalıcı dosya ve APK doğrulama hataları tekrar denenmez." ;;
    *"keep verified apk ready"*|*"retry installer handoff"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Kurulum devamlılığı: APK indirildikten ve imza/bütünlük kontrollerinden geçtikten sonra Android kurulum ekranı açılamazsa doğrulanmış dosya korunur. Tekrar Güncelle seçildiğinde APK yeniden indirilmeden kurulum ekranı tekrar açılır." ;;
    *"clarify wi-fi-only preference"*)
      CATEGORY="İyileştirmeler"
      DESCRIPTION="Güncelleme ayarları: Yalnızca Wi-Fi seçeneğinin otomatik sürüm kontrollerini sınırladığı, kullanıcı tarafından başlatılan APK indirmesinin bağlı Wi-Fi veya mobil ağda çalıştığı açıklığa kavuşturuldu." ;;
    *"refine cam etiket status widgets"*)
      CATEGORY="İyileştirmeler"
      DESCRIPTION="Cam Etiket: Hava durumu, döviz, namaz vakti, saat, Wi-Fi, ses ve bildirim bileşenlerinin kenarlıkları tema paletinin ana, ikincil ve üçüncül renkleriyle eşleştirildi." ;;
    *"polish cam etiket dock"*)
      CATEGORY="İyileştirmeler"
      DESCRIPTION="Cam Etiket: Dock kapsül yüzeyi ve çok renkli dış çizgileri yenilendi; dock uygulama simgelerindeki halka görünümü bu temada kaldırıldı." ;;
    *"refine cam etiket top navigation"*)
      CATEGORY="İyileştirmeler"
      DESCRIPTION="Cam Etiket: Üst gezinme menüsünün cam dolgusu, renk geçişleri ve seçili öğe vurgusu tema paletine göre iyileştirildi." ;;
    *"keep compose border brush types consistent"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Cam Etiket arayüz derlemesi: Renkli kenarlıkların Compose fırça türleri tutarlı hâle getirildi." ;;
    *"package-replaced confirmation"*)
      CATEGORY="Eklenenler"
      DESCRIPTION="Android paket değiştirme olayı güncelleme alıcısına bağlandı; uygulama yeniden kurulduğunda başarılı güncelleme durumu işleniyor." ;;
    *"prevent duplicate packageinstaller"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Kurulum oturumu koruması eklendi: Bekleyen Android kurulumuna ikinci bir oturum açılması engelleniyor; indirme geçmişi aynı işlem için tek satırda güncelleniyor." ;;
    *"rebuild update center"*)
      CATEGORY="Yenilikler"
      DESCRIPTION="Güncelleme Merkezi yeniden düzenlendi: APK indir ve Güncelle işlemleri dairesel ilerleme göstergeleriyle yan yana sunuluyor; Yenilikler, Geçmiş, Raporlar ve Ayarlar sekmelere ayrıldı." ;;
    *"keep a rolling local history"*)
      CATEGORY="Eklenenler"
      DESCRIPTION="Çökme raporları tek dosyanın üzerine yazılmak yerine cihazda döngüsel yerel geçmiş olarak saklanıyor; Android süreç çıkış kayıtları da korunuyor." ;;
    *"cam etiket"*|*"glass surface"*|*"glass styling"*|*"theme-matched glass"*|*"accent lighting"*|*"color-line system"*|*"status widgets"*|*"featured posters"*|*"weather and status"*|*"quick controls"*|*"dock"*|*"navigation items"*)
      CATEGORY="İyileştirmeler"
      case "$LOWER" in
        *"status widgets"*|*"weather and status"*) DESCRIPTION="Cam Etiket: Hava durumu, saat, döviz, namaz vakti, Wi-Fi, ses ve bildirim bileşenlerinin renkleri tema vurgularıyla eşleştirildi." ;;
        *"featured posters"*|*"continue-watching"*) DESCRIPTION="Cam Etiket: Öne çıkan afişler ve İzlemeye Devam Et kartlarına tema renklerinde kenarlıklar ve cam yüzey vurguları eklendi." ;;
        *"dock"*) DESCRIPTION="Cam Etiket: Dock arka planı ve çevre çizgileri temanın ana, ikincil ve üçüncül renkleriyle uyumlu hâle getirildi." ;;
        *"navigation items"*|*"top menu"*) DESCRIPTION="Cam Etiket: Üst menü gezinme öğelerine temayla uyumlu cam dolgular, renkli kenarlıklar ve seçili öğe vurguları eklendi." ;;
        *"color-line system"*|*"shelves"*) DESCRIPTION="Cam Etiket: Film, dizi ve kanal raflarının kategori çizgileri, afiş kenarlıkları ve devam kartları tema paletine bağlandı." ;;
        *"ambient accent"*) DESCRIPTION="Cam Etiket: Ana ekran arka planına temanın vurgu renklerini kullanan yumuşak ışık geçişleri eklendi." ;;
        *) DESCRIPTION="Cam Etiket: Ana ekran bileşenlerinin yüzey, kenarlık ve vurgu renkleri seçili tema paletiyle bütünleştirildi." ;;
      esac ;;
    *"session files in use"*|*"installer"*|*"install session"*|*"install callback"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Android kurulum akışında oturum yönetimi ve kurulum sonucu geri bildirimi iyileştirildi." ;;
    *"fix"*|*"bug"*|*"error"*|*"crash"*|*"hata"*)
      CATEGORY="Hata düzeltmeleri"
      DESCRIPTION="Hata düzeltmesi: İlgili bileşenin davranışı ve hata koşulları güncellendi." ;;
    *)
      case "$FILES" in
        *"UpdateCenter.kt"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Güncelleme Merkezi: Sürüm durumu, indirme ve raporlama ekranlarının düzeni güncellendi." ;;
        *"HayalUpdateManager.kt"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Güncelleme altyapısı: Güvenli APK indirme, doğrulama veya kurulum iş akışında değişiklik yapıldı." ;;
        *"HayalDiagnostics.kt"*) CATEGORY="Eklenenler"; DESCRIPTION="Tanılama: Uygulama çökme kayıtları ve Android süreç çıkış bilgileri geliştirildi." ;;
        *"TvHome.kt"*|*"Widgets.kt"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Ana ekran: Afişler, raflar, üst menü, durum bileşenleri veya dock görünümünde arayüz düzenlemesi yapıldı." ;;
        *"Themes.kt"*|*"NewThemes.kt"*) CATEGORY="Eklenenler"; DESCRIPTION="Temalar: Tema kataloğu ve tema görsel ayarları güncellendi." ;;
        *"Iptv.kt"*|*"LiveTv"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Canlı TV: IPTV arayüzü veya oynatma akışında düzenleme yapıldı." ;;
        *"HayStore.kt"*|*"TvStoreCatalog.kt"*) CATEGORY="İyileştirmeler"; DESCRIPTION="HayStore: Mağaza kataloğu, gezinme veya uygulama sunumu güncellendi." ;;
        *"Games.kt"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Oyunlar: Oyun kataloğu ve oyun alanının işleyişi güncellendi." ;;
        *"android.yml"*) CATEGORY="İyileştirmeler"; DESCRIPTION="Derleme ve yayın süreci: APK derleme, imza doğrulama veya yayın adımları güncellendi." ;;
        *) DESCRIPTION="" ;;
      esac ;;
  esac

  if [ -n "$DESCRIPTION" ]; then
    case "$CATEGORY" in
      "Yenilikler") printf '%s\n' "- $DESCRIPTION" >> "$FEATURES" ;;
      "Eklenenler") printf '%s\n' "- $DESCRIPTION" >> "$ADDED" ;;
      "Hata düzeltmeleri") printf '%s\n' "- $DESCRIPTION" >> "$FIXES" ;;
      *) printf '%s\n' "- $DESCRIPTION" >> "$IMPROVEMENTS" ;;
    esac
  fi
done

{
  echo "## Bu sürümde yapılan değişiklikler"
  echo
  for SPEC in "Yenilikler:$FEATURES" "Eklenenler:$ADDED" "Hata düzeltmeleri:$FIXES" "İyileştirmeler:$IMPROVEMENTS"; do
    TITLE="${SPEC%%:*}"
    SOURCE="${SPEC#*:}"
    if [ -s "$SOURCE" ]; then
      echo "### $TITLE"
      awk '!seen[$0]++' "$SOURCE"
      echo
    fi
  done
  if [ ! -s "$FEATURES" ] && [ ! -s "$ADDED" ] && [ ! -s "$FIXES" ] && [ ! -s "$IMPROVEMENTS" ]; then
    echo "- Bu yayın için Türkçe, doğrulanmış değişiklik açıklaması üretilmedi. Eksik bilgi yerine genel özellik veya hata düzeltmesi iddiası eklenmedi."
    echo
  fi
  echo "---"
  echo "Sürüm: $TAG"
  echo "Kaynak commit: $TARGET_SHA"
} > "$OUTPUT_FILE"
