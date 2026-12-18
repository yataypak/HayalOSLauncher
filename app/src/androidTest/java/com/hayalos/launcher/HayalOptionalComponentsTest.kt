package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.zip.ZipFile

@RunWith(AndroidJUnit4::class)
class HayalOptionalComponentsTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun baseKeepsRequiredEnginesAndExcludesOptionalNativeLibraries() {
        val names = ZipFile(context.applicationInfo.sourceDir).use { zip ->
            zip.entries().asSequence().filter { it.name.startsWith("lib/") }
                .map { it.name.substringAfterLast('/') }.toSet()
        }
        for (name in listOf("libvosk.so", "libjnidispatch.so", "liblibretrodroid.so", "libopenvpn.so", "libovpnexec.so", "libovpnutil.so")) {
            assertFalse("Optional or removed library bundled: $name", name in names)
        }
        assertTrue("Translation must remain built in", "libtranslate_jni.so" in names)
        assertTrue("HayCast must remain built in", "libjingle_peerconnection_so.so" in names)
    }

    @Test fun installedSameSignerComponentsCanLoad() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("optionalComponents") == "true")
        assertTrue(HayalComponents.isInstalled(context, HayalComponent.SPEECH))
        assertTrue(HayalComponents.isInstalled(context, HayalComponent.GAME))
        val speech = HayalComponents.speech(context)
        val game = HayalComponents.game(context)
        assertEquals("com.hayalos.components.speech.VoskEngine", speech.javaClass.name)
        assertEquals("com.hayalos.components.game.RetroEngine", game.javaClass.name)
        Class.forName("org.vosk.LibVosk", true, speech.javaClass.classLoader)
        Class.forName("com.swordfish.libretrodroid.GLRetroView", true, game.javaClass.classLoader)
        speech.stop()
    }
}
