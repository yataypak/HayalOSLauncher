package com.hayalos.launcher

import org.junit.Assert.*
import org.junit.Test

class RemoteInputRoutingTest {
    @Test fun identicalPhysicalEventIsSuppressedButFastDistinctPressesAreNot() {
        val ledger=PhysicalPressLedger()
        ledger.remember(1,82,139,1000)
        assertTrue(ledger.wasHandled(1,82,139,1000))
        assertFalse(ledger.wasHandled(1,82,139,1020))
        assertFalse(ledger.wasHandled(2,82,139,1000))
        assertFalse(ledger.wasHandled(1,82,127,1000))
        ledger.clear()
        assertFalse(ledger.wasHandled(1,82,139,1000))
    }

    @Test fun menuUsesConfiguredWindowAndDoesNotMixDevices() {
        assertEquals(LauncherMenuDestination.APPS,launcherMenuDestination("home",1000,0,false,650,false))
        assertEquals(LauncherMenuDestination.RECENT,launcherMenuDestination("apps",1020,1000,true,650,false))
        assertEquals(LauncherMenuDestination.RECENT,launcherMenuDestination("apps",1850,1000,true,850,false))
        assertEquals(LauncherMenuDestination.HOME,launcherMenuDestination("apps",1851,1000,true,850,false))
        assertEquals(LauncherMenuDestination.HOME,launcherMenuDestination("apps",1020,1000,false,650,false))
        assertEquals(LauncherMenuDestination.RETURN,launcherMenuDestination("recent",1020,0,false,650,false))
        assertEquals(LauncherMenuDestination.RECENT,launcherMenuDestination("home",1020,0,false,650,true))
    }
}
