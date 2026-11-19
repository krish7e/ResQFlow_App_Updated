package com.example.domain

import kotlin.math.min
import kotlin.math.roundToInt

data class RiskFactor(
    val label: String,
    val value: Double,
    val weight: Double,
)

data class RiskScoreResult(
    val score: Int,
    val factors: List<RiskFactor>,
)

object RiskEngine {
    fun riskScore(z: RiskZone): RiskScoreResult {
        val depth = min(1.0, z.depthM / 2.5)
        val pop = min(1.0, z.population / 20000.0)
        val dmg = min(1.0, z.damageReports / 30.0)
        val access = 1.0 - z.accessibility
        val score = (100.0 * (0.4 * depth + 0.25 * pop + 0.2 * dmg + 0.15 * access)).roundToInt()
        return RiskScoreResult(
            score = score,
            factors = listOf(
                RiskFactor("Flood depth", depth, 0.4),
                RiskFactor("Population exposed", pop, 0.25),
                RiskFactor("Damage reports", dmg, 0.2),
                RiskFactor("Poor accessibility", access, 0.15),
            ),
        )
    }

    fun riskLevel(z: RiskZone): Severity {
        if (z.confidence < 0.3) return Severity.UNKNOWN
        val s = riskScore(z).score
        return when {
            s >= 70 -> Severity.CRITICAL
            s >= 50 -> Severity.HIGH
            s >= 30 -> Severity.MEDIUM
            else -> Severity.LOW
        }
    }
}
