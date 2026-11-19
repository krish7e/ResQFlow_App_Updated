package com.example

import com.example.domain.DriftEngine
import com.example.domain.DriftParams
import com.example.domain.LatLngPoint
import com.example.domain.Observation
import com.example.domain.Outcome
import com.example.domain.PriorityEngine
import com.example.domain.Role
import com.example.domain.Roles
import com.example.domain.SearchRecord
import com.example.domain.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResQDomainTests {
    @Test
    fun `offers only citizen volunteer and manager roles`() {
        assertEquals(listOf(Role.CITIZEN, Role.VOLUNTEER, Role.MANAGER), Roles.AVAILABLE_ROLES)
        assertEquals(Role.CITIZEN, Roles.normalizeRole("coordinator"))
        assertTrue(Roles.canPlanSearch(Role.VOLUNTEER))
        assertFalse(Roles.canPlanSearch(Role.CITIZEN))
        assertFalse(Roles.canManageResources(Role.VOLUNTEER))
        assertTrue(Roles.canManageResources(Role.MANAGER))
    }

    @Test
    fun `drift sectors sum plausibility to 1 and grow with time`() {
        val now = 1_700_000_000_000L
        val seed = SeedData.makeSeed(now)
        val c = seed.cases.first()
        val sectors = DriftEngine.simulateDrift(c, seed.flood, DriftParams(), 5.0)
        assertEquals(4, sectors.size)
        assertEquals(1.0, sectors.sumOf { it.plausibility }, 1e-5)
        val r2 = DriftEngine.distanceRangeKm(seed.flood, DriftParams(), 2.0).second
        val r10 = DriftEngine.distanceRangeKm(seed.flood, DriftParams(), 10.0).second
        assertTrue(r10 > r2)
    }

    @Test
    fun `unsuccessful search lowers priority and verified observation raises priority`() {
        val now = 1_700_000_000_000L
        val seed = SeedData.makeSeed(now)
        val c = seed.cases.first()
        val hours = 5.0
        val sectors = DriftEngine.simulateDrift(c, seed.flood, DriftParams(), hours)

        val base = PriorityEngine.rankSectors(
            sectors = sectors,
            origin = LatLngPoint(c.lastLat, c.lastLng),
            flowBearing = seed.flood.flowBearing,
            spread = 23.5,
            hours = hours,
            now = now,
            observations = emptyList(),
            searches = emptyList(),
            teams = seed.teams,
            weights = PriorityEngine.DEFAULT_WEIGHTS,
        )

        val afterSearch = PriorityEngine.rankSectors(
            sectors = sectors,
            origin = LatLngPoint(c.lastLat, c.lastLng),
            flowBearing = seed.flood.flowBearing,
            spread = 23.5,
            hours = hours,
            now = now,
            observations = emptyList(),
            searches = listOf(SearchRecord("x", c.id, sectors[1].id, outcome = Outcome.NOT_FOUND, coverage = 1.0, at = now, note = "")),
            teams = seed.teams,
            weights = PriorityEngine.DEFAULT_WEIGHTS,
        )

        val baseS1 = base.first { it.sector.id == sectors[1].id }.score
        val afterS1 = afterSearch.first { it.sector.id == sectors[1].id }.score
        assertTrue(afterS1 < baseS1)

        val s3 = sectors[3]
        val afterObs = PriorityEngine.rankSectors(
            sectors = sectors,
            origin = LatLngPoint(c.lastLat, c.lastLng),
            flowBearing = seed.flood.flowBearing,
            spread = 23.5,
            hours = hours,
            now = now,
            observations = listOf(Observation("o", c.id, s3.center.lat, s3.center.lng, "", now, true, 1.0)),
            searches = emptyList(),
            teams = seed.teams,
            weights = PriorityEngine.DEFAULT_WEIGHTS,
        )
        val baseS3 = base.first { it.sector.id == s3.id }.score
        val afterS3 = afterObs.first { it.sector.id == s3.id }.score
        assertTrue(afterS3 > baseS3)
    }
}
