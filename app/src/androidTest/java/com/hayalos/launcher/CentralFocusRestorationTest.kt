package com.hayalos.launcher

import androidx.compose.ui.focus.FocusRequester
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * BÖLÜM 1/16: Android çalışma zamanında gerçek FocusRequester nesneleriyle
 * kayıt/temizlik, iç içe dialog odak yığını, kullanıcı hareketi iptali ve
 * kararlı anahtar testleri. (Compose UI test kütüphanesi proje bağımlılıklarına
 * ekli olmadığından AndroidJUnit4 ile çalışır; emülatör/cihaz ortamında çalıştırılır.)
 */
@RunWith(AndroidJUnit4::class)
class CentralFocusRestorationTest {

    @Test
    fun focusRequesterRegistrationAndUnregistrationWorksWithRealRequesters() {
        HayalFocusHub.requesters.clear()
        val requester = FocusRequester()
        HayalFocusHub.registerRequester(
            section = "test_shelf",
            key = "card:src1|item7",
            requester = requester,
            contentId = "src1|item7",
            index = 2,
            visible = true,
            enabled = true
        )
        assertEquals(1, HayalFocusHub.requesters.sectionEntries("test_shelf").size)
        assertEquals("src1|item7", HayalFocusHub.requesters.lookup("test_shelf", "card:src1|item7")?.contentId)

        HayalFocusHub.unregisterRequester("test_shelf", "card:src1|item7", requester)
        assertTrue(HayalFocusHub.requesters.sectionEntries("test_shelf").isEmpty())
    }

    @Test
    fun hiddenAndDisabledRequestersReportExplicitRestoreResults() {
        HayalFocusHub.requesters.clear()
        val hiddenReq = FocusRequester()
        val disabledReq = FocusRequester()
        val epoch = HayalFocusHub.userNavigationEpoch()

        HayalFocusHub.registerRequester("shelf_test", "hidden_item", hiddenReq, visible = false, enabled = true)
        HayalFocusHub.registerRequester("shelf_test", "disabled_item", disabledReq, visible = true, enabled = false)

        assertEquals(
            FocusRestoreResult.HIDDEN,
            HayalFocusHub.requestRestore("shelf_test", "hidden_item", expectedEpoch = epoch, fallbackToNearest = false)
        )
        assertEquals(
            FocusRestoreResult.DISABLED,
            HayalFocusHub.requestRestore("shelf_test", "disabled_item", expectedEpoch = epoch, fallbackToNearest = false)
        )
        HayalFocusHub.requesters.clear()
    }

    @Test
    fun nestedDialogFocusStackTracksDepthAndRestoresOpenerMetadata() {
        HayalFocusHub.dialogStack.clear()
        HayalFocusHub.memory.remember("dock", "app:com.example.video", index = 1, contentId = "com.example.video")
        HayalFocusHub.lastFocusedLabel.value = "dock:app:com.example.video"

        val outer = HayalFocusHub.pushDialog("app_sheet_com.example.video")
        assertEquals("dock", outer.openerSection)
        assertEquals("app:com.example.video", outer.openerKey)
        assertEquals(1, HayalFocusHub.dialogStack.depth())

        HayalFocusHub.lastFocusedLabel.value = "app_sheet:btn_gorunum_a1"
        val inner = HayalFocusHub.pushDialog("appearance_dialog")
        assertEquals("app_sheet", inner.openerSection)
        assertEquals(2, HayalFocusHub.dialogStack.depth())

        val poppedInner = HayalFocusHub.popDialog("appearance_dialog")
        assertNotNull(poppedInner)
        assertEquals(1, HayalFocusHub.dialogStack.depth())
        assertEquals("app_sheet_com.example.video", HayalFocusHub.dialogStack.top()?.dialogId)

        val poppedOuter = HayalFocusHub.popDialog("app_sheet_com.example.video")
        assertEquals("dock", poppedOuter?.openerSection)
        assertEquals("app:com.example.video", poppedOuter?.openerKey)
        assertEquals(0, HayalFocusHub.dialogStack.depth())
        assertNull(HayalFocusHub.popDialog("missing"))
    }

    @Test
    fun buildStableFocusKeySeparatesIdenticalLabelsAndScrollClamps() {
        val a = buildStableFocusKey("btn_kaydet", "slot_1")
        val b = buildStableFocusKey("btn_kaydet", "slot_2")
        assertNotEquals(a, b)
        assertEquals(ScrollAnchor(0, 0), clampScrollAnchor(ScrollAnchor(9, 45), itemCount = 0))
        assertEquals(ScrollAnchor(2, 0), clampScrollAnchor(ScrollAnchor(9, 45), itemCount = 3))
    }
}
