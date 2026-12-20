package com.hayalos.launcher
import org.junit.Assert.*
import org.junit.Test
class HayBookLibraryTest {
 @Test fun pagesPreserveWords(){val text=(1..200).joinToString(" "){"kelime$it"};val pages=HayBookLibrary.paginate(text,120);assertTrue(pages.size>1);assertEquals(text,pages.joinToString(" "));assertTrue(pages.all{it.length<=120})}
 @Test fun emptyText(){assertTrue(HayBookLibrary.paginate("   ").isEmpty())}
}
