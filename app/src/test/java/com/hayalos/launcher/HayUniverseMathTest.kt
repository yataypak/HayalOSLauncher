package com.hayalos.launcher
import org.junit.Assert.*
import org.junit.Test
class HayUniverseMathTest {
 @Test fun orbitSelectionWraps(){assertEquals(4,HayUniverseMath.next(0,5,-1));assertEquals(0,HayUniverseMath.next(4,5,1))}
 @Test fun freeFallIsBounded(){assertEquals(4.905,HayUniverseMath.fallDistance(1.0,9.81,20.0),.0001);assertEquals(20.0,HayUniverseMath.fallDistance(8.0,9.81,20.0),.0001)}
 @Test fun deadzoneAndDirection(){assertNull(HayUniverseMath.axisDirection(.1f,.2f));assertEquals(android.view.KeyEvent.KEYCODE_DPAD_RIGHT,HayUniverseMath.axisDirection(.8f,.1f))}
}
