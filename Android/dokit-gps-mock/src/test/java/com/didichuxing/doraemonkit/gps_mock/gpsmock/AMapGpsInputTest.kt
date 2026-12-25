package com.didichuxing.doraemonkit.gps_mock.gpsmock

import com.didichuxing.doraemonkit.util.CoordinateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AMapGpsInputTest {
    @Test fun acceptsLongitudeFirstWithEitherComma() {
        for (text in listOf("120.12345,30.54321", " 120.12345 ， 30.54321 ")) {
            val point = requireNotNull(parseGcjPoint(text))
            assertEquals(120.12345, point.longitude, 0.0)
            assertEquals(30.54321, point.latitude, 0.0)
        }
    }

    @Test fun rejectsMalformedAndOutOfRangeCoordinates() {
        for (text in listOf("", "12", "1,2,3", "1,", "NaN,2", "1,Infinity", "181,0", "1,-91")) {
            assertNull(text, parseGcjPoint(text))
        }
    }

    @Test fun retainsGcjCoordinatesAcrossInternalMockFormat() {
        val point = requireNotNull(parseGcjPoint("120.12345,30.54321"))
        val internal = point.toMockPoint()
        val gcj = CoordinateUtils.bd09ToGcj02(internal.longitude, internal.latitude)
        assertEquals(point.longitude, gcj[0], 0.00001)
        assertEquals(point.latitude, gcj[1], 0.00001)
    }
}
