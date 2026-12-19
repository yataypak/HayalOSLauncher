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
        self.assertIn("HayLifePage(ui", main)
        self.assertIn('HayalCenterShell(ui, "haylife")', main)
        self.assertIn('"phone_edit", "haycast" -> HayalCenterShell', main)
        self.assertNotIn("HayStorePage", main)
        self.assertNotIn("GamesPage", main)
        self.assertFalse((ROOT / "HayStore.kt").exists())
        self.assertFalse((ROOT / "Games.kt").exists())
        self.assertFalse((ROOT / "RetroLibraryActivity.kt").exists())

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

    def test_pending_player_commands_are_queued(self):
        main = source("MainActivity.kt")
        self.assertIn("pendingHayCastActions.firstOrNull()", main)
        self.assertIn("pendingHayCastActions.drop(1)", main)
        self.assertNotIn("var pendingHayCastAction by", main)

    def test_art_themes_extend_existing_catalog(self):
        themes = source("Themes.kt")
        for theme in ("midnight", "aurora", "ember", "mosaic-ruby", "mosaic-violet", "horizon", "atlas", "sunset", "orbit", "gold-parchment", "watercolor"):
            self.assertIn('AppTheme("' + theme + '"', themes)
        self.assertIn('artThemeCatalog11', source("Model.kt"))
        self.assertIn('itemsIndexed(Themes)', source("HayalSetup.kt"))
        self.assertIn('ArtReferenceSidebar', source("TvHome.kt"))

    def test_professional_theme_and_single_player_rail(self):
        player = source("HayTvPlayer.kt")
        self.assertNotIn("channelRailVertical", player)
        self.assertIn("Single horizontal channel rail", player)
        self.assertIn("hayalSurfaceBrush(LocalTheme.current", player)
        self.assertIn("PlayerBottomControls(", player)
        for name in ("TvHome.kt", "HayLifePage.kt", "PhoneEditCenter.kt", "Pages.kt", "Ui.kt"):
            self.assertIn("hayalSurfaceBrush", source(name))

if __name__ == "__main__":
    unittest.main()
