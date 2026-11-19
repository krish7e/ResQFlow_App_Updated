package com.example.domain

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PriorityFactorKey(val label: String) {
    PLAUSIBILITY("Model plausibility"),
    EVIDENCE("Evidence"),
    URGENCY("Urgency"),
    ACCESSIBILITY("Accessibility"),
    RESOURCES("Team capacity"),
    SEARCH_PENALTY("Prior search coverage"),
}

data class PriorityFactor(
    val key: PriorityFactorKey,
    val label: String,
    val value: Double,
    val note: String,
)

data class RankedSector(
    val sector: Sector,
    val score: Int,
    val factors: List<PriorityFactor>,
    val coverage: Double,
    val reasons: List<String>,
    val evidenceCount: Int,
)

data class TeamRecommendation(
    val team: Team,
    val score: Int,
    val why: List<String>,
)

object PriorityEngine {
    val DEFAULT_WEIGHTS = PriorityWeights()

    fun caseUrgency(hours: Double): Double {
        return max(0.3, min(1.0, 1.0 - (hours - 12.0) / 120.0))
    }

    fun rankSectors(
        sectors: List<Sector>,
        origin: LatLngPoint,
        flowBearing: Double,
        spread: Double,
        hours: Double,
        now: Long,
        observations: List<Observation>,
        searches: List<SearchRecord>,
        teams: List<Team>,
        weights: PriorityWeights,
    ): List<RankedSector> {
        if (sectors.isEmpty()) return emptyList()
        val maxPl = sectors.maxOf { it.plausibility }.coerceAtLeast(0.0001)
        val urg = caseUrgency(hours)
        val avail = teams.filter { it.available }

        return sectors.map { s ->
            val inside = observations.filter { o ->
                DriftEngine.pointInSector(s, LatLngPoint(o.lat, o.lng), origin, flowBearing, spread)
            }
            var ev = 0.0
            for (o in inside) {
                val ageH = (now - o.at) / 3_600_000.0
                ev += o.reliability * (if (o.verified) 1.0 else 0.4) * exp(-ageH / 12.0)
            }
            val recs = searches.filter { it.sectorId == s.id }
            val foundEv = recs.any { it.outcome == Outcome.FOUND_EVIDENCE }
            if (foundEv) ev += 0.5
            ev = min(1.0, ev)

            val neg = recs.filter { it.outcome == Outcome.NOT_FOUND || it.outcome == Outcome.PARTIAL }
            val coverage = 1.0 - neg.fold(1.0) { p, r ->
                p * (1.0 - r.coverage * (if (r.outcome == Outcome.PARTIAL) 0.5 else 1.0))
            }
            val inaccessible = recs.any { it.outcome == Outcome.INACCESSIBLE }
            val access = if (inaccessible) s.baseAccess * 0.3 else s.baseAccess
            val needsBoat = s.kind == SectorKind.DOWNSTREAM_NEAR || s.kind == SectorKind.DOWNSTREAM_FAR
            val capable = avail.filter { t ->
                !needsBoat || t.equipment.any { it.contains("boat", ignoreCase = true) }
            }
            val res = min(1.0, capable.size / 2.0)
            val pl = s.plausibility / maxPl
            val u = urg * s.hazard

            val positive = weights.plausibility * pl +
                weights.evidence * ev +
                weights.urgency * u +
                weights.accessibility * access +
                weights.resources * res
            val denom = (weights.plausibility + weights.evidence + weights.urgency + weights.accessibility + weights.resources)
                .let { if (it == 0.0) 1.0 else it }
            val penalty = min(0.95, weights.searchPenalty * coverage)
            val score = (100.0 * (positive / denom) * (1.0 - penalty)).roundToInt()

            val reasons = mutableListOf<String>()
            if (pl > 0.8) reasons.add("Highest model plausibility share under current flow assumptions")
            if (ev > 0.3) reasons.add("${inside.size} witness report(s)${if (foundEv) " + physical evidence" else ""} inside sector")
            if (u > 0.8) reasons.add("Fast water and early in survival window — time-critical")
            if (coverage > 0.3) reasons.add("Down-weighted: ${(coverage * 100).roundToInt()}% already searched without result")
            if (inaccessible) reasons.add("Marked inaccessible by a field team")
            if (res < 0.5) reasons.add(if (needsBoat) "Few available teams with boats" else "Few available teams")
            if (reasons.isEmpty()) reasons.add("Balanced across factors; no strong signal")

            RankedSector(
                sector = s,
                score = score,
                coverage = coverage,
                reasons = reasons,
                evidenceCount = inside.size,
                factors = listOf(
                    PriorityFactor(
                        PriorityFactorKey.PLAUSIBILITY,
                        "Model plausibility",
                        pl,
                        "${(s.plausibility * 100).roundToInt()}% relative share",
                    ),
                    PriorityFactor(
                        PriorityFactorKey.EVIDENCE,
                        "Evidence",
                        ev,
                        "${inside.size} obs",
                    ),
                    PriorityFactor(
                        PriorityFactorKey.URGENCY,
                        "Urgency",
                        u,
                        "${String.format("%.1f", hours)} h elapsed",
                    ),
                    PriorityFactor(
                        PriorityFactorKey.ACCESSIBILITY,
                        "Accessibility",
                        access,
                        if (inaccessible) "reported blocked" else "estimated",
                    ),
                    PriorityFactor(
                        PriorityFactorKey.RESOURCES,
                        "Team capacity",
                        res,
                        "${capable.size} suitable available",
                    ),
                    PriorityFactor(
                        PriorityFactorKey.SEARCH_PENALTY,
                        "Prior search coverage",
                        coverage,
                        "reduces score",
                    ),
                ),
            )
        }.sortedByDescending { it.score }
    }

    fun recommendTeams(sector: Sector, teams: List<Team>): List<TeamRecommendation> {
        val needsBoat = sector.kind == SectorKind.DOWNSTREAM_NEAR || sector.kind == SectorKind.DOWNSTREAM_FAR
        return teams.filter { it.available }.map { t ->
            var s = 0.0
            val why = mutableListOf<String>()
            val boat = t.equipment.any { it.contains("boat", ignoreCase = true) }
            if (needsBoat) {
                if (boat) {
                    s += 40
                    why.add("has boat")
                } else {
                    s -= 30
                }
                if ("swiftwater" in t.skills) {
                    s += 25
                    why.add("swiftwater trained")
                }
            } else {
                if ("ground search" in t.skills) {
                    s += 35
                    why.add("ground search")
                }
                if ("k9" in t.skills) {
                    s += 15
                    why.add("K9 unit")
                }
            }
            if ("first aid" in t.skills) {
                s += 10
                why.add("first aid")
            }
            val km = DriftEngine.distanceM(LatLngPoint(t.lat, t.lng), sector.center) / 1000.0
            s += max(0.0, 25.0 - km * 3.0)
            why.add("${String.format("%.1f", km)} km away")
            TeamRecommendation(team = t, score = s.roundToInt(), why = why)
        }.sortedByDescending { it.score }
    }
}
