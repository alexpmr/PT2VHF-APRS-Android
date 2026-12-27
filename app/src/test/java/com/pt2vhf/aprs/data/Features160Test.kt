package com.pt2vhf.aprs.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Versão 1.6: chips de tipo com contagem no mapa (#58.1). */
class Features160Test {
    private fun st(call: String, symbol: Char) =
        Station(call, -15.0, -47.0, '/', symbol, "", 1L, Medium.INTERNET, "", null, null)

    @Test fun roleCountsFollowTypeOrderAndSkipEmptyTypes() {
        val all = listOf(st("A", '_'), st("B", '>'), st("C", '>'), st("D", '#'))
        val counts = stationRoleCounts(all)
        assertEquals(listOf(InternalText.ROLE_MOBILE to 2, InternalText.ROLE_WEATHER to 1, InternalText.ROLE_DIGI to 1),
            counts.map { it.first to it.second }.filter { it.first != InternalText.ROLE_STATION })
        assertEquals(all.size, counts.sumOf { it.second })
    }

    @Test fun tappingActiveRoleGoesBackToAll() {
        val mobile = setOf(InternalText.ROLE_MOBILE)
        assertEquals(mobile, toggleMapRole(emptySet(), InternalText.ROLE_MOBILE))
        assertEquals(emptySet<String>(), toggleMapRole(mobile, InternalText.ROLE_MOBILE))
        assertEquals(setOf(InternalText.ROLE_DIGI), toggleMapRole(mobile, InternalText.ROLE_DIGI))
        assertEquals(emptySet<String>(), toggleMapRole(mobile, null))
        // Vários tipos escolhidos na lista: tocar num chip deixa só ele.
        assertEquals(mobile, toggleMapRole(setOf(InternalText.ROLE_MOBILE, InternalText.ROLE_DIGI), InternalText.ROLE_MOBILE))
    }
}
