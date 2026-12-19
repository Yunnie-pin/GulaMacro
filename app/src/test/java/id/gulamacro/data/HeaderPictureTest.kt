package id.gulamacro.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HeaderPictureTest {

    @Test
    fun `large pictures shrink and keep their shape`() {
        assertEquals(1440 to 1080, HeaderPicture.sizeWithin(4000, 3000, longest = 1440))
        assertEquals(1080 to 1440, HeaderPicture.sizeWithin(3000, 4000, longest = 1440))
    }

    @Test
    fun `small pictures are not enlarged`() = assertEquals(320 to 200, HeaderPicture.sizeWithin(320, 200, longest = 1440))

    @Test
    fun `very thin pictures keep at least one pixel`() =
        assertEquals(1 to 1440, HeaderPicture.sizeWithin(1, 10_000, longest = 1440))
}
