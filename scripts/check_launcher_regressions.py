#!/usr/bin/env python3
"""Source-level regression guards; not a replacement for Android runtime tests."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1] / "app/src/main/java/com/hayalos/launcher"

def source(name):
    return (ROOT / name).read_text(encoding="utf-8")

class LauncherRegressionGuards(unittest.TestCase):
    def test_store_and_games_reachable(self):
        main = source("MainActivity.kt")
        self.assertIn('"store" -> HayStorePage', main)
        self.assertIn('"games" -> GamesPage', main)
        self.assertNotIn("HayalComingSoonPage(isGames = false, onBack = onBack)\n    return", source("HayStore.kt"))
        self.assertNotIn("HayalComingSoonPage(isGames = true, onBack = onBack)\n    return", source("Games.kt"))

    def test_home_layout_backup(self):
        backup = source("Backup.kt")
        for name in ("hayalos_unified_home", "hayalos_top_nav_buttons", "hayalos_top_menu_buttons"):
            self.assertIn('"' + name + '"', backup)

    def test_dock_scale(self):
        home = source("TvHome.kt")
        self.assertIn("width(verticalDockWidth)", home)
        self.assertIn("horizontalDockWidth", home)
        self.assertNotIn("coerceIn(.60f, .86f)", home)

    def test_player_modal_timer(self):
        player = source("HayTvPlayer.kt")
        self.assertIn("!pinDialog && !pinSetupDialog && !infoDialog && !historyDialog && !backupDialog && !captionDialog", player)

    def test_no_fresh_catalog_count_eviction(self):
        self.assertNotIn("?.drop(12)?.forEach { it.delete() }", source("Iptv.kt"))

    def test_store_verifies_apk_signature(self):
        self.assertIn("com.android.apksig.ApkVerifier.Builder(temp)", source("HayStore.kt"))
        self.assertIn("if (!result.isVerified) return false", source("HayStore.kt"))

    def test_single_game_command_consumer(self):
        main = source("MainActivity.kt")
        games = source("Games.kt")
        self.assertIn('page == "games" && !HayalGameRemoteInput.focusNavigation', main)
        self.assertNotIn("HayTvPhoneRemote.commands.collect", games)
        self.assertNotIn("HayTvPhoneRemote.stop()", games)

    def test_pending_player_commands_are_queued(self):
        main = source("MainActivity.kt")
        self.assertIn("pendingHayCastActions.firstOrNull()", main)
        self.assertIn("pendingHayCastActions.drop(1)", main)
        self.assertNotIn("var pendingHayCastAction by", main)

    def test_store_download_metadata_and_package_validation(self):
        store = source("HayStore.kt")
        self.assertIn('prefs.getString("download.package.$id"', store)
        self.assertIn("info.packageName != expectedPackage", store)
        self.assertNotIn("DisposableEffect(context, pendingDownloadId)", store)
        self.assertIn("withContext(Dispatchers.IO) { verifyTvStoreApk", store)

if __name__ == "__main__":
    unittest.main()
