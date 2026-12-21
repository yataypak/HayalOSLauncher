package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRoleStateTest {
    @Test fun androidRoleTakesPrecedenceOverResolvedActivity() {
        assertEquals(SystemAccessState.DENIED, resolveHomeRoleState(true,false,"hayal","hayal",true))
        assertEquals(SystemAccessState.GRANTED, resolveHomeRoleState(true,true,"other","hayal",true))
    }
    @Test fun legacyHomeResolutionAndUnavailableDeviceAreDistinct() {
        assertEquals(SystemAccessState.GRANTED, resolveHomeRoleState(false,false,"hayal","hayal",true))
        assertEquals(SystemAccessState.DENIED, resolveHomeRoleState(false,false,"other","hayal",true))
        assertEquals(SystemAccessState.DENIED, resolveHomeRoleState(false,false,null,"hayal",true))
        assertEquals(SystemAccessState.UNSUPPORTED, resolveHomeRoleState(false,false,null,"hayal",false))
    }
}
