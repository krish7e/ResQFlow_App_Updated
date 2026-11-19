package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MissingCaseStatus
import com.example.domain.PersistedDemoState
import com.example.domain.ReportStatus
import com.example.domain.RiskEngine
import com.example.domain.Role
import com.example.domain.SeedData
import com.example.domain.Severity
import com.example.domain.ShelterKind
import com.example.domain.TaskStatus
import com.example.domain.UpdateKind
import com.example.ui.components.ChipOption
import com.example.ui.components.FilterChipGroup
import com.example.ui.components.FloodMapCanvas
import com.example.ui.components.MapMarker
import com.example.ui.components.MapShape
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.components.SevBadge
import com.example.ui.components.SimBadge
import com.example.ui.components.StatCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.timeAgo
import com.example.ui.theme.ResQColors
import java.util.Calendar
import kotlin.math.sqrt

@Composable
fun HomeScreen(
    demo: PersistedDemoState,
    onOpenReport: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenOperations: () -> Unit,
    onOpenOperationDetail: (String) -> Unit,
    onOpenVolunteers: () -> Unit,
) {
    val context = LocalContext.current
    val activeReports = remember(demo.reports) {
        demo.reports
            .filter { it.status != ReportStatus.HANDOVER && it.status != ReportStatus.RESCUED }
            .sortedBy { if (it.severity == Severity.CRITICAL) 0 else 1 }
            .take(3)
    }
    val nextTasks = remember(demo.tasks) {
        demo.tasks.filter { it.status != TaskStatus.COMPLETED }.take(3)
    }
    val helped = remember(demo.reports) {
        demo.reports.filter { it.status == ReportStatus.RESCUED || it.status == ReportStatus.HANDOVER }.sumOf { it.people }
    }
    val sheltered = remember(demo.shelters) {
        demo.shelters.filter { it.kind == ShelterKind.SHELTER }.sumOf { it.occupancy }
    }
    val tasksDone = remember(demo.tasks) { demo.tasks.count { it.status == TaskStatus.COMPLETED } }
    val evac = remember(demo.updates) { demo.updates.firstOrNull { it.kind == UpdateKind.EVACUATION && it.verified } }
    val activeCaseCount = remember(demo.cases) { demo.cases.count { it.status == MissingCaseStatus.ACTIVE } }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning,"
        hour < 17 -> "Good afternoon,"
        else -> "Good evening,"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            Text(greeting, style = MaterialTheme.typography.bodyMedium, color = ResQColors.MutedForeground)
            Text(demo.user.name, style = MaterialTheme.typography.headlineMedium, color = ResQColors.Foreground)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(shape = CircleShape, color = ResQColors.Secondary) {
                Text(
                    text = demo.user.role.label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = ResQColors.SecondaryForeground,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Dual Hero Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ResQColors.EmergencyGradient)
                        .clickable(onClick = onOpenReport)
                        .testTag("home_send_sos_card")
                        .padding(16.dp),
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Send SOS",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Report an Emergency / Send SOS",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Rescue, medical help, missing person, urgent needs",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ResQColors.FeatureGradient)
                        .clickable(onClick = onOpenMap)
                        .testTag("home_crisis_map_card")
                        .padding(16.dp),
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = "Crisis Heat Map",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Crisis Heat Map",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${demo.reports.size} reports nearby",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            if (evac != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenUpdates),
                    shape = RoundedCornerShape(16.dp),
                    color = ResQColors.Emergency.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, ResQColors.Emergency.copy(alpha = 0.3f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Evacuation alert",
                            tint = ResQColors.Emergency,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(evac.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${evac.source} · ${timeAgo(evac.at)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ResQColors.MutedForeground,
                            )
                        }
                    }
                }
            }

            SectionTitle("Emergency services")
            val helplines = listOf(
                Triple("112", "Emergency", Icons.Filled.Phone),
                Triple("108", "Ambulance", Icons.Filled.LocalHospital),
                Triple("101", "Fire", Icons.Filled.LocalFireDepartment),
                Triple("1070", "Disaster", Icons.Filled.Waves),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                helplines.forEach { (num, label, icon) ->
                    ResQPanel(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("helpline_$num"),
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                        },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(icon, contentDescription = label, tint = ResQColors.Primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(num, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(label, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                        }
                    }
                }
            }

            if (demo.user.role != Role.CITIZEN && activeCaseCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                ResQPanel(onClick = onOpenSearch) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ResQColors.Secondary,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Waves, contentDescription = null, tint = ResQColors.Primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$activeCaseCount active missing-person searches", style = MaterialTheme.typography.titleMedium)
                            Text("Ranked search zones need review", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open search", tint = ResQColors.MutedForeground)
                    }
                }
            }

            SectionTitle(
                title = "Active reports",
                trailing = {
                    if (demo.user.role == Role.VOLUNTEER) {
                        TextButton(onClick = onOpenOperations) {
                            Text("See all", color = ResQColors.Primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeReports.forEach { report ->
                    ResQPanel(onClick = { onOpenOperationDetail(report.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SevBadge(report.severity)
                                    Text(report.place, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = report.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(timeAgo(report.createdAt), style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                        }
                    }
                }
            }

            if (demo.user.role != Role.CITIZEN) {
                SectionTitle(
                    title = "Your next tasks",
                    trailing = {
                        TextButton(onClick = onOpenVolunteers) {
                            Text("Tasks", color = ResQColors.Primary, style = MaterialTheme.typography.labelMedium)
                        }
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    nextTasks.forEach { task ->
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(task.status.label, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            }
                        }
                    }
                }
            }

            SectionTitle(
                title = "Community impact",
                trailing = { SimBadge("Demo data") },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCard(label = "People helped", value = "$helped")
                StatCard(label = "Sheltered", value = "$sheltered")
                StatCard(label = "Tasks done", value = "$tasksDone")
            }

            Spacer(modifier = Modifier.height(14.dp))
            Image(
                painter = painterResource(id = R.drawable.img_resq_hero),
                contentDescription = "Floodplain emergency response overview",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )

            SectionTitle("Stay safe")
            ResQPanel {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Never walk or drive through flood water — 15 cm can knock you down.", style = MaterialTheme.typography.bodySmall)
                    Text("• Switch off electricity at the mains if water enters your home.", style = MaterialTheme.typography.bodySmall)
                    Text("• Keep documents, medicines and a charged phone in a waterproof bag.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private enum class MapLayer(val label: String) {
    REPORTS("Reports"),
    FLOOD("Flood extent"),
    POPULATION("Population"),
    SHELTERS("Shelters"),
    TEAMS("Teams"),
}

private sealed class MapSelection {
    data class ReportSel(val id: String) : MapSelection()
    data class ShelterSel(val id: String) : MapSelection()
    data class TeamSel(val id: String) : MapSelection()
    data class ZoneSel(val id: String) : MapSelection()
}

@Composable
fun CrisisMapScreen(
    demo: PersistedDemoState,
    onOpenIncident: (String) -> Unit,
    onOpenShelters: () -> Unit,
    onOpenRisk: () -> Unit,
) {
    var selectedSev by remember { mutableStateOf(listOf(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW)) }
    var selectedLayers by remember { mutableStateOf(listOf(MapLayer.REPORTS, MapLayer.FLOOD, MapLayer.SHELTERS)) }
    var selection by remember { mutableStateOf<MapSelection?>(null) }

    val visibleReports = remember(demo.reports, selectedSev) {
        demo.reports.filter { it.severity in selectedSev }
    }

    val markers = remember(visibleReports, selectedLayers, demo.shelters, demo.teams) {
        buildList {
            if (MapLayer.REPORTS in selectedLayers) {
                visibleReports.forEach { r ->
                    add(
                        MapMarker(
                            id = r.id,
                            lat = r.lat,
                            lng = r.lng,
                            color = ResQColors.forSeverity(r.severity),
                            sizeDp = 9f,
                            label = "${r.id} · ${r.category.label}",
                            onClick = { selection = MapSelection.ReportSel(r.id) },
                        ),
                    )
                }
            }
            if (MapLayer.SHELTERS in selectedLayers) {
                demo.shelters.forEach { s ->
                    add(
                        MapMarker(
                            id = s.id,
                            lat = s.lat,
                            lng = s.lng,
                            color = if (s.kind == ShelterKind.MEDICAL) ResQColors.Success else ResQColors.PrimaryDeep,
                            sizeDp = 7f,
                            label = s.name,
                            onClick = { selection = MapSelection.ShelterSel(s.id) },
                        ),
                    )
                }
            }
            if (MapLayer.TEAMS in selectedLayers) {
                demo.teams.forEach { t ->
                    add(
                        MapMarker(
                            id = t.id,
                            lat = t.lat,
                            lng = t.lng,
                            color = if (t.available) ResQColors.Teal else ResQColors.SevUnknown,
                            sizeDp = 6f,
                            label = t.name,
                            onClick = { selection = MapSelection.TeamSel(t.id) },
                        ),
                    )
                }
            }
        }
    }

    val shapes = remember(selectedLayers, demo.zones) {
        buildList {
            if (MapLayer.FLOOD in selectedLayers) {
                demo.zones.forEach { z ->
                    add(
                        MapShape.Circle(
                            id = z.id,
                            center = com.example.domain.LatLngPoint(z.lat, z.lng),
                            radiusMeters = z.radiusM,
                            color = ResQColors.Primary,
                            fillOpacity = (z.depthM / 4.0).coerceAtMost(0.5).toFloat(),
                            label = "${z.name}: ~${z.depthM} m depth (simulated)",
                            onClick = { selection = MapSelection.ZoneSel(z.id) },
                        ),
                    )
                }
            }
            if (MapLayer.POPULATION in selectedLayers) {
                demo.zones.forEach { z ->
                    add(
                        MapShape.Circle(
                            id = "${z.id}_pop",
                            center = com.example.domain.LatLngPoint(z.lat, z.lng),
                            radiusMeters = sqrt(z.population.toDouble()) * 6.0,
                            color = ResQColors.forSeverity(RiskEngine.riskLevel(z)),
                            fillOpacity = 0.25f,
                            dashed = true,
                            label = "${z.name}: ~${z.population} people (est.)",
                            onClick = { selection = MapSelection.ZoneSel(z.id) },
                        ),
                    )
                }
            }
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
            FilterChipGroup(
                options = listOf(
                    ChipOption(Severity.CRITICAL, "Critical"),
                    ChipOption(Severity.HIGH, "High"),
                    ChipOption(Severity.MEDIUM, "Medium"),
                    ChipOption(Severity.LOW, "Low"),
                ),
                selected = selectedSev,
                onSelectionChange = { selectedSev = it },
                multiSelect = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FilterChipGroup(
                options = MapLayer.entries.map { ChipOption(it, it.label) },
                selected = selectedLayers,
                onSelectionChange = { selectedLayers = it },
                multiSelect = true,
                scrollable = true,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FloodMapCanvas(
                center = SeedData.CENTER,
                height = 360.dp,
                markers = markers,
                shapes = shapes,
                overlayBadge = {
                    SimBadge("Flood layer: ${demo.flood.source.substringBefore(" (")}")
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Showing ${visibleReports.size} of ${demo.reports.size} reports. Tap a marker or area for details.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )

            when (val sel = selection) {
                is MapSelection.ReportSel -> {
                    val r = demo.reports.find { it.id == sel.id }
                    if (r != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SevBadge(r.severity)
                                    VerifiedBadge(r.verified)
                                }
                                IconButton(onClick = { selection = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close")
                                }
                            }
                            Text(r.place, style = MaterialTheme.typography.titleMedium)
                            Text(r.description, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${r.people} people · ${timeAgo(r.createdAt)} · ${r.status.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ResQColors.MutedForeground,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onOpenIncident(r.id) },
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Open incident")
                            }
                        }
                    }
                }
                is MapSelection.ShelterSel -> {
                    val sh = demo.shelters.find { it.id == sel.id }
                    if (sh != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(sh.name, style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { selection = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close")
                                }
                            }
                            Text("${sh.capacity - sh.occupancy} spaces free of ${sh.capacity}", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = onOpenShelters) {
                                Text("Shelter directory →", color = ResQColors.Primary)
                            }
                        }
                    }
                }
                is MapSelection.TeamSel -> {
                    val t = demo.teams.find { it.id == sel.id }
                    if (t != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(t.name, style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { selection = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close")
                                }
                            }
                            Text(if (t.available) "Available" else "Busy · ${t.assignment ?: ""}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${t.skills.joinToString(", ")} · ${t.equipment.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ResQColors.MutedForeground,
                            )
                        }
                    }
                }
                is MapSelection.ZoneSel -> {
                    val z = demo.zones.find { it.id == sel.id }
                    if (z != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(z.name, style = MaterialTheme.typography.titleMedium)
                                    SevBadge(RiskEngine.riskLevel(z))
                                }
                                IconButton(onClick = { selection = null }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close")
                                }
                            }
                            Text("~${z.depthM} m depth · ~${z.population} people (est.)", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = onOpenRisk) {
                                Text("Risk factors →", color = ResQColors.Primary)
                            }
                        }
                    }
                }
                null -> Unit
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
