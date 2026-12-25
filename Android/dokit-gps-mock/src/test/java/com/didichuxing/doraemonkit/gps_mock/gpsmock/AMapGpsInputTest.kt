package com.didichuxing.doraemonkit.gps_mock.gpsmock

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

    @Test fun acceptsBoundaryCoordinatesWithoutTransformingThem() {
        val point = requireNotNull(parseGcjPoint("-180,90"))
        assertEquals(-180.0, point.longitude, 0.0)
        assertEquals(90.0, point.latitude, 0.0)
    }
}
