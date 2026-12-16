package com.sinjartv.rstv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RamiReligionCategoryTest {
    @Test
    fun islamicChannelsAreDetectedByNameOrGroup() {
        assertEquals(RamiReligionCategory.ISLAMIC, RamiReligionCategory.of("Iqraa TV", null))
        assertEquals(RamiReligionCategory.ISLAMIC, RamiReligionCategory.of("قناة القرآن الكريم", null))
        assertEquals(RamiReligionCategory.ISLAMIC, RamiReligionCategory.of("Channel 9", "Quran"))
    }

    @Test
    fun christianAndJewishChannelsAreSeparated() {
        assertEquals(RamiReligionCategory.CHRISTIAN, RamiReligionCategory.of("Church TV", null))
        assertEquals(RamiReligionCategory.CHRISTIAN, RamiReligionCategory.of("قناة المسيحية", null))
        assertEquals(RamiReligionCategory.JEWISH, RamiReligionCategory.of("Torah Channel", null))
    }

    @Test
    fun nonReligiousChannelsReturnNull() {
        assertNull(RamiReligionCategory.of("Al Jazeera", "News"))
        assertNull(RamiReligionCategory.of(null, null))
    }
}
