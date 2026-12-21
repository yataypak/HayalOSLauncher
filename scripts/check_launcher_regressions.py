#!/usr/bin/env python3
"""Source-level regression guards; not a replacement for Android runtime tests."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/java/com/hayalos/launcher"

def source(name):
    return (ROOT / name).read_text(encoding="utf-8")

class LauncherRegressionGuards(unittest.TestCase):
    def test_three_centers_replace_store_and_games(self):
        main = source("MainActivity.kt")
        self.assertNotIn("HayUniversePage(ui", main)
        self.assertNotIn("HayFeedPage(ui", main)
        self.assertNotIn("HayLifePage(ui", main)
        feed = source("HayFeedPage.kt")
        self.assertIn("fun HayFeedPage(", feed)
        self.assertIn('"Ayarlar" to Icons.Rounded.Settings', feed)
        self.assertIn("HayFeedReader.load(source,ctx)", feed)
        self.assertNotIn("HayalNotificationListener", feed)
        self.assertNotIn("HayFeedSiteSession", feed)
        self.assertNotIn("HayFeedMastodon", feed)
        self.assertIn("HayFeedNativeReader(", feed)
        self.assertIn("HayFeedPublicReplies(", feed)
        self.assertIn('"hayfeed", "haylife", "haybook" -> HayBookPage(', main)
        self.assertNotIn('"hayuniverse" -> HayUniversePage(ui', main)
        self.assertIn("HayFeedReadPanel(", feed)
        self.assertIn("HayFeedReadDetail(", feed)
        self.assertIn("onShowCustomView", feed)
        self.assertIn("feedOverride", feed)
        self.assertIn("HayFeedSocialAddress.resolve", feed)
        self.assertIn("FullscreenExit", feed)
        self.assertIn("HayFeedSmartSourceEditor", feed)
        self.assertIn("HayFeedSourceCatalog.resolve", feed)
        self.assertIn("HayFeedReader.load(next,ctx)", feed)
        self.assertIn("refreshMinutes", feed)
        self.assertIn('"phone_edit", "haycast" -> HayalCenterShell', main)
        self.assertNotIn("HayStorePage", main)
        self.assertNotIn("GamesPage", main)
        self.assertFalse((ROOT / "HayStore.kt").exists())
        self.assertFalse((ROOT / "Games.kt").exists())
        self.assertFalse((ROOT / "RetroLibraryActivity.kt").exists())

    def test_hayuniverse_removed(self):
        self.assertFalse((ROOT / "HayUniversePage.kt").exists())
        self.assertFalse((ROOT / "HayUniverseRealMedia.kt").exists())
        self.assertNotIn("HayUniverseMath", source("HayBookPage.kt"))
        self.assertNotIn("onUniverse", source("HayBookPage.kt"))
        self.assertIn("bookJoystickHandler", source("MainActivity.kt"))
        self.assertIn("bookAxisDirection", source("HayBookPage.kt"))
        self.assertIn("HayBook", source("TvHome.kt"))

    def test_haybook_reader(self):
        reader = source("HayBookPage.kt")
        lib = source("HayBookLibrary.kt")
        for marker in ("PaperLeaf", "BookSpeech", "onRangeStart", "HayBookAudio", "HayBookLibrary.savePosition", "BookCover", "OpenDocument", "flip.animateTo"):
            self.assertIn(marker, reader)
        for marker in ("PdfRenderer", "ZipFile", "safeZipPath", "paginate", "gutenberg.org", "savePosition"):
            self.assertIn(marker, lib)
        self.assertIn("HayBookPage(", source("MainActivity.kt"))
        self.assertIn("moveReadingOffset", reader)
        self.assertIn("HayBookExamPage", reader)
        self.assertIn("HayBookCatalogShelf", reader)
        self.assertIn("HayBookChildren", reader)
        self.assertIn("HayBookStores", reader)
        self.assertIn("HayBookHeritage", reader)
        self.assertIn("HayBookWriter", reader)
        self.assertIn("downloadQuran", lib)
        self.assertIn("downloadElmalili", lib)
        self.assertIn("versePages", lib)
        self.assertIn("createAuthored", lib)
        self.assertIn("Kitap filtreleri", reader)
        self.assertIn("exportTransfer", lib)
        self.assertIn("importTransfer", lib)
        self.assertIn("startDriving", source("HayBookExamPage.kt"))
        self.assertIn("HayBook • Ses Stüdyosu", reader)
        self.assertIn("allowNetwork", reader)
        self.assertIn("HayExamBank", source("HayBookExamPage.kt"))
        self.assertIn("driving_last10", source("HayBookExamPage.kt"))
        self.assertIn("HayDrivingResources", source("HayBookExamPage.kt"))
        self.assertIn("downloadDrivingPdf", lib)
        self.assertIn("hayDrivingArchive", source("HayBookDrivingResources.kt"))
        self.assertIn("Sayfaya Git", reader)
        self.assertIn("readerFocus.requestFocus()", reader)
        self.assertIn("import androidx.compose.material.icons.rounded.MenuBook", source("TvHome.kt"))
        self.assertIn("HayBookLibrary.isBookUri", source("PhoneEditCenter.kt"))

    def test_haybook_tv_navigation_routing(self):
        reader = source("HayBookPage.kt")
        main = source("MainActivity.kt")
        for marker in ("NativeKey.KEYCODE_DPAD_UP->moveReadingOffset(-1)",
                       "NativeKey.KEYCODE_DPAD_DOWN->moveReadingOffset(1)",
                       "NativeKey.KEYCODE_DPAD_LEFT->turn(-1)",
                       "NativeKey.KEYCODE_DPAD_RIGHT->turn(1)",
                       "page=spreadStart(speakPage)", "page=spreadStart(next)",
                       "targetPage !in textPages.indices", "getLineStart(line)",
                       "scroll.viewportSize", "if(showLibrary&&controls)",
                       "if(openMenu){if(e.type==KeyEventType.KeyUp&&!e.nativeKeyEvent.isCanceled)controls=true}"):
            self.assertIn(marker, reader)
        local_keys = main.split('page in setOf("hayfeed","haylife","haybook") && native.keyCode', 1)[1].split("false //", 1)[0]
        for key in ("KEYCODE_PAGE_UP", "KEYCODE_PAGE_DOWN", "KEYCODE_MEDIA_PLAY_PAUSE", "KEYCODE_BUTTON_L1", "KEYCODE_BUTTON_R1"):
            self.assertIn(key, local_keys)

    def test_haybook_voice_and_separate_screens(self):
        reader = source("HayBookPage.kt")
        exam = source("HayBookExamPage.kt")
        remote = source("HayTvPhoneRemote.kt")
        self.assertNotIn("Column(Modifier.weight(2.95f)", reader)
        self.assertIn("showLibrary=false;controls=false", reader)
        self.assertIn("BookShelfRow", reader)
        self.assertIn("drawerOpen", reader)
        self.assertIn("downloadTurkishStory", source("HayBookLibrary.kt"))
        self.assertIn("BookPaperSound", reader)
        voice = source("HayBookVoice.kt")
        self.assertIn("RecognizerIntent.ACTION_RECOGNIZE_SPEECH", voice)
        self.assertIn("SpeechRecognizer.createSpeechRecognizer", voice)
        for text in (reader, exam):
            self.assertIn("rememberHayVoice", text)
            self.assertIn("KEYCODE_F10", text)
        for marker in ("hayExamChoice", "engine.destroy()", "Lifecycle.State.RESUMED", "RequestPermission()"):
            self.assertIn(marker, voice)
        self.assertIn("readingQuestion||mediaPlaying", exam)
        self.assertIn("key(q.id){HayExamMedia", exam)
        for action in ("book_a", "book_next", "book_read", "book_scroll_down"):
            self.assertIn(action, remote)
            self.assertIn(action, source("MainActivity.kt"))

    def test_exam_visual_media_grouped_appearance_and_back_escape(self):
        exam = source("HayBookExamPage.kt")
        media = source("HayBookExamMedia.kt")
        resources = source("HayBookDrivingResources.kt")
        appearance = source("ThemeElementAppearance.kt")
        dock = source("Widgets.kt")
        escape = source("service/HayalRemoteAccessibilityService.kt")
        for marker in ("imageUrl", "videoUrl", "hayExamVisualQuestions"):
            self.assertIn(marker, exam)
        for marker in ("VideoView", "ContentScale.Fit", "Canlandırmayı izle", "Görseli büyüt"):
            self.assertIn(marker, media)
        self.assertIn("Eğitim videoları", resources)
        self.assertIn("appearanceGroups", appearance)
        self.assertIn("dockGroup", dock)
        self.assertIn('getBoolean("longBackHome",true)', escape)
        self.assertIn("GLOBAL_ACTION_HOME", escape)
        self.assertIn("return super.onKeyEvent(event)", escape)

    def test_strict_exam_commands_and_verified_app_stop(self):
        voice = source("HayBookVoice.kt")
        exam = source("HayBookExamPage.kt")
        ui = source("Ui.kt")
        main = source("MainActivity.kt")
        recent = source("Pages.kt")
        service = source("service/HayalRemoteAccessibilityService.kt")
        self.assertIn('text=="sik "+letter', voice)
        self.assertIn('normalizeHayVoice(raw)=="sonraki soru"', voice)
        self.assertNotIn("options.indexOfFirst", voice)
        self.assertIn("if(strictExam)choices.take(1)", voice)
        self.assertIn("strictExam=true", exam)
        self.assertIn("hayExamNext(heard)", exam)
        self.assertNotIn("focusVisibilityRequester.bringIntoView()", ui)
        self.assertIn("LaunchedEffect(page, windowFocused, overlayOpen, television)", main)
        self.assertIn("Directions always reach Compose", main)
        self.assertIn("it.pkg !in stoppedPackages.orEmpty()", recent)
        self.assertIn("requestForceStop(app.pkg)", recent)
        self.assertIn("FLAG_STOPPED", service)
        self.assertIn("targetShown&&button!=null", service)
        self.assertIn("warning!=null&&positive!=null", service)
        self.assertIn("safeCloseTarget", service)

    def test_recording_library_exports_and_poster_fallback(self):
        recorder = source("HayTvLocalTimeshift.kt")
        player = source("HayTvPlayer.kt")
        home = source("TvHome.kt")
        iptv = source("Iptv.kt")
        for marker in ("HayRecordingMeta", "saveDirect", "directExtension", "ZipOutputStream", "Sezon ", "metadata.json"):
            self.assertIn(marker, recorder)
        self.assertIn('ActivityResultContracts.CreateDocument("application/zip")', player)
        self.assertIn("canVodRecord", player)
        self.assertIn("recordSeason", player)
        self.assertIn("posterFailed", home)
        self.assertIn('val primary = listOf("movies", "series", "channels", "radio")', home)
        self.assertIn('primary.filter { it in order } + order.filterNot { it in primary }', home)
        for label in ("Film İzle", "Dizi İzle", "TV İzle", "Radyo Dinle"):
            self.assertIn('MosaicContentShelf("' + label + '"', home)
        self.assertNotIn("androidx.compose.runtime.androidx.compose.runtime.key", source("Pages.kt"))
        self.assertIn("open-caminandes-3", iptv)

    def test_radio_catalog_separation_recording_and_optional_sections(self):
        iptv = source("Iptv.kt")
        index = source("HayTvHomeIndex.kt")
        player = source("HayTvPlayer.kt")
        home = source("TvHome.kt")
        center = source("HayTvSourceCenter.kt")
        pages = source("Pages.kt")
        modules = source("ModuleSystem.kt")
        main = source("MainActivity.kt")
        updater = source("RemoteContentUpdates.kt")
        self.assertIn('kind = "radio", description', iptv)
        self.assertIn('db.page(kind = "radio", limit = 500)', iptv)
        self.assertNotIn('setOf("radio-browser","rtsp")', iptv)
        self.assertIn('key != "widgets"', source("TvThemeCatalog.kt"))
        self.assertIn('__browse_radio__', home)
        self.assertIn('category = "Tümü"', player)
        self.assertIn("oldVersion < 3", index)
        self.assertIn("manualSelectionGeneration!=generation", player)
        self.assertIn("recordWallEnd", player)
        self.assertIn("recordPlanProgram=program", player)
        self.assertIn('listOf("Saat","EPG","Hızlı")', player)
        self.assertIn("acceptedRights", center)
        self.assertIn("CC BY 3.0", iptv)
        self.assertIn("TELİF, YAYIN HAKLARI VE KULLANIM KOŞULLARI", pages)
        self.assertIn("HayalSections.pageEnabled", main)
        self.assertIn("HayTvPhoneRemote.stop()", modules)
        self.assertIn("tvListingsGranted,playerEnabled", home)
        self.assertIn("HayalPhysicalKeys.save", pages)
        self.assertIn("onBackPressedDispatcher.onBackPressed()", main)
        self.assertIn("KEYCODE_TV_CONTENTS_MENU", main)
        self.assertIn("focusProperties{down=firstSettingsFocus}", pages)
        self.assertIn("/main/content/", updater)

    def test_menu_back_and_dock_context_routing(self):
        main = source("MainActivity.kt")
        dock = source("Widgets.kt")
        home = source("TvHome.kt")
        ui = source("Ui.kt")
        service = source("service/HayalRemoteAccessibilityService.kt")
        self.assertIn("event.scanCode in setOf(127,139)", main)
        self.assertIn("routeLauncherMenu(event)", main)
        self.assertIn("handledMenuKeys.remove(id)", main)
        self.assertIn("Back is owned by Android", main)
        self.assertIn("n.eventTime-n.downTime>=550L", ui)
        self.assertIn("routeMenuFromAccessibility(event)", service)
        self.assertIn("if(backCount>=3)returnToHayalHome()", service)
        self.assertIn("externalPackage()==escapePackage", service)
        self.assertNotIn("dockItemAppearanceTarget", dock)
        self.assertNotIn("detectTapGestures(onLongPress = { showDockAppearance = true })", dock)
        self.assertNotIn("detectTapGestures(onLongPress = { showDockContainerAppearance = true })", home)
        self.assertIn("onLongClick = { ui.sheet(app) }", dock)
        self.assertIn("DockAllAppsButton(onLongClick = { showDockAppearance = true })", dock)

    def test_launcher_remote_focus_recovery(self):
        ui = source("Ui.kt")
        main = source("MainActivity.kt")
        advanced = source("Advanced.kt")
        book = source("HayBookPage.kt")
        # FocusBox now rejects confirm/menu events from hidden or disabled targets as well.
        for marker in ("if (!actualFocus || !enabled || !visible) false", "tween(if(television) 0 else focusMotionDuration)", "!n.isCanceled", ".focusProperties { canFocus = enabled && visible }", ".combinedClickable(enabled = enabled && visible", "HayalFocusHub.requesters.setFocused(activeSection, stableFocusKey, effectiveRequester, it.isFocused)"):
            self.assertIn(marker, ui)
        for marker in ("pageHasFocus", "FocusDirection.Next", "isRemoteConfirmKey(native.keyCode)", "windowFocused", "overlayOpen"):
            self.assertIn(marker, main)
        self.assertIn('if (isRemoteConfirmKey(key)) listOf("long")', advanced)
        self.assertIn("!isRemoteConfirmKey(it.first)", advanced)
        self.assertIn('horizontalScroll(rememberHayalScrollState("haybook_row_$rowKey")).focusGroup()', book)

    def test_joined_category_ribbons_and_actual_focus(self):
        home = source("TvHome.kt")
        ui = source("Ui.kt")
        for marker in ("rememberTextMeasurer()", "measuredWidth", "scaleOnFocus = false", "Arrangement.spacedBy(0.dp)"):
            self.assertIn(marker, home)
        self.assertNotIn('HayalTopNavItem("ANA", Icons.Rounded.Home, selected = true', home)
        self.assertIn("actualFocus &&", ui)
        self.assertIn("LocalWindowInfo.current.isWindowFocused", ui)
        self.assertIn("content(focused)", ui)

    def test_tv_library_dock_and_recent_apps_layout(self):
        home = source("TvHome.kt")
        dock = source("Widgets.kt")
        main = source("MainActivity.kt")
        recent = source("Pages.kt")
        book = source("HayBookPage.kt")
        shelves = source("HayBookReferenceShelves.kt")
        self.assertIn('top = 7.dp, bottom = 7.dp', home)
        self.assertIn('if(item.kind=="live")', home)
        self.assertIn('Triple("recent","AÇIKLAR"', home)
        self.assertIn("dockIconSize", dock)
        self.assertIn("iconBudget", dock)
        self.assertIn("override fun dispatchKeyEvent(event: android.view.KeyEvent)", main)
        self.assertIn("KEYCODE_MEDIA_TOP_MENU", main)
        self.assertIn("launcherMenuHandler", main)
        self.assertIn("LazyVerticalGrid(GridCells.Fixed(columns)", recent)
        self.assertIn("ACTION_APPLICATION_DETAILS_SETTINGS", recent)
        self.assertIn("ACTION_OPEN_RECENTS", recent)
        self.assertIn("ACTION_USAGE_ACCESS_SETTINGS", recent)
        self.assertIn("shelfViewport*.39f", book)
        self.assertIn("homeFocus(LocalTheme.current)", shelves)
        self.assertIn("ContentScale.Fit", shelves)

    def test_recording_controls_and_delete_focus(self):
        player = source("HayTvPlayer.kt")
        dvr = source("HayTvLocalTimeshift.kt")
        for marker in ("recordPlanDialog", "recordScheduledAt", "recordingPaused", "recordOverlayFocus", "recordDeleteFocus", "toggleRecordingPause()", "finishRecording()", 'HayPlayerKey(Icons.Rounded.Delete,"Sil"'):
            self.assertIn(marker, player)
        self.assertIn("if(removed)", player)
        self.assertIn("recordingControl?.paused == true", dvr)
        self.assertIn("recordingControl?.stopRequested", dvr)
        self.assertIn("observedSequence", dvr)

    def test_haybook_pdf_text_and_ocr(self):
        extract = source("HayBookTextExtraction.kt")
        reader = source("HayBookPage.kt")
        for marker in ("PDFTextStripper", "TextRecognizerOptions.DEFAULT_OPTIONS", "bitmap.recycle()", "saveExtracted"):
            self.assertIn(marker, extract)
        self.assertIn("extractReadableBook()", reader)
        self.assertIn("HayBookTextExtraction.createReadableCopy", reader)
        self.assertIn("fun saveExtracted", source("HayBookLibrary.kt"))

    def test_haybook_translation_range_and_compact_headers(self):
        book = source("HayBookPage.kt")
        translation = source("HayBookTranslation.kt")
        lib = source("HayBookLibrary.kt")
        pages = source("Pages.kt")
        for marker in ("openTurkishVersion()", "turkishEdition", "translateFirst", "translateLast", "prepareTranslationModels", "ACTION_INSTALL_TTS_DATA", "if(wide)14.dp else 10.dp"):
            self.assertIn(marker, book)
        self.assertIn("content.pages.subList(first,last+1)", translation)
        self.assertIn("prepareLanguages", translation)
        self.assertIn("turkishCatalogEdition", lib)
        self.assertIn("Modifier.width(if(compact)120.dp else 200.dp)", pages)
        self.assertIn("Modifier.width(146.dp).height(40.dp)", pages)

    def test_detail_trailer_actor_fallback_and_keyboard_gate(self):
        detail = source("HayalMediaDetailDialog.kt")
        metadata = source("HayalMediaDetailMetadata.kt")
        iptv = source("Iptv.kt")
        widgets = source("Widgets.kt")
        pages = source("Pages.kt")
        main = source("MainActivity.kt")
        self.assertIn('embeddedTrailer=true', detail)
        self.assertIn('trailerFullscreen', detail)
        self.assertIn('startSecond=initialSecond', detail)
        self.assertNotIn('DetailButton("Duraklat"', detail)
        self.assertNotIn('DetailButton("Devam et"', detail)
        self.assertIn('.origin("https://"+viewContext.packageName)', iptv)
        self.assertIn("FOCUS_BLOCK_DESCENDANTS", iptv)
        self.assertIn("haswbstatement:P345=", metadata)
        self.assertIn('claims(actor,"P18")', metadata)
        self.assertIn("watchhub.strem.io/stream/", metadata)
        self.assertIn("regionVerified", detail)
        self.assertIn("HayalGatedTextField", widgets)
        self.assertIn("readOnly=readOnly||!editing", widgets)
        self.assertIn("hayal_settings_shortcut_", pages)
        self.assertIn("initialAppearance=true", main)

    def test_detail_source_discovery_and_embedded_video(self):
        detail = source("HayalMediaDetailDialog.kt")
        metadata = source("HayalMediaDetailMetadata.kt")
        discovery = source("HayalDetailDiscovery.kt")
        index = source("HayTvHomeIndex.kt")
        player = source("HayTvPlayer.kt")
        home = source("TvHome.kt")
        for marker in ("matchDetails", "refreshCatalogsIfStale", "turkishSynopsis", "probeTracks", "YouTubeStreamSurface", "playYouTube", "trailerLanguage"):
            self.assertIn(marker, detail)
        self.assertIn('YouTubeStreamSurface', detail)
        self.assertIn("YouTube'da aç", detail)
        self.assertIn("if(wide)trailerPanel", detail)
        self.assertIn("trailerAttempt", detail)
        self.assertIn('kind=? AND source_id<>?', index)
        self.assertIn("query.wikidata.org", metadata)
        self.assertIn("tr.wikipedia.org", metadata)
        self.assertIn("include_video_language=tr,en,null", metadata)
        self.assertIn("/watch/providers", metadata)
        self.assertIn("videoEmbeddable", discovery)
        self.assertIn("channelId !in channels", discovery)
        self.assertIn("player.release()", discovery)
        self.assertIn("consumePlayback()", player)
        self.assertIn("extractYouTubeVideoId(effectiveStreamUrl)", player)
        self.assertIn('item.sourceName=="YouTube"', home)

    def test_professional_media_detail_dialog(self):
        home = source("TvHome.kt")
        detail = source("HayalMediaDetailDialog.kt")
        metadata = source("HayalMediaDetailMetadata.kt")
        iptv = source("Iptv.kt")
        player = source("HayTvPlayer.kt")
        self.assertIn("HayalMediaDetailDialog(media,onDismiss=", home)
        self.assertIn("aspectRatio(2f/3f)", detail)
        self.assertIn("ContentScale.Fit", detail)
        self.assertIn("detailSourceKey", detail)
        self.assertIn("chosen.sourceItemId.ifBlank{chosen.id}", detail)
        self.assertIn("Yayın akışı (EPG)", detail)
        self.assertIn("current?.description", detail)
        self.assertIn("detailRecordRequest", player)
        self.assertIn("val description: String", iptv)
        self.assertIn("v3-cinemeta.strem.io/meta/", metadata)
        self.assertIn("api.tvmaze.com/lookup/shows?imdb=", metadata)
        self.assertIn("external_source=imdb_id", metadata)
        self.assertIn("compatibleYear", metadata)
        self.assertIn("sources.forEach", detail)

    def test_haybook_full_downloads_and_translation(self):
        import collections
        import json
        reader = source("HayBookPage.kt")
        lib = source("HayBookLibrary.kt")
        catalog = source("HayBookCatalogShelf.kt")
        translation = source("HayBookTranslation.kt")
        self.assertIn("HayBookLibrary.installBundled(ctx)", reader)
        self.assertNotIn("HayBookLibrary.ensureSample(ctx)", reader)
        self.assertNotIn("HayBookLibrary.ensureStarterStories(ctx)", reader)
        self.assertIn("ActivityResultContracts.OpenMultipleDocuments()", reader)
        self.assertIn("HayBookLibrary.importUrl(ctx", reader)
        self.assertIn("TAM KİTABI İNDİR", catalog)
        self.assertIn("HayBookDiscovery.wikiSearch", catalog)
        self.assertIn("TranslateLanguage.TURKISH", translation)
        self.assertIn("selected.forEachIndexed", translation)
        self.assertIn("HayBookLibrary.saveTranslation", translation)
        self.assertIn("SHA-256", lib)
        self.assertIn("Eksik EPUB bölümü", lib)
        from pathlib import Path
        plan_path = Path(__file__).resolve().parents[1] / "app/src/main/assets/haybook/starter_plan.json"
        plan = json.loads(plan_path.read_text(encoding="utf-8"))
        counts = collections.Counter(row["category"] for row in plan)
        self.assertGreaterEqual(len(plan), 60)
        self.assertTrue(all(counts[key] >= 5 for key in counts))
        self.assertTrue(all(row["minChars"] >= 3000 for row in plan))

    def test_haybook_reference_library_layout(self):
        reader = source("HayBookPage.kt")
        shelves = source("HayBookReferenceShelves.kt")
        expected = ("Okumaya Devam Et", "En Çok Okunan", "Favori Kitaplar",
                    "Çocuk ve Masal", "Dinî ve Tarihî Eserler")
        offsets = [reader.index('ReferenceLibraryShelf("' + title + '"') for title in expected]
        self.assertEqual(offsets, sorted(offsets))
        for feature in ("ShelfWood", "ShelfDecorImage", "rotationY", "rotationZ",
                        "horizontalScroll", "ReferenceBook", "focusRequester"):
            self.assertIn(feature, shelves)
        self.assertIn("referenceFirst", reader)
        self.assertIn("downloadSacred(false)", reader)
        self.assertIn("downloadSacred(true)", reader)
        self.assertIn("Öneriler • favorilerin ayrı tutulur", reader)

    def test_haycast_discovery_does_not_bypass_pairing(self):
        discovery = source("HayCastDiscovery.kt")
        remote = source("HayTvPhoneRemote.kt")
        self.assertIn('"_haycast._tcp."', discovery)
        self.assertNotIn('setAttribute("token"', discovery)
        self.assertNotIn('setAttribute("pin"', discovery)
        self.assertIn("HayCastDiscovery.stopAdvertising()", remote)
        self.assertIn("pinFailures>=8", remote)
        self.assertIn("MessageDigest.isEqual", remote)
        self.assertNotIn("context?.applicationContext?.let { enableRelay(it) }", remote)
        self.assertIn("HayCastDiscovery.stopScan()", source("PhoneEditCenter.kt"))

    def test_home_layout_backup(self):
        backup = source("Backup.kt")
        for name in ("hayalos_unified_home", "hayalos_top_nav_buttons", "hayalos_top_menu_buttons"):
            self.assertIn('"' + name + '"', backup)

    def test_dock_scale(self):
        home = source("TvHome.kt")
        self.assertIn("width(verticalDockWidth)", home)
        self.assertIn("horizontalDockWidth", home)
        self.assertNotIn("coerceIn(.60f, .86f)", home)
        widgets = source("Widgets.kt")
        self.assertNotIn("DockSettingsButton", widgets)
        self.assertIn("if (t.isSignatureTheme()) 1f else dockPrefs.getFloat", widgets)
        self.assertIn("fullDockTileWidth", widgets)
        self.assertIn("if (theme.isSignatureTheme()) Modifier.fillMaxWidth()", home)

    def test_player_modal_timer(self):
        player = source("HayTvPlayer.kt")
        modal = player.split("val playerModalOpen =", 1)[1].split("val playerPanelOpen =", 1)[0]
        for state in ("pinDialog", "pinSetupDialog", "infoDialog", "historyDialog", "backupDialog", "captionDialog", "trackDialogType", "remoteResetConfirm", "receivedDeleteCandidate", "sourceCenterVisible", "settingsDialog", "recordingsDialog"):
            self.assertIn(state, modal)
        self.assertIn("val playerPanelOpen = toolsDrawer || libraryDialog || epgDialog || playerModalOpen || adaptiveTray", player)
        self.assertIn("if (controlsVisible && !playerPanelOpen && controlsHideSeconds > 0)", player)

    def test_player_single_entry_and_focus_routing(self):
        player = source("HayTvPlayer.kt")
        helper = source("HayTvRemoteNavigation.kt")
        self.assertEqual(player.count('HayPlayerKey(Icons.Rounded.CalendarMonth, "EPG"'), 1)
        self.assertNotIn('PlayerBottomIcon(Icons.Rounded.EventNote, "EPG rehberi"', player)
        self.assertNotIn("quickMenuDialog", player)
        self.assertNotIn("TrackSelectionDialogBuilder", player)
        self.assertIn("HayTvRemoteDialogWindows.send(keyCode)", player)
        self.assertIn("dispatchPhoneRemoteKey(context, android.view.KeyEvent.KEYCODE_DPAD_CENTER)", player)
        self.assertIn("LaunchedEffect(maximizedSlot, slotCount)", player)
        self.assertNotIn("LaunchedEffect(focusedSlot, maximizedSlot, slotCount)", player)
        self.assertIn("HayTvDropdownMenu(", player)
        self.assertIn("hasWindowFocus()", helper)
        self.assertIn("unregisterPopup(root)", helper)
        self.assertIn("fun canAssign(code: Int)", helper)

    def test_no_fresh_catalog_count_eviction(self):
        self.assertNotIn("?.drop(12)?.forEach { it.delete() }", source("Iptv.kt"))

    def test_pending_player_commands_are_queued(self):
        main = source("MainActivity.kt")
        self.assertIn("pendingHayCastActions.firstOrNull()", main)
        self.assertIn("pendingHayCastActions.drop(1)", main)
        self.assertNotIn("var pendingHayCastAction by", main)

    def test_signature_full_bleed_backdrops(self):
        scene = source("SignatureBackdrop.kt")
        for name in ("nature", "love", "islamic", "space", "light", "tech", "art", "animals", "history", "gs", "fb", "bjk", "ts", "sunset", "sea"):
            self.assertIn('"skin-' + name + '"', scene)
        self.assertIn("SignatureSceneBackdrop(theme, modifier)", source("TvThemeCatalog.kt"))
        self.assertIn("540.dp * (maxWidth / maxHeight)", source("TvHome.kt"))
        self.assertIn("WindowInsetsCompat.Type.systemBars()", source("MainActivity.kt"))

    def test_home_catalog_and_real_watch_history(self):
        home = source("TvHome.kt")
        self.assertIn("HayTvWatchHistory.read(context)", home)
        self.assertIn("it.watchNext && MediaCardFeedPreferences.includes", home)
        self.assertNotIn("quickEntries.getOrNull(cellIndex)", home)
        self.assertIn("homePreview=true", source("Iptv.kt"))
        self.assertIn("HayTvWatchHistory.record", source("HayTvPlayer.kt"))
        self.assertIn("resumeEpisodeId", source("HayTvPlayer.kt"))

    def test_signature_skin_catalog(self):
        themes = source("Themes.kt")
        self.assertEqual(themes.count('    signatureSkin("skin-'), 15)
        self.assertIn('val Themes = listOf(mainSignatureTheme) + SignatureSkins.values.map', themes)
        self.assertIn('mainSignatureTheme.copy(', themes)
        self.assertIn('signatureLayoutId(themeId)', source("TvThemeCatalog.kt"))
        self.assertIn('signatureSkinCatalogV1', source("Model.kt"))
        home = source("TvHome.kt")
        self.assertIn("rotationZ=-90f", home)
        self.assertIn("centeredShelfRailText()", home)
        self.assertIn("constraints.maxHeight", home)
        self.assertIn('val continueColumns = if (homeTheme.isSignatureTheme() && continueCount in 2..4) 2', home)

    def test_professional_theme_and_single_player_rail(self):
        player = source("HayTvPlayer.kt")
        self.assertNotIn("channelRailVertical", player)
        self.assertIn("Single horizontal channel rail", player)
        self.assertIn("hayPlayerPanelBrush()", player)
        self.assertIn("Color(0xFFE7C58E)", player)
        self.assertIn("hayPlayerKeyBrush", player)
        self.assertIn("channelRail(true)", player)
        self.assertIn("channelRail(false)", player)
        self.assertIn("hayPlayerGlassBrush()", player)
        self.assertIn("val infoCardHeight", player)
        self.assertIn("val infoCardWidth", player)
        self.assertIn("actions.chunked(3)", player)
        self.assertIn("adaptiveSettingsSection", player)
        self.assertIn("HayPlayerKey(", player)
        self.assertIn('if (adaptiveTray == "none")', player)
        self.assertIn('adaptiveTray = "channels"', player)
        self.assertIn("adjustVolume(-.05f)", player)
        self.assertIn("adjustVolume(.05f)", player)
        self.assertIn('listOf("Görüntü", "Yayın", "Kütüphane", "Sistem")', player)
        self.assertNotIn("PlayerBottomControls(", player)
        for name in ("TvHome.kt", "HayFeedPage.kt", "PhoneEditCenter.kt", "Pages.kt", "Ui.kt"):
            self.assertIn("hayalSurfaceBrush", source(name))

    def test_premium_setup_and_brand(self):
        setup = source("HayalSetup.kt")
        for chapter in ("Hoş geldiniz", "Gerekli izinler", "Bildirim izni", "Launcher ayarı", "Tamamlandı"):
            self.assertIn(chapter, setup)
        for marker in ("setup_step_v4", "ON_RESUME", "POST_NOTIFICATIONS", "ACTION_NOTIFICATION_LISTENER_SETTINGS", "requestHayalOsHomeRole", "FireTvHomeRedirectService"):
            self.assertIn(marker, setup)
        self.assertIn("R.drawable.ic_hayalos", setup)
        self.assertIn("HayalBrandMark", source("TvHome.kt"))

if __name__ == "__main__":
    unittest.main()
