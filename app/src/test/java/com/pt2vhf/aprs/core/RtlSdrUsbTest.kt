package com.pt2vhf.aprs.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RtlSdrUsbTest {
    @Test
    fun recognizesCommonDongles() {
        assertTrue(RtlSdrUsb.isRtlSdr(0x0bda, 0x2838)) // RTL-SDR Blog V3/V4 e genéricos
        assertTrue(RtlSdrUsb.isRtlSdr(0x0bda, 0x2832))
        assertFalse(RtlSdrUsb.isRtlSdr(0x0bda, 0x8153)) // adaptador de rede Realtek
        assertFalse(RtlSdrUsb.isRtlSdr(0x0403, 0x6001)) // FTDI (TNC USB)
    }
}
