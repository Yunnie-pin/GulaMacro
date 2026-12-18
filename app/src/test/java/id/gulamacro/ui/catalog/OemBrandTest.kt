package id.gulamacro.ui.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OemBrandTest {

    @Test
    fun `sub-brands map to their parent's battery manager`() {
        assertEquals(OemBrand.XIAOMI, OemBrand.of("Redmi"))
        assertEquals(OemBrand.XIAOMI, OemBrand.of("POCO"))
        assertEquals(OemBrand.OPPO, OemBrand.of("realme"))
        assertEquals(OemBrand.OPPO, OemBrand.of("OnePlus"))
        assertEquals(OemBrand.VIVO, OemBrand.of("iQOO"))
        assertEquals(OemBrand.SAMSUNG, OemBrand.of(" samsung "))
    }

    @Test
    fun `stock-like brands need no extra step`() {
        assertNull(OemBrand.of("Google"))
        assertNull(OemBrand.of(""))
    }

    @Test
    fun `every brand has at least one vendor screen to try`() {
        OemBrand.entries.forEach { assertTrue(it.name, it.screens.isNotEmpty()) }
    }
}
