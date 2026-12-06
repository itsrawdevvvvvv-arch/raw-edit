package com.rawedit.core.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCapabilityProfilerTest {
    @Test
    fun `fitAlignedDimensions aligns to 16 and scales down for low end`() {
        val (w, h) = DeviceCapabilityProfiler.fitAlignedDimensions(2160, 3840, 1280, 1280)
        assertEquals(0, w % 16)
        assertEquals(0, h % 16)
        assertTrue(w <= 1280 && h <= 1280)
        assertEquals(720, w)
        assertEquals(1280, h)
    }
}
