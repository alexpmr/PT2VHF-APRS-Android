package com.pt2vhf.aprs.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Data em que a versão foi gerada (BuildConfig.BUILD_DATE, "aaaa-mm-dd"), no formato curto do idioma. */
object BuildDate {
    fun label(iso: String, locale: Locale): String = try {
        LocalDate.parse(iso).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale))
    } catch (_: Exception) {
        ""
    }
}
