package com.example.domain

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Transparent, deterministic drift SIMULATION. Not a validated hydrological model.
@Serializable
data class DriftParams(
    val driftFactorMin: Double = 0.15,
    val driftFactorMax: Double = 0.6,
    val spreadDeg: Double = 22.0,
    val maxKm: Double = 30.0,
)

enum class SectorKind {
    ORIGIN,
    DOWNSTREAM_NEAR,
    DOWNSTREAM_FAR,
    BANK_EDDY,
}

data class Sector(
    val id: String,
    val label: String,
    val kind: SectorKind,
    val polygon: List<LatLngPoint>,
    val center: LatLngPoint,
    val distKm: Pair<Double, Double>,
    val plausibility: Double,
    val baseAccess: Double,
    val hazard: Double,
    val assumptions: String,
)

data class DriftPath(
    val label: String,
    val bearing: Double,
    val km: Double,
    val points: List<LatLngPoint>,
)

object DriftEngine {
    private const val METERS_PER_DEGREE = 111320.0

    fun offset(lat: Double, lng: Double, bearingDeg: Double, meters: Double): LatLngPoint {
        val b = bearingDeg * PI / 180.0
        val dy = cos(b) * meters
        val dx = sin(b) * meters
        return LatLngPoint(
            lat = lat + dy / METERS_PER_DEGREE,
            lng = lng + dx / (METERS_PER_DEGREE * cos(lat * PI / 180.0)),
        )
    }

    fun distanceM(a: LatLngPoint, b: LatLngPoint): Double {
        val dy = (b.lat - a.lat) * METERS_PER_DEGREE
        val dx = (b.lng - a.lng) * METERS_PER_DEGREE * cos(a.lat * PI / 180.0)
        return sqrt(dx * dx + dy * dy)
    }

    fun bearing(a: LatLngPoint, b: LatLngPoint): Double {
        val dy = (b.lat - a.lat) * METERS_PER_DEGREE
        val dx = (b.lng - a.lng) * METERS_PER_DEGREE * cos(a.lat * PI / 180.0)
        return ((atan2(dx, dy) * 180.0) / PI + 360.0) % 360.0
    }

    private fun angleDiff(a: Double, b: Double): Double {
        val d = abs(a - b) % 360.0
        return if (d > 180.0) 360.0 - d else d
    }

    fun distanceRangeKm(f: FloodConditions, p: DriftParams, hours: Double): Pair<Double, Double> {
        val minD = (f.velocityMin * p.driftFactorMin * 3600.0 * hours) / 1000.0
        val maxD = (f.velocityMax * p.driftFactorMax * 3600.0 * hours) / 1000.0
        return min(minD, p.maxKm) to min(maxD, p.maxKm)
    }

    private fun wedge(
        origin: LatLngPoint,
        bearingDeg: Double,
        spread: Double,
        r0: Double,
        r1: Double,
    ): List<LatLngPoint> {
        val pts = mutableListOf<LatLngPoint>()
        val steps = 10
        for (i in 0..steps) {
            pts.add(offset(origin.lat, origin.lng, bearingDeg - spread + (2.0 * spread * i) / steps, r1))
        }
        for (i in steps downTo 0) {
            pts.add(offset(origin.lat, origin.lng, bearingDeg - spread + (2.0 * spread * i) / steps, max(r0, 1.0)))
        }
        return pts
    }

    private fun circle(origin: LatLngPoint, radiusM: Double): List<LatLngPoint> {
        return List(24) { i -> offset(origin.lat, origin.lng, i * 15.0, radiusM) }
    }

    fun effectiveSpread(p: DriftParams, hours: Double): Double {
        return p.spreadDeg + min(hours, 48.0) * 0.3
    }

    fun simulateDrift(
        case: MissingCase,
        f: FloodConditions,
        p: DriftParams,
        hours: Double,
    ): List<Sector> {
        val o = LatLngPoint(case.lastLat, case.lastLng)
        val (dmin, dmax) = distanceRangeKm(f, p, max(hours, 0.25))
        val dmid = (dmin + dmax) / 2.0
        val spread = p.spreadDeg + min(hours, 48.0) * 0.3
        val originR = max(300.0, min(1200.0, dmin * 1000.0 * 0.4))

        val rawOrigin = 0.1 + 0.8 * exp(-hours / 6.0)
        val rawNear = 0.9
        val rawFar = 0.4 + 0.3 * (1.0 - exp(-hours / 12.0))
        val rawBank = 0.5
        val sum = rawOrigin + rawNear + rawFar + rawBank

        val midPt = offset(o.lat, o.lng, f.flowBearing, dmid * 600.0)
        val bankCenter = offset(midPt.lat, midPt.lng, f.flowBearing - 90.0, 400.0)

        return listOf(
            Sector(
                id = "${case.id}-S1",
                label = "S1 · Around last-known point",
                kind = SectorKind.ORIGIN,
                polygon = circle(o, originR),
                center = o,
                distKm = 0.0 to originR / 1000.0,
                plausibility = rawOrigin / sum,
                baseAccess = 0.8,
                hazard = 0.6,
                assumptions = "Person may be stranded or sheltering near where last seen. Share decays with elapsed time (e-fold 6 h).",
            ),
            Sector(
                id = "${case.id}-S2",
                label = "S2 · Downstream near channel",
                kind = SectorKind.DOWNSTREAM_NEAR,
                polygon = wedge(o, f.flowBearing, spread, originR, dmid * 1000.0),
                center = offset(o.lat, o.lng, f.flowBearing, ((originR / 1000.0 + dmid) / 2.0) * 1000.0),
                distKm = originR / 1000.0 to dmid,
                plausibility = rawNear / sum,
                baseAccess = 0.55,
                hazard = 1.0,
                assumptions = "Drift at ${p.driftFactorMin}–${p.driftFactorMax}× surface velocity, ±${spread.toInt()}° lateral spread.",
            ),
            Sector(
                id = "${case.id}-S3",
                label = "S3 · Downstream far reach",
                kind = SectorKind.DOWNSTREAM_FAR,
                polygon = wedge(o, f.flowBearing, spread, dmid * 1000.0, max(dmax, dmid + 0.2) * 1000.0),
                center = offset(o.lat, o.lng, f.flowBearing, ((dmid + dmax) / 2.0) * 1000.0),
                distKm = dmid to dmax,
                plausibility = rawFar / sum,
                baseAccess = 0.4,
                hazard = 1.0,
                assumptions = "Upper bound assumes sustained max velocity and continuous drift — least likely to hold.",
            ),
            Sector(
                id = "${case.id}-S4",
                label = "S4 · Bank & eddy catchment",
                kind = SectorKind.BANK_EDDY,
                polygon = circle(bankCenter, 450.0),
                center = bankCenter,
                distKm = (dmid * 0.6 - 0.45) to (dmid * 0.6 + 0.45),
                plausibility = rawBank / sum,
                baseAccess = 0.7,
                hazard = 0.75,
                assumptions = "Slower water on the inside bank where debris and people commonly collect.",
            ),
        )
    }

    fun pointInSector(
        s: Sector,
        pt: LatLngPoint,
        origin: LatLngPoint,
        flowBearing: Double,
        spread: Double,
    ): Boolean {
        if (s.kind == SectorKind.ORIGIN) return distanceM(s.center, pt) <= s.distKm.second * 1000.0
        if (s.kind == SectorKind.BANK_EDDY) return distanceM(s.center, pt) <= 450.0
        val d = distanceM(origin, pt) / 1000.0
        return d >= s.distKm.first && d <= s.distKm.second && angleDiff(bearing(origin, pt), flowBearing) <= spread
    }

    fun driftPaths(
        case: MissingCase,
        f: FloodConditions,
        p: DriftParams,
        hours: Double,
    ): List<DriftPath> {
        val o = LatLngPoint(case.lastLat, case.lastLng)
        val spread = effectiveSpread(p, hours)
        val (dmin, dmax) = distanceRangeKm(f, p, hours)
        val mid = (dmin + dmax) / 2.0
        val defs = listOf(
            Triple("Slow drift", f.flowBearing - spread * 0.6, dmin),
            Triple("Central scenario", f.flowBearing, mid),
            Triple("Fast drift", f.flowBearing + spread * 0.6, dmax),
        )
        return defs.map { (label, bear, km) ->
            val pts = List(9) { i ->
                offset(o.lat, o.lng, bear + sin(i / 2.0) * 4.0, (km * 1000.0 * i) / 8.0)
            }
            DriftPath(label = label, bearing = bear, km = km, points = pts)
        }
    }
}
