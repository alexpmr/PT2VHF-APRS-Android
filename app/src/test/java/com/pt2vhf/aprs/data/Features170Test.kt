package com.pt2vhf.aprs.data

import com.pt2vhf.aprs.core.radiusFilterInactive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Próxima versão: tracklog em trechos separados (#114) e aviso de filtro sem posição (relato do PY2TED). */
class Features170Test {
    private val min = 60_000L

    @Test fun continuousTrackStaysOneSegment() {
        val pts = (0 until 10).map { TrackPoint(-15.80 + it * 0.001, -47.90, it * min) }
        val segs = trackSegments(pts)
        assertEquals(1, segs.size)
        assertEquals(10, segs[0].size)
    }

    @Test fun nextDayInAnotherPlaceStartsNewSegment() {
        val day1 = listOf(TrackPoint(-15.80, -47.90, 0), TrackPoint(-15.81, -47.90, 5 * min))
        val day2 = listOf(TrackPoint(-23.55, -46.63, 20 * 60 * min), TrackPoint(-23.56, -46.63, 20 * 60 * min + 5 * min))
        val segs = trackSegments(day2 + day1)
        assertEquals(listOf(2, 2), segs.map { it.size })
        assertEquals(0L, segs[0].first().recordedAt)
    }

    @Test fun shortGapButImpossibleJumpStartsNewSegment() {
        val pts = listOf(TrackPoint(-15.80, -47.90, 0), TrackPoint(-16.80, -47.90, 2 * min))
        assertEquals(2, trackSegments(pts).size)
    }

    @Test fun gapLongerThanLimitSplitsEvenInSamePlace() {
        val pts = listOf(TrackPoint(-15.80, -47.90, 0), TrackPoint(-15.80, -47.90, 31 * min))
        assertEquals(2, trackSegments(pts).size)
    }

    @Test fun emptyTrackHasNoSegments() {
        assertEquals(0, trackSegments(emptyList()).size)
    }

    @Test fun radiusFilterNeedsPosition() {
        assertTrue(radiusFilterInactive("r/4000", null, null))
        assertTrue(radiusFilterInactive("m/200 r/50", -15.0, null))
        assertFalse(radiusFilterInactive("r/4000", -15.0, -47.0))
        assertFalse(radiusFilterInactive("m/200 b/PT2*", null, null))
        assertFalse(radiusFilterInactive("r/-15.0/-47.0/100", null, null))
    }

    @Test fun selectiveClearPicksOnlyMarkedTypes() {
        fun st(call: String, symbol: Char) = Station(call, -15.0, -47.0, '/', symbol, "", 1L, Medium.INTERNET, "", null, null)
        val all = listOf(st("CAR-9", '>'), st("WX-1", '_'), st("DIGI-1", '#'), st("CAR-7", '>'))
        val mobile = all.first().role
        assertEquals(setOf("CAR-9", "CAR-7"), callsWithRoles(all, setOf(mobile)))
        assertEquals(emptySet<String>(), callsWithRoles(all, emptySet()))
    }
}
