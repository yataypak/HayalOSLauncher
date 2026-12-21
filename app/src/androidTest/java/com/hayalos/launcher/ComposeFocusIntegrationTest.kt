package com.hayalos.launcher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * BÖLÜM 1/16: Jetpack Compose UI ve gerçek FocusRequester testleri.
 * - Görünmez/devre dışı FocusBox odak & tıklama engeli
 * - Aynı isimli GlassButton örneklerinin çakışmadan ayrılması
 * - safeRequest gerçek odak doğrulaması
 * - Ekran dışı LazyRow öğesine merkezi BindHayalLazyFocusRestore ile kaydırıp odaklanma
 * - Kategori geçişlerinde her kategorinin kaydırma konumunun korunması
 * - İç içe HayalDialogFocusGuard sıra dışı ve LIFO kapanış davranışı
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ComposeFocusIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun resetFocusState() {
        HayalFocusHub.markUserNavigation()
        HayalFocusHub.requesters.clear()
        HayalFocusHub.dialogStack.clear()
        HayalFocusHub.dialogDepth.intValue = 0
        HayalFocusHub.lastFocusedLabel.value = "Yok"
        HayalFocusHub.memory.clearSection("test_vis")
        HayalFocusHub.memory.clearSection("dup_btn_sec")
        HayalFocusHub.memory.clearSection("offscreen_row")
        HayalFocusHub.memory.clearSection("cat_filmler")
        HayalFocusHub.memory.clearSection("cat_diziler")
        HayalFocusHub.memory.clearSection("dlg_host")
        HayalFocusHub.memory.clearSection("dlg_outer_sec")
    }

    @Test
    fun focusBoxHiddenAndDisabledCannotReceiveFocusOrInvokeClick() {
        var hiddenClicks by mutableIntStateOf(0)
        var disabledClicks by mutableIntStateOf(0)
        var activeClicks by mutableIntStateOf(0)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalFocusSection provides "test_vis") {
                Column {
                    FocusBox(
                        modifier = Modifier.width(160.dp).height(48.dp).testTag("hidden_box"),
                        focusKey = "hidden_item",
                        visible = false,
                        enabled = true,
                        onClick = { hiddenClicks++ }
                    ) { Text("Gizli") }
                    FocusBox(
                        modifier = Modifier.width(160.dp).height(48.dp).testTag("disabled_box"),
                        focusKey = "disabled_item",
                        visible = true,
                        enabled = false,
                        onClick = { disabledClicks++ }
                    ) { Text("Devre Dışı") }
                    FocusBox(
                        modifier = Modifier.width(160.dp).height(48.dp).testTag("active_box"),
                        focusKey = "active_item",
                        visible = true,
                        enabled = true,
                        onClick = { activeClicks++ }
                    ) { Text("Aktif") }
                }
            }
        }
        composeTestRule.waitForIdle()

        val epoch = HayalFocusHub.userNavigationEpoch()
        composeTestRule.runOnIdle {
            assertEquals(
                FocusRestoreResult.HIDDEN,
                HayalFocusHub.requestRestore("test_vis", "hidden_item", expectedEpoch = epoch, fallbackToNearest = false)
            )
            assertEquals(
                FocusRestoreResult.DISABLED,
                HayalFocusHub.requestRestore("test_vis", "disabled_item", expectedEpoch = epoch, fallbackToNearest = false)
            )
            assertEquals(
                FocusRestoreResult.OK,
                HayalFocusHub.requestRestore("test_vis", "active_item", expectedEpoch = epoch, fallbackToNearest = false)
            )
        }

        composeTestRule.onNodeWithTag("hidden_box").assertIsNotFocused()
        composeTestRule.onNodeWithTag("disabled_box").assertIsNotFocused()
        composeTestRule.onNodeWithTag("active_box").assertIsFocused()

        composeTestRule.onNodeWithTag("hidden_box").performTouchInput { click() }
        composeTestRule.onNodeWithTag("disabled_box").performTouchInput { click() }
        composeTestRule.onNodeWithTag("active_box").performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()

        assertEquals(0, hiddenClicks)
        assertEquals(0, disabledClicks)
        assertEquals(1, activeClicks)
    }

    @Test
    fun duplicateGlassButtonsRegisterDistinctRequestersAndFocusIndependently() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalFocusSection provides "dup_btn_sec") {
                Column {
                    GlassButton(
                        text = "Kaydet",
                        icon = Icons.Rounded.Check,
                        modifier = Modifier.testTag("save_btn_1"),
                        onClick = {}
                    )
                    GlassButton(
                        text = "Kaydet",
                        icon = Icons.Rounded.Check,
                        modifier = Modifier.testTag("save_btn_2"),
                        onClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val entries = HayalFocusHub.requesters.sectionEntries("dup_btn_sec")
        assertEquals(2, entries.size)
        assertNotEquals(entries[0].key, entries[1].key)

        composeTestRule.runOnIdle {
            entries[1].ref.get()?.safeRequest()
        }
        composeTestRule.onNodeWithTag("save_btn_2").assertIsFocused()
        composeTestRule.onNodeWithTag("save_btn_1").assertIsNotFocused()
        assertEquals(entries[1].key, HayalFocusHub.memory.lastKey("dup_btn_sec"))
    }

    @Test
    fun safeRequestReturnsRealOutcomeOnUnattachedAndFailingVerification() {
        val unattached = FocusRequester()
        assertFalse(unattached.safeRequest())

        val attached = FocusRequester()
        composeTestRule.setContent {
            FocusBox(
                modifier = Modifier.width(120.dp).height(48.dp).testTag("safe_req_box"),
                focusSection = "test_vis",
                focusKey = "safe_req_item",
                focusRequester = attached,
                onClick = {}
            ) { Text("Hedef") }
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle {
            assertFalse(attached.safeRequest(verifyFocus = { false }))
            assertTrue(attached.safeRequest(verifyFocus = { true }))
        }
        composeTestRule.onNodeWithTag("safe_req_box").assertIsFocused()
    }

    @Test
    fun offScreenLazyRowItemScrollsIntoViewAndReceivesRealFocus() {
        val items = (0 until 30).map { "item_$it" }
        var triggerRestore by mutableStateOf(false)

        composeTestRule.setContent {
            val listState = rememberHayalLazyListState("offscreen_row", items.size)
            BindHayalLazyFocusRestore("offscreen_row", items.map { "card:$it" },
                isVisible = { index -> listState.layoutInfo.visibleItemsInfo.any { it.index == index } },
                scrollTo = { index -> listState.scrollToItem(index) })
            if (triggerRestore) {
                androidx.compose.runtime.LaunchedEffect(triggerRestore) {
                    HayalFocusHub.dispatchRestore(
                        FocusRestoreFrame("test", "offscreen_row", "card:item_25", "item_25", 25),
                        HayalFocusHub.userNavigationEpoch(),
                        HayalFocusHub.dialogGeneration()
                    )
                }
            }
            CompositionLocalProvider(LocalFocusSection provides "offscreen_row") {
                Box(Modifier.width(360.dp)) {
                    LazyRow(state = listState) {
                        itemsIndexed(items, key = { _, id -> id }) { idx, id ->
                            FocusBox(
                                modifier = Modifier.width(120.dp).height(72.dp).testTag("card_$id"),
                                focusSection = "offscreen_row",
                                focusKey = "card",
                                contentId = id,
                                focusIndex = idx,
                                onClick = {}
                            ) { Text(id) }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        triggerRestore = true
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching { composeTestRule.onNodeWithTag("card_item_25").assertIsFocused(); true }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("card_item_25").assertIsFocused()
    }

    @Test
    fun categorySwitchPreservesEachCategoryScrollPosition() {
        val items = (0 until 25).map { "cat_item_$it" }
        var activeCat by mutableStateOf("filmler")
        var currentFirstVisible by mutableIntStateOf(0)
        var scrollToEight by mutableStateOf(false)

        composeTestRule.setContent {
            val section = "cat_$activeCat"
            val listState = rememberHayalLazyListState(section, items.size)
            currentFirstVisible = listState.firstVisibleItemIndex
            androidx.compose.runtime.LaunchedEffect(scrollToEight) {
                if (scrollToEight) {
                    listState.scrollToItem(8, 0)
                    scrollToEight = false
                }
            }
            Box(Modifier.width(360.dp)) {
                LazyRow(state = listState) {
                    itemsIndexed(items, key = { _, id -> "${activeCat}_$id" }) { idx, id ->
                        FocusBox(
                            modifier = Modifier.width(120.dp).height(64.dp),
                            focusSection = section,
                            focusKey = "poster",
                            contentId = "${activeCat}_$id",
                            focusIndex = idx,
                            onClick = {}
                        ) { Text(id) }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        scrollToEight = true
        composeTestRule.waitUntil(timeoutMillis = 3_000L) { currentFirstVisible >= 8 }
        composeTestRule.waitForIdle()

        activeCat = "diziler"
        composeTestRule.waitUntil(timeoutMillis = 3_000L) { currentFirstVisible == 0 }
        composeTestRule.waitForIdle()

        activeCat = "filmler"
        composeTestRule.waitUntil(timeoutMillis = 3_000L) { currentFirstVisible >= 8 }
        assertTrue(currentFirstVisible >= 8)
    }

    @Test
    fun nestedDialogFocusGuardRestoresOuterOpenerAndIgnoresOutOfOrderUnderlayClose() {
        var showOuter by mutableStateOf(false)
        var showInner by mutableStateOf(false)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalFocusSection provides "dlg_host") {
                Column {
                    FocusBox(
                        modifier = Modifier.width(160.dp).height(48.dp).testTag("home_opener"),
                        focusKey = "open_outer_btn",
                        onClick = { showOuter = true }
                    ) { Text("Aç") }
                }
            }
            if (showOuter) {
                Dialog(onDismissRequest = { showOuter = false }) {
                    HayalDialogFocusGuard("dlg_outer")
                    CompositionLocalProvider(LocalFocusSection provides "dlg_outer_sec") {
                        FocusBox(
                            modifier = Modifier.width(160.dp).height(48.dp).testTag("outer_btn"),
                            focusKey = "open_inner_btn",
                            onClick = { showInner = true }
                        ) { Text("İç Dialog") }
                    }
                }
            }
            if (showInner) {
                Dialog(onDismissRequest = { showInner = false }) {
                    val innerReq = remember { FocusRequester() }
                    HayalDialogFocusGuard("dlg_inner", firstFocusRequester = innerReq)
                    FocusBox(
                        modifier = Modifier.width(160.dp).height(48.dp).testTag("inner_btn"),
                        focusSection = "dlg_inner_sec",
                        focusKey = "close_inner_btn",
                        focusRequester = innerReq,
                        onClick = { showInner = false }
                    ) { Text("Kapat") }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle {
            HayalFocusHub.requestRestore("dlg_host", "open_outer_btn")
        }
        composeTestRule.onNodeWithTag("home_opener").assertIsFocused()

        composeTestRule.onNodeWithTag("home_opener").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            HayalFocusHub.requestRestore("dlg_outer_sec", "open_inner_btn")
        }
        composeTestRule.onNodeWithTag("outer_btn").assertIsFocused()

        composeTestRule.onNodeWithTag("outer_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("inner_btn").assertIsFocused()
                true
            }.getOrDefault(false)
        }

        // Alttaki dialog sıra dışı kapanırsa odak arka plana çalınmamalı
        showOuter = false
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(120L)
        composeTestRule.onNodeWithTag("inner_btn").assertIsFocused()

        // Son üst dialog kapanınca kök açana (home_opener) geri dönülmeli
        showInner = false
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            runCatching {
                composeTestRule.onNodeWithTag("home_opener").assertIsFocused()
                true
            }.getOrDefault(false)
        }
        assertNotNull(HayalFocusHub.memory.lastKey("dlg_host"))
    }
}
