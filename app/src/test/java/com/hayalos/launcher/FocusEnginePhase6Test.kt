package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BÖLÜM 1/16: Merkezi kumanda odağı, odak hafızası, iç içe dialog odak yığını,
 * güvenli FocusRequester kayıt defteri ve kaydırma sınırı testleri (saf JVM).
 */
class FocusEnginePhase6Test {

    @Test
    fun duplicateLabelButtonsProduceDistinctStableKeys() {
        val btn1 = buildStableFocusKey("btn_kaydet", "slot_a1b2")
        val btn2 = buildStableFocusKey("btn_kaydet", "slot_c3d4")
        assertNotEquals(btn1, btn2)
        assertTrue(btn1.startsWith("btn_kaydet:"))
        assertTrue(btn2.startsWith("btn_kaydet:"))
    }

    @Test
    fun sameContentIdInDifferentShelvesIsScopedBySection() {
        val memory = FocusMemoryStore()
        val sharedContent = "src1|movie_42"
        memory.remember("shelf_movie_Tümü", "shelf_movies:$sharedContent", index = 1, contentId = sharedContent)
        memory.remember("shelf_series_Tümü", "shelf_series:$sharedContent", index = 4, contentId = sharedContent)

        assertEquals("shelf_movies:$sharedContent", memory.lastKey("shelf_movie_Tümü"))
        assertEquals("shelf_series:$sharedContent", memory.lastKey("shelf_series_Tümü"))
        assertEquals(1, memory.lastIndex("shelf_movie_Tümü"))
        assertEquals(4, memory.lastIndex("shelf_series_Tümü"))
        assertEquals(sharedContent, memory.lastContentId("shelf_movie_Tümü"))
        assertEquals(sharedContent, memory.lastContentId("shelf_series_Tümü"))
    }

    @Test
    fun deletedContentRestoresNearestValidItem() {
        val memory = FocusMemoryStore()
        memory.remember("apps_grid_Tümü", "app:com.example.removed", index = 2, contentId = "com.example.removed")

        val remaining = listOf("app:com.a", "app:com.b", "app:com.c", "app:com.d")
        assertEquals("app:com.c", memory.resolveRestoreKey("apps_grid_Tümü", remaining))

        // Liste küçülünce indeks sınırlandırılır
        val shorter = listOf("app:com.a", "app:com.b")
        assertEquals("app:com.b", memory.resolveRestoreKey("apps_grid_Tümü", shorter))
    }

    @Test
    fun reorderedListRestoresExactContentIdInsteadOfStaleIndex() {
        val memory = FocusMemoryStore()
        memory.remember("shelf_movie_Aksiyon", "shelf_m:src1|m99", index = 0, contentId = "src1|m99")

        // m99 listede 0. indeksten 3. indekse taşındı ve anahtar ön eki değişti
        val reordered = listOf(
            "shelf_m_new:src1|m1",
            "shelf_m_new:src1|m2",
            "shelf_m_new:src1|m3",
            "shelf_m_new:src1|m99"
        )
        assertEquals("shelf_m_new:src1|m99", memory.resolveRestoreKey("shelf_movie_Aksiyon", reordered))
    }

    @Test
    fun emptyListAndOutOfBoundsScrollAreClampedSafely() {
        val memory = FocusMemoryStore()
        memory.remember("empty_sec", "k1", index = 5, contentId = "c1")
        memory.rememberScroll("empty_sec", index = 12, offset = 40)

        assertNull(memory.resolveRestoreKey("empty_sec", emptyList()))
        assertEquals(ScrollAnchor(0, 0), memory.restoreScroll("empty_sec", itemCount = 0))
        assertEquals(ScrollAnchor(3, 0), memory.restoreScroll("empty_sec", itemCount = 4))
        assertEquals(ScrollAnchor(12, 40), memory.restoreScroll("empty_sec", itemCount = 20))
        assertEquals(ScrollAnchor(0, 0), clampScrollAnchor(ScrollAnchor(-5, -10), itemCount = 10))
        assertEquals(ScrollAnchor(4, 25), clampScrollAnchor(ScrollAnchor(4, 25), itemCount = 5))
    }

    @Test
    fun listRefreshPreservesFocusIdentityWhenItemStillExists() {
        val memory = FocusMemoryStore()
        memory.remember("dock", "app:com.video", index = 2, contentId = "com.video")
        val refreshed = listOf("app:com.new_top", "app:com.music", "app:com.settings", "app:com.video")
        assertEquals("app:com.video", memory.resolveRestoreKey("dock", refreshed))
    }

    @Test
    fun nestedDialogFocusStackPopsIndependentlyInLifoAndOutOfOrder() {
        val stack = DialogFocusStack()
        stack.push("app_sheet", "dock", "app:com.tv", "com.tv")
        stack.push("appearance_dialog", "app_sheet", "btn_gorunum:1", "")
        stack.push("confirm_dialog", "appearance_dialog", "btn_sifirla:2", "")
        assertEquals(3, stack.depth())
        assertEquals("confirm_dialog", stack.top()?.dialogId)

        // Normal LIFO kapanışı
        val popped1 = stack.pop("confirm_dialog")
        assertNotNull(popped1)
        assertEquals("appearance_dialog", popped1?.openerSection)
        assertEquals(2, stack.depth())

        // Alttaki dialogun beklenmedik sırayla kapanması üsttekini silmemeli
        val outOfOrder = stack.pop("app_sheet")
        assertEquals("dock", outOfOrder?.openerSection)
        assertEquals("app:com.tv", outOfOrder?.openerKey)
        assertEquals(1, stack.depth())
        assertEquals("appearance_dialog", stack.top()?.dialogId)

        val last = stack.pop("appearance_dialog")
        assertEquals("app_sheet", last?.openerSection)
        assertEquals(0, stack.depth())
        assertNull(stack.pop("non_existent"))
    }

    @Test
    fun focusRequesterRegistrySupportsUnregisterMaxEntriesAndVisibilityFlags() {
        val registry = FocusRequesterRegistry<String>(maxEntries = 3)
        val r1 = "req-1"
        val r2 = "req-2"
        val r3 = "req-3"
        val r4 = "req-4"

        registry.register("dock", "a", r1, contentId = "pkg.a", index = 0, visible = true, enabled = true)
        registry.register("dock", "b", r2, contentId = "pkg.b", index = 1, visible = false, enabled = true)
        registry.register("dock", "c", r3, contentId = "pkg.c", index = 2, visible = true, enabled = false)
        assertEquals(3, registry.size())
        assertEquals(false, registry.lookup("dock", "b")?.visible)
        assertEquals(false, registry.lookup("dock", "c")?.enabled)

        // maxEntries aşılınca en eski kayıt düşer
        registry.register("dock", "d", r4, contentId = "pkg.d", index = 3)
        assertEquals(3, registry.size())
        assertNull(registry.lookup("dock", "a"))
        assertEquals(r4, registry.lookup("dock", "d")?.ref?.get())

        // unregister sadece aynı referans eşleştiğinde siler
        registry.unregister("dock", "d", "other-instance")
        assertNotNull(registry.lookup("dock", "d"))
        registry.unregister("dock", "d", r4)
        assertNull(registry.lookup("dock", "d"))
    }

    @Test
    fun delayedRestoreIsCanceledWhenUserNavigationEpochAdvances() {
        HayalFocusHub.requesters.clear()
        HayalFocusHub.markUserNavigation()
        val beforeEpoch = HayalFocusHub.userNavigationEpoch()
        HayalFocusHub.markUserNavigation()

        val result = HayalFocusHub.requestRestore(
            section = "dock",
            key = "app:com.example.tv",
            expectedEpoch = beforeEpoch,
            fallbackToNearest = true
        )
        assertEquals(FocusRestoreResult.CANCELED_BY_USER, result)
    }

    @Test
    fun keyDeduplicatorDoesNotBlockRapidDirectionalNavigation() {
        val dedup = FocusKeyDeduplicator(defaultWindowMs = 80L)
        assertEquals(false, isDiscreteDeduplicatedAction("dpad_right"))
        assertEquals(false, isDiscreteDeduplicatedAction("dpad_left"))
        assertEquals(false, isDiscreteDeduplicatedAction("dpad_up"))
        assertEquals(false, isDiscreteDeduplicatedAction("dpad_down"))
        assertEquals(true, isDiscreteDeduplicatedAction("menu"))
        assertEquals(true, isDiscreteDeduplicatedAction("back"))
        // Tekil eylem çift tetiklemesi bastırılır
        assertTrue(dedup.shouldAccept("menu:home", 1000L))
        assertEquals(false, dedup.shouldAccept("menu:home", 1020L))
        assertTrue(dedup.shouldAccept("menu:home", 1120L))
    }
    @Test
    fun focusRegistryOnlyAcceptsObservedFocusOfCurrentRequester() {
        val registry = FocusRequesterRegistry<Any>()
        val first = Any()
        val replacement = Any()
        registry.register("shelf", "movie:1", first)
        assertEquals(false, registry.isFocused("shelf", "movie:1", first))
        registry.setFocused("shelf", "movie:1", first, true)
        assertTrue(registry.isFocused("shelf", "movie:1", first))
        registry.register("shelf", "movie:1", replacement)
        registry.setFocused("shelf", "movie:1", first, true)
        assertEquals(false, registry.isFocused("shelf", "movie:1", replacement))
        registry.setFocused("shelf", "movie:1", replacement, true)
        assertTrue(registry.isFocused("shelf", "movie:1", replacement))
        registry.register("shelf", "movie:1", replacement, enabled = false)
        assertEquals(false, registry.isFocused("shelf", "movie:1", replacement))
    }

    @Test
    fun differentCategoriesRetainIndependentScrollAnchors() {
        val memory = FocusMemoryStore()
        memory.rememberScroll("movie_action", 8, 25)
        memory.rememberScroll("movie_drama", 2, 10)
        assertEquals(ScrollAnchor(8, 25), memory.restoreScroll("movie_action", 20))
        assertEquals(ScrollAnchor(2, 10), memory.restoreScroll("movie_drama", 5))
        assertEquals(ScrollAnchor(3, 0), memory.restoreScroll("movie_action", 4))
    }
    @Test
    fun lazyRestorePrefersContentIdentityOverOldIndex() {
        val keys = listOf("app:b", "app:c", "app:a")
        assertEquals(2, resolveLazyFocusIndex(keys, "app:a", 0))
        assertEquals(1, resolveLazyFocusIndex(keys, "app:removed", 1))
        assertEquals(2, resolveLazyFocusIndex(keys, "app:removed", 15))
        assertEquals(-1, resolveLazyFocusIndex(emptyList(), "app:a", 0))
    }

    @Test
    fun dialogFrameRetainsOriginalIndexAcrossFocusChanges() {
        val stack = DialogFocusStack()
        stack.push("detail", "shelf_radio_Tümü", "radio:3", "radio:3", 12)
        assertEquals(12, stack.pop("detail")?.openerIndex)
    }

    @Test
    fun popForRestorePreventsOutOfOrderFocusStealAndFallsBackToRootOpener() {
        val stack = DialogFocusStack()
        // Kök açan -> outer -> inner -> deep
        stack.push("outer", "shelf_movies", "poster:m12", "m12")
        stack.push("inner", "outer", "btn_detay", "")
        stack.push("deep", "", "", "") // boş açan bilgisi ile açılan iç dialog

        // En alttaki "outer" üstte başka dialoglar açıkken kapanırsa odak çalmamalı (null)
        assertNull(stack.popForRestore("outer"))
        assertEquals(2, stack.depth())
        assertEquals("deep", stack.top()?.dialogId)

        // Üstteki "deep" kapandığında kendi açanı boş olsa bile üstte "inner" hâlâ açık olduğundan
        // "deep" pop edilir, kendi açanını döndürür (ancak üstte inner kaldığı için root fallback tüketilmez)
        stack.popForRestore("deep")
        assertEquals(1, stack.depth())
        assertNotNull(stack.peekRootFallback())

        // "inner" artık stack'teki son modal; boş açanı olsa bile rootFallback ("shelf_movies:poster:m12") döner
        val stack2 = DialogFocusStack()
        stack2.push("modal_root", "dock", "app:com.tv", "com.tv")
        stack2.push("modal_child", "", "", "")
        assertNull(stack2.popForRestore("modal_root"))
        val finalRestore = stack2.popForRestore("modal_child")
        assertNotNull(finalRestore)
        assertEquals("dock", finalRestore?.openerSection)
        assertEquals("app:com.tv", finalRestore?.openerKey)
        assertEquals("com.tv", finalRestore?.openerContentId)
        assertEquals(0, stack2.depth())
        assertNull(stack2.peekRootFallback())
    }

    @Test
    fun resolveNearestCandidateUsesIndexProximityAndSkipsHiddenOrDisabled() {
        val registry = FocusRequesterRegistry<String>(maxEntries = 32)
        // Kasıtlı karışık kayıt sırası (LinkedHashMap ilk sıraya aldanmamalı)
        registry.register("shelf_a", "card_9", "r9", contentId = "id_9", index = 9, visible = true, enabled = true)
        registry.register("shelf_a", "card_4", "r4", contentId = "id_4", index = 4, visible = false, enabled = true)
        registry.register("shelf_a", "card_5", "r5", contentId = "id_5", index = 5, visible = true, enabled = false)
        registry.register("shelf_a", "card_1", "r1", contentId = "id_1", index = 1, visible = true, enabled = true)
        registry.register("shelf_a", "card_6", "r6", contentId = "id_6", index = 6, visible = true, enabled = true)

        // Hedef index = 5; 4 (gizli) ve 5 (devre dışı) elenir, en yakın geçerli öğe 6 (mesafe 1) seçilir (1 değil!)
        val nearest = registry.resolveNearestCandidate(
            section = "shelf_a",
            preferredKey = "card_missing",
            preferredContentId = "id_missing",
            preferredIndex = 5
        )
        assertNotNull(nearest)
        assertEquals("card_6", nearest?.key)
        assertEquals(6, nearest?.index)

        // İçerik kimliği eşleşmesi indeks mesafesinden önceliklidir
        val byContent = registry.resolveNearestCandidate(
            section = "shelf_a",
            preferredKey = "old_prefix:id_1",
            preferredContentId = "id_1",
            preferredIndex = 8
        )
        assertEquals("card_1", byContent?.key)
    }

    @Test
    fun categoryScrollAnchorsAndFocusKeysRemainIsolatedAcrossCategorySwitches() {
        val memory = FocusMemoryStore()
        memory.remember("home_cat_Filmler", "poster:src1|f12", index = 12, contentId = "src1|f12")
        memory.rememberScroll("home_cat_Filmler", index = 10, offset = 48)

        memory.remember("home_cat_Belgesel", "poster:src2|b3", index = 3, contentId = "src2|b3")
        memory.rememberScroll("home_cat_Belgesel", index = 2, offset = 12)

        // Başka kategoriye geçip geri dönüldüğünde önceki kategorinin kaydırma ve odak konumu sıfırlanmamalı
        assertEquals(ScrollAnchor(10, 48), memory.restoreScroll("home_cat_Filmler"))
        assertEquals("poster:src1|f12", memory.lastKey("home_cat_Filmler"))
        assertEquals(12, memory.lastIndex("home_cat_Filmler"))

        assertEquals(ScrollAnchor(2, 12), memory.restoreScroll("home_cat_Belgesel"))
        assertEquals("poster:src2|b3", memory.lastKey("home_cat_Belgesel"))
    }
}
