package com.pt2vhf.aprs.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class BuildDateTest {
    @Test
    fun formatsBuildDateInTheAppLanguage() {
        assertEquals("25/12/2026", BuildDate.label("2026-12-25", Locale.forLanguageTag("pt-BR")))
        assertEquals(true, BuildDate.label("2026-12-25", Locale.US).startsWith("12/25/"))
        assertEquals("", BuildDate.label("", Locale.US))
        assertEquals("", BuildDate.label("invalida", Locale.US))
    }
}
