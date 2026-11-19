package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DriftEngine
import com.example.domain.DriftParams
import com.example.domain.FloodConditions
import com.example.domain.LatLngPoint
import com.example.domain.Outcome
import com.example.domain.PersistedDemoState
import com.example.domain.PriorityEngine
import com.example.domain.PriorityFactorKey
import com.example.domain.PriorityWeights
import com.example.domain.Roles
import com.example.ui.components.ChipOption
import com.example.ui.components.FilterChipGroup
import com.example.ui.components.FloodMapCanvas
import com.example.ui.components.MapMarker
import com.example.ui.components.MapShape
import com.example.ui.components.MeterBar
import com.example.ui.components.MeterTone
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.components.SimBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.timeAgo
import com.example.ui.theme.ResQColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun SearchCasesScreen(
    demo: PersistedDemoState,
    onOpenCase: (String) -> Unit,
    onNewCaseReport: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ResQColors.FeatureGradient)
                    .padding(16.dp),
            ) {
                Column {
                    Text(
                        "Decision support, not location finding",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Search sectors come from a transparent drift simulation plus field evidence. They never show where a person is — only where searching is most worthwhile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            SectionTitle(
                title = "Missing-person cases",
                trailing = {
                    TextButton(onClick = onNewCaseReport) {
                        Text("+ New case", color = ResQColors.Primary, style = MaterialTheme.typography.labelMedium)
                    }
                },
            )

            if (demo.cases.isEmpty()) {
                ResQPanel {
                    Text(
                        "No cases. Report a missing person from “Report an Emergency / Send SOS”.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ResQColors.MutedForeground,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    demo.cases.forEach { c ->
                        val hours = (System.currentTimeMillis() - c.lastSeenAt) / 3_600_000.0
                        val obsCount = demo.observations.count { it.caseId == c.id }
                        val srCount = demo.searches.count { it.caseId == c.id }
                        ResQPanel(onClick = { onOpenCase(c.id) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ResQColors.Secondary,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.PersonSearch, contentDescription = null, tint = ResQColors.Primary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                                        if (c.simulated) SimBadge("Demo")
                                    }
                                    Text(
                                        "Last seen ${c.lastPlace} · ${String.format("%.1f", hours)} h ago",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ResQColors.MutedForeground,
                                    )
                                    Text(
                                        "$obsCount reports · $srCount searches · ${c.status.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ResQColors.Primary,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open case", tint = ResQColors.MutedForeground)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private enum class SearchTab(val label: String) {
    INTEL("Flood & drift"),
    PLAN("Search priority"),
    EVIDENCE("Evidence"),
    TEAMS("Teams & history"),
}

private enum class SearchMapLayer(val label: String) {
    LKP("Last known"),
    PATHS("Drift paths"),
    SECTORS("Sectors"),
    FLOOD("Flood extent"),
    OBS("Witness reports"),
}

private val SECTOR_COLORS = listOf(
    ResQColors.SevCritical,
    ResQColors.SevHigh,
    ResQColors.SevMedium,
    ResQColors.Teal,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchCaseDetailScreen(
    caseId: String,
    demo: PersistedDemoState,
    onUpdateFlood: ((FloodConditions) -> FloodConditions) -> Unit,
    onUpdateDrift: ((DriftParams) -> DriftParams) -> Unit,
    onUpdateWeights: ((PriorityWeights) -> PriorityWeights) -> Unit,
    onResetWeights: () -> Unit,
    onAddObservation: (String, Double, Double, String, Long, Double) -> Unit,
    onAddSearch: (String, String, String?, Outcome, Double, String) -> Unit,
    onToggleTeam: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val c = demo.cases.find { it.id == caseId }
    if (c == null) {
        Column(modifier = Modifier.padding(16.dp)) {
            ResQPanel { Text("Case not found.") }
        }
        return
    }

    val elapsed = ((System.currentTimeMillis() - c.lastSeenAt) / 3_600_000.0).coerceAtLeast(0.5)
    var tab by remember { mutableStateOf(SearchTab.INTEL) }
    var timeH by remember(caseId) { mutableFloatStateOf(elapsed.toFloat()) }
    var playing by remember { mutableStateOf(false) }
    var layers by remember {
        mutableStateOf(listOf(SearchMapLayer.LKP, SearchMapLayer.PATHS, SearchMapLayer.SECTORS, SearchMapLayer.FLOOD, SearchMapLayer.OBS))
    }
    var pickedObsPt by remember { mutableStateOf<LatLngPoint?>(null) }
    var focusedSectorId by remember { mutableStateOf<String?>(null) }

    val maxSliderT = max(elapsed + 12.0, 6.0).toFloat()
    LaunchedEffect(playing, elapsed) {
        while (playing) {
            delay(350)
            timeH = if (timeH >= maxSliderT) 0.5f else (timeH + 0.5f).coerceAtMost(maxSliderT)
        }
    }

    val obs = remember(demo.observations, caseId) { demo.observations.filter { it.caseId == caseId } }
    val recs = remember(demo.searches, caseId) { demo.searches.filter { it.caseId == caseId } }
    val sectors = remember(c, demo.flood, demo.drift, elapsed) {
        DriftEngine.simulateDrift(c, demo.flood, demo.drift, elapsed)
    }
    val ranked = remember(sectors, c, demo.flood, demo.drift, elapsed, obs, recs, demo.teams, demo.weights) {
        PriorityEngine.rankSectors(
            sectors = sectors,
            origin = LatLngPoint(c.lastLat, c.lastLng),
            flowBearing = demo.flood.flowBearing,
            spread = DriftEngine.effectiveSpread(demo.drift, elapsed),
            hours = elapsed,
            now = System.currentTimeMillis(),
            observations = obs,
            searches = recs,
            teams = demo.teams,
            weights = demo.weights,
        )
    }
    val playSectors = remember(c, demo.flood, demo.drift, timeH) {
        DriftEngine.simulateDrift(c, demo.flood, demo.drift, timeH.toDouble())
    }
    val paths = remember(c, demo.flood, demo.drift, timeH) {
        DriftEngine.driftPaths(c, demo.flood, demo.drift, timeH.toDouble())
    }
    val canManage = Roles.canPlanSearch(demo.user.role)
    val range = DriftEngine.distanceRangeKm(demo.flood, demo.drift, elapsed)
    val freshH = (System.currentTimeMillis() - demo.flood.observedAt) / 3_600_000.0

    val shapes = buildList {
        if (SearchMapLayer.FLOOD in layers) {
            add(
                MapShape.Circle(
                    id = "flood",
                    center = LatLngPoint(c.lastLat, c.lastLng),
                    radiusMeters = sqrt(demo.flood.extentKm2 / PI) * 1000.0,
                    color = ResQColors.Primary,
                    fillOpacity = 0.08f,
                    label = "Flood extent ~${demo.flood.extentKm2} km² (simulated)",
                ),
            )
        }
        if (SearchMapLayer.SECTORS in layers) {
            playSectors.forEachIndexed { idx, s ->
                val rankIndex = ranked.indexOfFirst { it.sector.id == s.id }.takeIf { it >= 0 } ?: idx
                add(
                    MapShape.Polygon(
                        id = s.id,
                        points = s.polygon,
                        color = SECTOR_COLORS.getOrElse(rankIndex) { ResQColors.Primary },
                        fillOpacity = if (focusedSectorId == s.id) 0.45f else 0.22f,
                        onClick = { focusedSectorId = s.id },
                    ),
                )
            }
        }
        if (SearchMapLayer.PATHS in layers) {
            paths.forEachIndexed { idx, p ->
                add(
                    MapShape.Polyline(
                        id = "path_$idx",
                        points = p.points,
                        color = ResQColors.PrimaryDeep,
                        dashed = idx != 1,
                    ),
                )
            }
        }
    }

    val markers = buildList {
        if (SearchMapLayer.LKP in layers) {
            add(MapMarker("lkp", c.lastLat, c.lastLng, ResQColors.Emergency, sizeDp = 10f, label = "Last-known location"))
        }
        if (SearchMapLayer.OBS in layers) {
            obs.forEach { o ->
                add(
                    MapMarker(
                        id = o.id,
                        lat = o.lat,
                        lng = o.lng,
                        color = if (o.verified) ResQColors.Success else ResQColors.Warning,
                        sizeDp = 7f,
                        label = o.note,
                    ),
                )
            }
        }
        pickedObsPt?.let {
            add(MapMarker("pick_obs", it.lat, it.lng, ResQColors.Foreground, sizeDp = 7f, label = "New report location"))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            ResQPanel {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(c.name, style = MaterialTheme.typography.titleLarge)
                    if (c.simulated) SimBadge("Demo case")
                    Surface(shape = CircleShape, color = ResQColors.Secondary) {
                        Text(
                            c.status.label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = ResQColors.SecondaryForeground,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(c.description, style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = ResQColors.Muted) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(c.lastPlace, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("last known", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                        }
                    }
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = ResQColors.Muted) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                SimpleDateFormat("HH:mm", Locale.US).format(Date(c.lastSeenAt)),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("last seen", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = ResQColors.Emergency.copy(alpha = 0.1f),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${String.format("%.1f", elapsed)} h",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ResQColors.Emergency,
                            )
                            Text("elapsed", style = MaterialTheme.typography.labelSmall, color = ResQColors.Emergency)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ResQColors.Warning.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = ResQColors.Warning, modifier = Modifier.size(18.dp))
                    Text(
                        "Sectors and drift paths are simulated estimates for planning. They do not identify the person's location.",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            FilterChipGroup(
                options = SearchTab.entries.map { ChipOption(it, it.label) },
                selected = listOf(tab),
                onSelectionChange = { if (it.isNotEmpty()) tab = it.first() },
                scrollable = true,
            )

            Spacer(modifier = Modifier.height(10.dp))
            FilterChipGroup(
                options = SearchMapLayer.entries.map { ChipOption(it, it.label) },
                selected = layers,
                onSelectionChange = { layers = it },
                multiSelect = true,
                scrollable = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FloodMapCanvas(
                center = LatLngPoint(c.lastLat, c.lastLng),
                height = 260.dp,
                shapes = shapes,
                markers = markers,
                onPick = if (tab == SearchTab.EVIDENCE) { lat, lng -> pickedObsPt = LatLngPoint(lat, lng) } else null,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = ResQColors.Primary,
                    modifier = Modifier.size(38.dp),
                ) {
                    IconButton(onClick = { playing = !playing }) {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = Color.White,
                        )
                    }
                }
                Slider(
                    value = timeH,
                    onValueChange = { timeH = it },
                    valueRange = 0.5f..maxSliderT,
                    modifier = Modifier.weight(1f),
                )
                val suffix = when {
                    abs(timeH - elapsed) < 0.3 -> " (now)"
                    timeH > elapsed -> " (future)"
                    else -> ""
                }
                Text("t = ${String.format("%.1f", timeH)} h$suffix", style = MaterialTheme.typography.labelSmall)
            }

            when (tab) {
                SearchTab.INTEL -> {
                    SectionTitle("Flood conditions")
                    ResQPanel {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (demo.flood.simulated) SimBadge("Simulated input") else VerifiedBadge(true)
                            Text(
                                "${demo.flood.source} · ${timeAgo(demo.flood.observedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ResQColors.MutedForeground,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val freshLabel = when {
                            freshH < 3 -> "Fresh"
                            freshH < 8 -> "Ageing"
                            else -> "Stale"
                        }
                        Text("Freshness: $freshLabel", style = MaterialTheme.typography.labelSmall, color = ResQColors.Primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        NumSlider("Flow direction (° toward)", demo.flood.flowBearing, 0f, 359f, isInt = true, enabled = canManage) { v ->
                            onUpdateFlood { it.copy(flowBearing = v) }
                        }
                        NumSlider("Velocity min (m/s)", demo.flood.velocityMin, 0.1f, 4f, enabled = canManage) { v ->
                            onUpdateFlood { it.copy(velocityMin = min(v, it.velocityMax)) }
                        }
                        NumSlider("Velocity max (m/s)", demo.flood.velocityMax, 0.2f, 5f, enabled = canManage) { v ->
                            onUpdateFlood { it.copy(velocityMax = max(v, it.velocityMin)) }
                        }
                        NumSlider("Estimated depth (m)", demo.flood.depthM, 0.1f, 5f, enabled = canManage) { v ->
                            onUpdateFlood { it.copy(depthM = v) }
                        }
                        NumSlider("Flood extent (km²)", demo.flood.extentKm2, 1f, 200f, isInt = true, enabled = canManage) { v ->
                            onUpdateFlood { it.copy(extentKm2 = v) }
                        }
                        if (canManage) {
                            TextButton(onClick = { onUpdateFlood { it.copy(observedAt = System.currentTimeMillis()) } }) {
                                Text("Mark conditions re-checked now", color = ResQColors.Primary)
                            }
                        }
                    }

                    SectionTitle("Drift model assumptions")
                    ResQPanel {
                        NumSlider("Drift factor min (× surface speed)", demo.drift.driftFactorMin, 0.05f, 1f, enabled = canManage) { v ->
                            onUpdateDrift { it.copy(driftFactorMin = min(v, it.driftFactorMax)) }
                        }
                        NumSlider("Drift factor max", demo.drift.driftFactorMax, 0.1f, 1f, enabled = canManage) { v ->
                            onUpdateDrift { it.copy(driftFactorMax = max(v, it.driftFactorMin)) }
                        }
                        NumSlider("Lateral spread (°)", demo.drift.spreadDeg, 5f, 60f, isInt = true, enabled = canManage) { v ->
                            onUpdateDrift { it.copy(spreadDeg = v) }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = ResQColors.Muted, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Downstream range now: ${String.format("%.1f", range.first)}–${String.format("%.1f", range.second)} km\ndistance = velocity × drift factor × elapsed time, capped at ${demo.drift.maxKm.toInt()} km. Uncertainty widens by 0.3°/h.",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }

                SearchTab.PLAN -> {
                    SectionTitle("Ranked search zones")
                    Text(
                        "Priority score (0–100) ranks where to search next. It is not the chance of finding the person.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ResQColors.MutedForeground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ranked.forEachIndexed { idx, r ->
                            val isFocus = focusedSectorId == r.sector.id
                            ResQPanel(
                                border = BorderStroke(if (isFocus) 2.dp else 1.dp, if (isFocus) ResQColors.Primary else ResQColors.Border),
                                onClick = { focusedSectorId = if (isFocus) null else r.sector.id },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(SECTOR_COLORS.getOrElse(idx) { ResQColors.Primary }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Text(r.sector.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Text("${r.score}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${String.format("%.1f", r.sector.distKm.first)}–${String.format("%.1f", r.sector.distKm.second)} km from last-known point · ${(r.coverage * 100).roundToInt()}% searched",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ResQColors.MutedForeground,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                r.reasons.forEach { reason ->
                                    Text("• $reason", style = MaterialTheme.typography.bodySmall)
                                }
                                if (isFocus) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        r.factors.forEach { f ->
                                            Column {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("${f.label} · ${f.note}", style = MaterialTheme.typography.labelSmall)
                                                    Text("${(f.value * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                                MeterBar(
                                                    value = f.value,
                                                    tone = if (f.key == PriorityFactorKey.SEARCH_PENALTY) MeterTone.WARNING else MeterTone.PRIMARY,
                                                )
                                            }
                                        }
                                        Text(
                                            "Assumption: ${r.sector.assumptions}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ResQColors.MutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SectionTitle(
                        title = "Scoring weights",
                        trailing = {
                            if (canManage) {
                                TextButton(onClick = onResetWeights) {
                                    Text("Reset", color = ResQColors.Primary)
                                }
                            }
                        },
                    )
                    ResQPanel {
                        NumSlider("Model plausibility", demo.weights.plausibility, 0f, 5f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(plausibility = v) }
                        }
                        NumSlider("Evidence quality & recency", demo.weights.evidence, 0f, 5f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(evidence = v) }
                        }
                        NumSlider("Urgency", demo.weights.urgency, 0f, 5f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(urgency = v) }
                        }
                        NumSlider("Accessibility", demo.weights.accessibility, 0f, 5f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(accessibility = v) }
                        }
                        NumSlider("Penalty for prior searches", demo.weights.searchPenalty, 0f, 1f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(searchPenalty = v) }
                        }
                        NumSlider("Team availability", demo.weights.resources, 0f, 5f, enabled = canManage) { v ->
                            onUpdateWeights { it.copy(resources = v) }
                        }
                        Text(
                            "Each witness report is counted once (in the sector containing it), weighted by reliability, verification and a 12-hour recency decay.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ResQColors.MutedForeground,
                        )
                    }
                }

                SearchTab.EVIDENCE -> {
                    var note by remember { mutableStateOf("") }
                    var reliability by remember { mutableDoubleStateOf(0.5) }
                    var agoH by remember { mutableDoubleStateOf(0.0) }

                    SectionTitle("Add witness report")
                    ResQPanel {
                        Text(
                            text = if (pickedObsPt != null) {
                                "Location set: ${String.format("%.4f, %.4f", pickedObsPt!!.lat, pickedObsPt!!.lng)}"
                            } else {
                                "Tap the map above to set the location."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ResQColors.MutedForeground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("What was seen?") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        NumSlider("Source reliability", reliability, 0.1f, 1f, enabled = true) { reliability = it }
                        NumSlider("Seen how many hours ago", agoH, 0f, 24f, enabled = true) { agoH = it }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                val pt = pickedObsPt
                                if (pt == null) {
                                    onShowMessage("Tap the map to set where it was seen")
                                    return@Button
                                }
                                if (note.trim().length < 5) {
                                    onShowMessage("Describe what was seen")
                                    return@Button
                                }
                                onAddObservation(
                                    caseId,
                                    pt.lat,
                                    pt.lng,
                                    note.trim(),
                                    System.currentTimeMillis() - (agoH * 3_600_000.0).toLong(),
                                    reliability,
                                )
                                note = ""
                                pickedObsPt = null
                                onShowMessage("Witness report added — rankings recalculated")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Add report")
                        }
                    }

                    SectionTitle("Reports (${obs.size})")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        obs.forEach { o ->
                            ResQPanel {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    VerifiedBadge(o.verified)
                                    Text(
                                        "reliability ${(o.reliability * 100).roundToInt()}% · ${timeAgo(o.at)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ResQColors.MutedForeground,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(o.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                SearchTab.TEAMS -> {
                    val top = ranked.firstOrNull()
                    val recommended = remember(top, demo.teams) {
                        if (top != null) PriorityEngine.recommendTeams(top.sector, demo.teams).take(3) else emptyList()
                    }
                    val caseTasks = remember(demo.tasks, caseId) { demo.tasks.filter { it.caseId == caseId } }

                    if (top != null) {
                        SectionTitle("Recommended for ${top.sector.label}")
                        Text(
                            "Suggested teams only — these recommendations do not assign or notify a team.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ResQColors.MutedForeground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (recommended.isEmpty()) {
                            ResQPanel { Text("No teams available right now.", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground) }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recommended.forEach { rec ->
                                    ResQPanel {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(rec.team.name, style = MaterialTheme.typography.titleMedium)
                                            Text("fit ${rec.score}", style = MaterialTheme.typography.labelSmall, color = ResQColors.Primary)
                                        }
                                        Text(rec.why.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                                    }
                                }
                            }
                        }
                    }

                    SectionTitle("Search tasks")
                    if (caseTasks.isEmpty()) {
                        ResQPanel { Text("No search tasks yet.", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground) }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            caseTasks.forEach { tk ->
                                ResQPanel {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(tk.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(tk.status.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                    tk.assignee?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground) }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    MeterBar(tk.progress, tone = MeterTone.SUCCESS)
                                }
                            }
                        }
                    }

                    if (canManage && ranked.isNotEmpty()) {
                        var selectedSectorId by remember(ranked) { mutableStateOf(ranked.first().sector.id) }
                        var selectedOutcome by remember { mutableStateOf(Outcome.NOT_FOUND) }
                        var coverage by remember { mutableDoubleStateOf(0.6) }
                        var outcomeNote by remember { mutableStateOf("") }
                        var sectorExpanded by remember { mutableStateOf(false) }
                        var outcomeExpanded by remember { mutableStateOf(false) }

                        SectionTitle("Record search outcome")
                        ResQPanel {
                            ExposedDropdownMenuBox(
                                expanded = sectorExpanded,
                                onExpandedChange = { sectorExpanded = it },
                            ) {
                                OutlinedTextField(
                                    value = ranked.find { it.sector.id == selectedSectorId }?.sector?.label ?: selectedSectorId,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Sector") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectorExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(expanded = sectorExpanded, onDismissRequest = { sectorExpanded = false }) {
                                    ranked.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r.sector.label) },
                                            onClick = { selectedSectorId = r.sector.id; sectorExpanded = false },
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ExposedDropdownMenuBox(
                                expanded = outcomeExpanded,
                                onExpandedChange = { outcomeExpanded = it },
                            ) {
                                OutlinedTextField(
                                    value = selectedOutcome.label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Outcome") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = outcomeExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(expanded = outcomeExpanded, onDismissRequest = { outcomeExpanded = false }) {
                                    Outcome.entries.forEach { o ->
                                        DropdownMenuItem(
                                            text = { Text(o.label) },
                                            onClick = { selectedOutcome = o; outcomeExpanded = false },
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            NumSlider("Area covered", coverage, 0.1f, 1f, enabled = true) { coverage = it }
                            OutlinedTextField(
                                value = outcomeNote,
                                onValueChange = { outcomeNote = it },
                                label = { Text("Notes") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val assignedTeam = demo.teams.find { it.assignment == selectedSectorId }
                                    onAddSearch(caseId, selectedSectorId, assignedTeam?.id, selectedOutcome, coverage, outcomeNote.trim())
                                    outcomeNote = ""
                                    onShowMessage("Outcome saved — priorities recalculated")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Save outcome")
                            }
                        }
                    }

                    SectionTitle("Search history")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recs.forEach { s ->
                            val sLabel = ranked.find { it.sector.id == s.sectorId }?.sector?.label ?: s.sectorId
                            ResQPanel {
                                Text(
                                    "$sLabel · ${s.outcome.label} · ${(s.coverage * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text("${s.note} · ${timeAgo(s.at)}", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            }
                        }
                    }

                    SectionTitle("Team availability")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        demo.teams.forEach { t ->
                            ResQPanel {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${t.skills.joinToString(", ")} · ${t.equipment.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ResQColors.MutedForeground,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (t.available) ResQColors.Success.copy(alpha = 0.14f) else ResQColors.Muted,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(enabled = canManage) { onToggleTeam(t.id) },
                                    ) {
                                        Text(
                                            text = when {
                                                t.available -> "Available"
                                                t.assignment != null -> "Busy · ${t.assignment}"
                                                else -> "Unavailable"
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (t.available) ResQColors.Success else ResQColors.MutedForeground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NumSlider(
    label: String,
    value: Double,
    minVal: Float,
    maxVal: Float,
    isInt: Boolean = false,
    enabled: Boolean,
    onChange: (Double) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = if (isInt) "${value.roundToInt()}" else String.format(Locale.US, "%.2f", value),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value.toFloat().coerceIn(minVal, maxVal),
            onValueChange = { onChange(if (isInt) it.roundToInt().toDouble() else it.toDouble()) },
            valueRange = minVal..maxVal,
            enabled = enabled,
        )
    }
}
