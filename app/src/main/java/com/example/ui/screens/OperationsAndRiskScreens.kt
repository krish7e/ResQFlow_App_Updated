package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.LatLngPoint
import com.example.domain.PersistedDemoState
import com.example.domain.ReportStatus
import com.example.domain.RiskEngine
import com.example.domain.SeedData
import com.example.domain.Severity
import com.example.domain.ShelterKind
import com.example.ui.components.ChipOption
import com.example.ui.components.FilterChipGroup
import com.example.ui.components.FloodMapCanvas
import com.example.ui.components.MapMarker
import com.example.ui.components.MapShape
import com.example.ui.components.MeterBar
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.components.SevBadge
import com.example.ui.components.SimBadge
import com.example.ui.components.StatCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.timeAgo
import com.example.ui.theme.ResQColors
import kotlin.math.min
import kotlin.math.roundToInt

private enum class OpsGroup(val label: String) {
    OPEN("Needs action"),
    ACTIVE("In progress"),
    DONE("Resolved"),
}

private enum class OpsViewMode(val label: String) {
    LIST("List"),
    MAP("Map"),
}

@Composable
fun OperationsListScreen(
    demo: PersistedDemoState,
    onOpenIncident: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var sevFilter by remember { mutableStateOf<List<Severity>>(emptyList()) }
    var statusFilter by remember { mutableStateOf(listOf(OpsGroup.OPEN, OpsGroup.ACTIVE)) }
    var viewMode by remember { mutableStateOf(OpsViewMode.LIST) }

    fun groupOf(status: ReportStatus): OpsGroup = when (status) {
        ReportStatus.REPORTED, ReportStatus.VERIFIED -> OpsGroup.OPEN
        ReportStatus.ASSIGNED, ReportStatus.EN_ROUTE -> OpsGroup.ACTIVE
        ReportStatus.RESCUED, ReportStatus.HANDOVER -> OpsGroup.DONE
    }

    val severityOrder = listOf(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW, Severity.UNKNOWN)
    val filtered = remember(demo.reports, query, sevFilter, statusFilter) {
        demo.reports
            .filter { r ->
                (sevFilter.isEmpty() || r.severity in sevFilter) &&
                    groupOf(r.status) in statusFilter &&
                    (query.isBlank() || "${r.id} ${r.place} ${r.description} ${r.category.label}".contains(query, ignoreCase = true))
            }
            .sortedBy { severityOrder.indexOf(it.severity) }
    }
    val availableTeams = demo.teams.count { it.available }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search incidents, places, IDs…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            FilterChipGroup(
                options = OpsGroup.entries.map { ChipOption(it, it.label) },
                selected = statusFilter,
                onSelectionChange = { statusFilter = it },
                multiSelect = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FilterChipGroup(
                options = listOf(
                    ChipOption(Severity.CRITICAL, "Critical"),
                    ChipOption(Severity.HIGH, "High"),
                    ChipOption(Severity.MEDIUM, "Medium"),
                    ChipOption(Severity.LOW, "Low"),
                ),
                selected = sevFilter,
                onSelectionChange = { sevFilter = it },
                multiSelect = true,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${filtered.size} incidents · $availableTeams teams available",
                    style = MaterialTheme.typography.bodySmall,
                    color = ResQColors.MutedForeground,
                )
                Box(modifier = Modifier.widthIn(max = 150.dp)) {
                    FilterChipGroup(
                        options = OpsViewMode.entries.map { ChipOption(it, it.label) },
                        selected = listOf(viewMode),
                        onSelectionChange = { if (it.isNotEmpty()) viewMode = it.first() },
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (viewMode == OpsViewMode.MAP) {
                FloodMapCanvas(
                    center = SeedData.CENTER,
                    height = 380.dp,
                    markers = filtered.map { r ->
                        MapMarker(
                            id = r.id,
                            lat = r.lat,
                            lng = r.lng,
                            color = ResQColors.forSeverity(r.severity),
                            label = r.id,
                            onClick = { onOpenIncident(r.id) },
                        )
                    },
                )
            } else {
                if (filtered.isEmpty()) {
                    ResQPanel {
                        Text("No incidents match these filters.", style = MaterialTheme.typography.bodyMedium, color = ResQColors.MutedForeground)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.forEach { r ->
                            val teamName = demo.teams.find { it.id == r.teamId }?.name
                            ResQPanel(onClick = { onOpenIncident(r.id) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SevBadge(r.severity)
                                    VerifiedBadge(r.verified)
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(timeAgo(r.createdAt), style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("${r.id} · ${r.place}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    r.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ResQColors.MutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append(r.status.label)
                                        if (teamName != null) append(" · $teamName")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ResQColors.Primary,
                                )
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
fun OperationDetailScreen(
    reportId: String,
    demo: PersistedDemoState,
) {
    val report = demo.reports.find { it.id == reportId }
    if (report == null) {
        Column(modifier = Modifier.padding(16.dp)) {
            ResQPanel { Text("Incident not found.") }
        }
        return
    }
    val team = demo.teams.find { it.id == report.teamId }
    val statusIdx = ReportStatus.FLOW.indexOf(report.status)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            ResQPanel {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SevBadge(report.severity)
                    VerifiedBadge(report.verified)
                    if (report.simulated) SimBadge("Demo report")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("${report.id} · ${report.place}", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(report.description, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "${report.people}" to "people",
                        report.category.label to "category",
                        timeAgo(report.createdAt) to "reported",
                    ).forEach { (v, l) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = ResQColors.Muted,
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(v, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(l, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            }
                        }
                    }
                }
                if (report.image != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AsyncImage(
                        model = report.image,
                        contentDescription = "Reported evidence",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val reporterText = when {
                    report.anonymous -> "Anonymous"
                    report.id in demo.myReportIds -> "${report.contactName ?: "—"} · ${report.contactPhone ?: "—"}"
                    else -> "Contact details private"
                }
                Text("Reporter: $reporterText", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
            }

            Spacer(modifier = Modifier.height(12.dp))
            FloodMapCanvas(
                center = LatLngPoint(report.lat, report.lng),
                height = 200.dp,
                initialZoom = 14f,
                markers = listOf(
                    MapMarker(report.id, report.lat, report.lng, ResQColors.forSeverity(report.severity), sizeDp = 10f),
                ) + demo.teams.map { t ->
                    MapMarker(
                        id = t.id,
                        lat = t.lat,
                        lng = t.lng,
                        color = if (t.available) ResQColors.Teal else ResQColors.SevUnknown,
                        sizeDp = 6f,
                        label = t.name,
                    )
                },
            )

            SectionTitle("Rescue workflow")
            ResQPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ReportStatus.FLOW.forEachIndexed { idx, step ->
                        val done = idx <= statusIdx
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (done) ResQColors.Primary else ResQColors.Muted),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (done) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = step.label,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                textAlign = TextAlign.Center,
                                color = if (done) ResQColors.Foreground else ResQColors.MutedForeground,
                            )
                        }
                    }
                }
            }

            SectionTitle("Assigned team")
            ResQPanel {
                if (team != null) {
                    Text("${team.name} · ${team.members} members", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(team.skills.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                } else {
                    Text("Not yet assigned.", style = MaterialTheme.typography.bodyMedium, color = ResQColors.MutedForeground)
                }
            }

            SectionTitle("Equipment & resources")
            Text(
                text = report.equipment.ifEmpty { listOf("None selected") }.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                color = ResQColors.MutedForeground,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private enum class RiskLayer(val label: String) {
    RISK("Risk level"),
    POPULATION("Population"),
    DEPTH("Flood depth"),
    DAMAGE("Damage"),
    ACCESS("Accessibility"),
}

@Composable
fun RiskGridScreen(demo: PersistedDemoState) {
    var layer by remember { mutableStateOf(RiskLayer.RISK) }
    var selectedZoneId by remember(demo.zones) { mutableStateOf(demo.zones.firstOrNull()?.id) }
    val selectedZone = demo.zones.find { it.id == selectedZoneId }

    val shapes = remember(demo.zones, layer) {
        demo.zones.map { z ->
            val factorVal = when (layer) {
                RiskLayer.RISK -> RiskEngine.riskScore(z).score / 100.0
                RiskLayer.POPULATION -> z.population / 20000.0
                RiskLayer.DEPTH -> z.depthM / 2.5
                RiskLayer.DAMAGE -> z.damageReports / 30.0
                RiskLayer.ACCESS -> 1.0 - z.accessibility
            }
            MapShape.Circle(
                id = z.id,
                center = LatLngPoint(z.lat, z.lng),
                radiusMeters = z.radiusM,
                color = if (layer == RiskLayer.RISK) ResQColors.forSeverity(RiskEngine.riskLevel(z)) else ResQColors.Primary,
                fillOpacity = if (layer == RiskLayer.RISK) 0.35f else (0.1 + min(0.6, factorVal * 0.6)).toFloat(),
                label = z.name,
                onClick = { selectedZoneId = z.id },
            )
        }
    }

    val affectedPop = remember(demo.zones) {
        demo.zones
            .filter { val lv = RiskEngine.riskLevel(it); lv == Severity.CRITICAL || lv == Severity.HIGH }
            .sumOf { it.population }
    }
    val openSos = remember(demo.reports) { demo.reports.count { it.status == ReportStatus.REPORTED } }
    val shelterFree = remember(demo.shelters) {
        demo.shelters.filter { it.kind == ShelterKind.SHELTER }.sumOf { (it.capacity - it.occupancy).coerceAtLeast(0) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            SimBadge("Estimates · demo data")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCard("People in high-risk areas", "~${String.format("%.1f", affectedPop / 1000.0)}k", sub = "estimate")
                StatCard("Open SOS", "$openSos")
                StatCard("Shelter spaces", "$shelterFree")
            }
            Spacer(modifier = Modifier.height(12.dp))
            FilterChipGroup(
                options = RiskLayer.entries.map { ChipOption(it, it.label) },
                selected = listOf(layer),
                onSelectionChange = { if (it.isNotEmpty()) layer = it.first() },
                scrollable = true,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FloodMapCanvas(
                center = SeedData.CENTER,
                height = 260.dp,
                initialZoom = 12f,
                shapes = shapes,
            )

            SectionTitle("Areas")
            val sortedZones = remember(demo.zones) {
                demo.zones.sortedByDescending { RiskEngine.riskScore(it).score }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedZones.forEach { z ->
                    val isSel = z.id == selectedZoneId
                    val lvl = RiskEngine.riskLevel(z)
                    val score = RiskEngine.riskScore(z).score
                    ResQPanel(
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) ResQColors.Primary else ResQColors.Border,
                        ),
                        onClick = { selectedZoneId = z.id },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(z.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            SevBadge(lvl)
                            Text("$score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (selectedZone != null) {
                val lvl = RiskEngine.riskLevel(selectedZone)
                val result = RiskEngine.riskScore(selectedZone)
                SectionTitle("Why ${selectedZone.name} is ${lvl.label.lowercase()}")
                ResQPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        result.factors.forEach { f ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${f.label} (weight ${f.weight})", style = MaterialTheme.typography.bodySmall)
                                    Text("${(f.value * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                MeterBar(f.value)
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Depth: ~${selectedZone.depthM} m", style = MaterialTheme.typography.bodySmall)
                                Text("Damage reports: ${selectedZone.damageReports}", style = MaterialTheme.typography.bodySmall)
                                Text("Field observation: ${if (selectedZone.verifiedObs) "Verified" else "Not verified"}", style = MaterialTheme.typography.bodySmall)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Population: ~${selectedZone.population}", style = MaterialTheme.typography.bodySmall)
                                Text("Confidence: ${(selectedZone.confidence * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                                Text("Updated: ${timeAgo(selectedZone.updatedAt)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            "Source: simulated scenario. Population and depth are modelled estimates, not census or gauge readings. Confidence below 30% is shown as “unknown”.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ResQColors.MutedForeground,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
