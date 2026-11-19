package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.DispatchStatus
import com.example.domain.PersistedDemoState
import com.example.domain.Role
import com.example.domain.Roles
import com.example.domain.SeedData
import com.example.domain.ShelterKind
import com.example.domain.TaskKind
import com.example.domain.TaskStatus
import com.example.domain.UpdateKind
import com.example.ui.components.ChipOption
import com.example.ui.components.FilterChipGroup
import com.example.ui.components.FloodMapCanvas
import com.example.ui.components.MapMarker
import com.example.ui.components.MeterBar
import com.example.ui.components.MeterTone
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.components.SimBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.timeAgo
import com.example.ui.theme.ResQColors
import kotlin.math.max

private enum class VolTab(val label: String) {
    TASKS("Tasks"),
    ORGS("Organisations"),
}

@Composable
fun VolunteersScreen(
    demo: PersistedDemoState,
    onAcceptTask: (String) -> Unit,
    onProgressTask: (String) -> Unit,
    onAddOrg: (String, String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var tab by remember { mutableStateOf(VolTab.TASKS) }
    var statusFilter by remember { mutableStateOf(listOf(TaskStatus.OPEN, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS)) }
    var orgName by remember { mutableStateOf("") }
    var orgArea by remember { mutableStateOf("") }
    var orgFocus by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            FilterChipGroup(
                options = VolTab.entries.map { ChipOption(it, it.label) },
                selected = listOf(tab),
                onSelectionChange = { if (it.isNotEmpty()) tab = it.first() },
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (tab == VolTab.TASKS) {
                FilterChipGroup(
                    options = TaskStatus.entries.map { ChipOption(it, it.label) },
                    selected = statusFilter,
                    onSelectionChange = { statusFilter = it },
                    multiSelect = true,
                    scrollable = true,
                )
                Spacer(modifier = Modifier.height(10.dp))
                val filtered = demo.tasks.filter { it.status in statusFilter }
                if (filtered.isEmpty()) {
                    ResQPanel { Text("No tasks in this view.", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground) }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filtered.forEach { t ->
                            ResQPanel {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(t.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Surface(shape = CircleShape, color = ResQColors.Secondary) {
                                        Text(
                                            t.kind.label,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ResQColors.SecondaryForeground,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = buildString {
                                        append(t.location)
                                        if (t.needs.isNotEmpty()) append(" · needs ${t.needs.joinToString(", ")}")
                                        if (t.assignee != null) append(" · ${t.assignee}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ResQColors.MutedForeground,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MeterBar(t.progress, tone = MeterTone.SUCCESS)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (t.status == TaskStatus.OPEN && demo.user.role != Role.CITIZEN) {
                                        Button(
                                            onClick = {
                                                onAcceptTask(t.id)
                                                onShowMessage("Task accepted")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text("Accept task")
                                        }
                                    }
                                    if (t.status == TaskStatus.ASSIGNED) {
                                        Button(
                                            onClick = { onProgressTask(t.id) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ResQColors.Secondary,
                                                contentColor = ResQColors.SecondaryForeground,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text("Start")
                                        }
                                    }
                                    if (t.status == TaskStatus.IN_PROGRESS) {
                                        Button(
                                            onClick = {
                                                onProgressTask(t.id)
                                                onShowMessage("Task completed")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ResQColors.Success,
                                                contentColor = Color.White,
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text("Mark complete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    demo.orgs.forEach { o ->
                        ResQPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(o.name, style = MaterialTheme.typography.titleMedium)
                                VerifiedBadge(o.verified)
                            }
                            Text("${o.focus} · ${o.area}", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                        }
                    }
                }
                SectionTitle("Register an organisation")
                ResQPanel {
                    OutlinedTextField(
                        value = orgName,
                        onValueChange = { orgName = it },
                        label = { Text("Organisation name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = orgArea,
                        onValueChange = { orgArea = it },
                        label = { Text("Operating area") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = orgFocus,
                        onValueChange = { orgFocus = it },
                        label = { Text("Focus (e.g. food, rescue)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (orgName.isBlank() || orgArea.isBlank()) {
                                onShowMessage("Name and area required")
                                return@Button
                            }
                            onAddOrg(orgName.trim(), orgArea.trim(), orgFocus.trim())
                            orgName = ""
                            orgArea = ""
                            orgFocus = ""
                            onShowMessage("Submitted — pending verification")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Submit for verification")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourcesScreen(
    demo: PersistedDemoState,
    onRestock: (String, Int) -> Unit,
    onDispatch: (String, Int, String, String) -> String?,
    onAdvanceDispatch: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val canManage = Roles.canManageResources(demo.user.role)
    val lowItems = remember(demo.inventory) { demo.inventory.filter { it.qty < it.min } }

    var selectedItemId by remember(demo.inventory) { mutableStateOf(demo.inventory.firstOrNull()?.id.orEmpty()) }
    var itemMenuExpanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("10") }
    var destination by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            if (lowItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ResQColors.Emergency.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = ResQColors.Emergency)
                        Text(
                            "${lowItems.size} items below minimum: ${lowItems.joinToString(", ") { it.name }}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            SectionTitle("Inventory")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                demo.inventory.forEach { item ->
                    val isLow = item.qty < item.min
                    ResQPanel {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.qty} ${item.unit}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLow) ResQColors.Emergency else ResQColors.Foreground,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        MeterBar(
                            value = item.qty / (item.min * 2.0),
                            tone = if (isLow) MeterTone.EMERGENCY else MeterTone.SUCCESS,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Min ${item.min}", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            if (canManage) {
                                TextButton(
                                    onClick = {
                                        onRestock(item.id, item.min)
                                        onShowMessage("Restocked +${item.min} ${item.unit}")
                                    },
                                ) {
                                    Text("Restock +${item.min}", color = ResQColors.Primary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (canManage) {
                SectionTitle("New dispatch")
                ResQPanel {
                    val selItem = demo.inventory.find { it.id == selectedItemId }
                    ExposedDropdownMenuBox(
                        expanded = itemMenuExpanded,
                        onExpandedChange = { itemMenuExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selItem?.let { "${it.name} (${it.qty} ${it.unit})" }.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Item") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(expanded = itemMenuExpanded, onDismissRequest = { itemMenuExpanded = false }) {
                            demo.inventory.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.name} (${item.qty} ${item.unit})") },
                                    onClick = { selectedItemId = item.id; itemMenuExpanded = false },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter(Char::isDigit) },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text("Destination") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = vehicle,
                        onValueChange = { vehicle = it },
                        label = { Text("Vehicle / boat ID") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (destination.isBlank() || vehicle.isBlank()) {
                                onShowMessage("Destination and vehicle required")
                                return@Button
                            }
                            val qty = qtyText.toIntOrNull() ?: 0
                            val err = onDispatch(selectedItemId, qty, destination.trim(), vehicle.trim())
                            if (err != null) {
                                onShowMessage(err)
                            } else {
                                destination = ""
                                vehicle = ""
                                onShowMessage("Dispatch created, stock reduced")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Create dispatch")
                    }
                }
            }

            SectionTitle("Dispatches")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val steps = listOf(DispatchStatus.PACKED, DispatchStatus.IN_TRANSIT, DispatchStatus.DELIVERED)
                demo.dispatches.forEach { d ->
                    val item = demo.inventory.find { it.id == d.itemId }
                    val idx = steps.indexOf(d.status)
                    ResQPanel {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${d.qty} ${item?.unit.orEmpty()} ${item?.name.orEmpty()}", style = MaterialTheme.typography.titleMedium)
                            Text(timeAgo(d.createdAt), style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                        }
                        Text("→ ${d.destination} · ${d.vehicle}", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            steps.forEachIndexed { sIdx, _ ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp),
                                    shape = CircleShape,
                                    color = if (sIdx <= idx) ResQColors.Primary else ResQColors.Muted,
                                ) {}
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(d.status.label, style = MaterialTheme.typography.labelSmall)
                            if (canManage && d.status != DispatchStatus.DELIVERED) {
                                TextButton(onClick = { onAdvanceDispatch(d.id) }) {
                                    Text(
                                        text = if (d.status == DispatchStatus.PACKED) "Mark in transit" else "Mark delivered",
                                        color = ResQColors.Primary,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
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
fun SheltersScreen(
    demo: PersistedDemoState,
    onUpdateShelter: (String, Int) -> Unit,
    onRequestSupplies: (String, TaskKind, String, List<String>) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var kinds by remember { mutableStateOf(listOf(ShelterKind.SHELTER, ShelterKind.MEDICAL)) }
    var onlyFree by remember { mutableStateOf(false) }
    val canManage = Roles.canManageResources(demo.user.role)

    val filtered = remember(demo.shelters, query, kinds, onlyFree) {
        demo.shelters.filter { s ->
            s.kind in kinds &&
                (query.isBlank() || "${s.name} ${s.facilities.joinToString(" ")} ${s.services.joinToString(" ")}".contains(query, ignoreCase = true)) &&
                (!onlyFree || s.occupancy < s.capacity)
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search shelters, facilities, services…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    FilterChipGroup(
                        options = listOf(
                            ChipOption(ShelterKind.SHELTER, "Shelters"),
                            ChipOption(ShelterKind.MEDICAL, "Medical camps"),
                        ),
                        selected = kinds,
                        onSelectionChange = { kinds = it },
                        multiSelect = true,
                    )
                }
                FilterChipGroup(
                    options = listOf(ChipOption("free", "Has space")),
                    selected = if (onlyFree) listOf("free") else emptyList(),
                    onSelectionChange = { onlyFree = "free" in it },
                    multiSelect = true,
                    modifier = Modifier.widthIn(max = 120.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FloodMapCanvas(
                center = SeedData.CENTER,
                height = 200.dp,
                initialZoom = 12f,
                markers = filtered.map { s ->
                    MapMarker(
                        id = s.id,
                        lat = s.lat,
                        lng = s.lng,
                        color = if (s.kind == ShelterKind.MEDICAL) ResQColors.Success else ResQColors.Primary,
                        label = "${s.name}: ${s.capacity - s.occupancy} free",
                    )
                },
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                ResQPanel { Text("No matches.", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground) }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filtered.forEach { s ->
                        val stale = System.currentTimeMillis() - s.updatedAt > 6 * 3_600_000L
                        val pct = s.occupancy.toDouble() / s.capacity.coerceAtLeast(1)
                        val free = max(0, s.capacity - s.occupancy)
                        ResQPanel {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.name, style = MaterialTheme.typography.titleMedium)
                                Text(s.kind.label, style = MaterialTheme.typography.labelSmall, color = ResQColors.Primary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${s.occupancy}/${s.capacity} occupied", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "$free free",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pct >= 1.0) ResQColors.Emergency else ResQColors.Success,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MeterBar(
                                value = pct,
                                tone = when {
                                    pct >= 1.0 -> MeterTone.EMERGENCY
                                    pct > 0.85 -> MeterTone.WARNING
                                    else -> MeterTone.SUCCESS
                                },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val details = buildString {
                                append((s.facilities + s.services).joinToString(" · "))
                                if (s.accessible) append(" · wheelchair accessible")
                                if (s.medicalUrgent != null) append(" · ${s.medicalUrgent} urgent patients")
                            }
                            if (details.isNotBlank()) {
                                Text(details, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            }
                            if (stale) {
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = ResQColors.Warning, modifier = Modifier.size(14.dp))
                                    Text(
                                        "Updated ${timeAgo(s.updatedAt)} — availability may be outdated",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ResQColors.Warning,
                                    )
                                }
                            } else {
                                Text("Updated ${timeAgo(s.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${s.lat},${s.lng}")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ResQColors.Secondary,
                                        contentColor = ResQColors.SecondaryForeground,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                    Text("Route")
                                }
                                if (canManage) {
                                    OutlinedButton(onClick = { onUpdateShelter(s.id, max(0, s.occupancy - 10)) }) { Text("−10") }
                                    OutlinedButton(onClick = { onUpdateShelter(s.id, s.occupancy + 10) }) { Text("+10") }
                                    OutlinedButton(
                                        onClick = {
                                            onRequestSupplies("Supplies needed at ${s.name}", TaskKind.RELIEF, s.name, listOf("logistics"))
                                            onShowMessage("Supply request posted to tasks")
                                        },
                                    ) {
                                        Text("Request supplies")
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
fun UpdatesScreen(demo: PersistedDemoState) {
    var kindFilter by remember { mutableStateOf(listOf(UpdateKind.NOTICE, UpdateKind.ALERT, UpdateKind.EVACUATION)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            Text(
                "No live weather or government feed is connected. Items marked “Simulated” are demo content.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FilterChipGroup(
                options = listOf(
                    ChipOption(UpdateKind.EVACUATION, "Evacuation"),
                    ChipOption(UpdateKind.ALERT, "Alerts"),
                    ChipOption(UpdateKind.NOTICE, "Notices"),
                ),
                selected = kindFilter,
                onSelectionChange = { kindFilter = it },
                multiSelect = true,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                demo.updates.filter { it.kind in kindFilter }.forEach { u ->
                    val icon = when (u.kind) {
                        UpdateKind.EVACUATION -> Icons.Filled.Shield
                        UpdateKind.ALERT -> Icons.Filled.Cloud
                        UpdateKind.NOTICE -> Icons.Filled.Campaign
                    }
                    val isEvac = u.kind == UpdateKind.EVACUATION
                    ResQPanel {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isEvac) ResQColors.Emergency.copy(alpha = 0.14f) else ResQColors.Secondary,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = if (isEvac) ResQColors.Emergency else ResQColors.Primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(u.body, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (u.verified) VerifiedBadge(true) else SimBadge()
                                    Text("${u.source} · ${timeAgo(u.at)}", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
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
