package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Support
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.MissingPersonPayload
import com.example.data.SosRequestPayload
import com.example.domain.Category
import com.example.domain.LatLngPoint
import com.example.domain.SeedData
import com.example.domain.Severity
import com.example.ui.ResQAppState
import com.example.ui.components.FloodMapCanvas
import com.example.ui.components.MapMarker
import com.example.ui.components.ResQPanel
import com.example.ui.components.SectionTitle
import com.example.ui.theme.ResQColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class CategoryOption(
    val category: Category,
    val icon: ImageVector,
    val emergencyTone: Boolean = false,
)

private val CATEGORY_OPTIONS = listOf(
    CategoryOption(Category.RESCUE, Icons.Filled.Support, emergencyTone = true),
    CategoryOption(Category.MEDICAL, Icons.Filled.LocalHospital),
    CategoryOption(Category.FOOD, Icons.Filled.Restaurant),
    CategoryOption(Category.SHELTER, Icons.Filled.Home),
    CategoryOption(Category.WATER, Icons.Filled.WaterDrop),
    CategoryOption(Category.UTILITIES, Icons.Filled.Bolt),
    CategoryOption(Category.MISSING, Icons.Filled.PersonSearch, emergencyTone = true),
    CategoryOption(Category.OTHER, Icons.AutoMirrored.Filled.HelpOutline),
)

@Composable
fun ReportSosScreen(
    state: ResQAppState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onClearAuthMessage: () -> Unit,
    onSubmitSos: suspend (SosRequestPayload, ByteArray?, String?, String?) -> Result<Pair<String, Boolean>>,
    onRetryPhoto: suspend (String, ByteArray, String, String) -> Result<Unit>,
    onViewMyReport: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    RequireCitizenGate(
        auth = state.auth,
        onSignIn = onSignIn,
        onSignUp = onSignUp,
        onClearMessage = onClearAuthMessage,
    ) {
        ReportSosForm(
            onSubmitSos = onSubmitSos,
            onRetryPhoto = onRetryPhoto,
            onViewMyReport = onViewMyReport,
            onShowMessage = onShowMessage,
        )
    }
}

@Composable
private fun ReportSosForm(
    onSubmitSos: suspend (SosRequestPayload, ByteArray?, String?, String?) -> Result<Pair<String, Boolean>>,
    onRetryPhoto: suspend (String, ByteArray, String, String) -> Result<Unit>,
    onViewMyReport: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var busy by remember { mutableStateOf(false) }
    var receiptId by remember { mutableStateOf<String?>(null) }
    var photoPending by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf("") }

    var selectedCat by remember { mutableStateOf<Category?>(null) }
    var severity by remember { mutableStateOf(Severity.MEDIUM) }
    var lifeThreatening by remember { mutableStateOf(false) }
    var peopleText by remember { mutableStateOf("1") }
    var desc by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var pickedPt by remember { mutableStateOf<LatLngPoint?>(null) }
    var anonymous by remember { mutableStateOf(false) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }

    var mpName by remember { mutableStateOf("") }
    var mpAge by remember { mutableStateOf("") }
    var mpClothing by remember { mutableStateOf("") }
    var mpSeenText by remember {
        mutableStateOf(
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(System.currentTimeMillis() - 3_600_000L)),
        )
    }

    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoExt by remember { mutableStateOf<String?>(null) }
    var photoMime by remember { mutableStateOf<String?>(null) }

    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val ext = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> null
        }
        if (ext == null) {
            onShowMessage("Choose a JPG, PNG or WebP image up to 5 MB.")
            return@rememberLauncherForActivityResult
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null || bytes.size > 5 * 1024 * 1024) {
            onShowMessage("Choose a JPG, PNG or WebP image up to 5 MB.")
            return@rememberLauncherForActivityResult
        }
        photoUri = uri
        photoBytes = bytes
        photoExt = ext
        photoMime = mime
    }

    @SuppressLint("MissingPermission")
    fun captureDeviceLocation() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (loc != null) {
            pickedPt = LatLngPoint(loc.latitude, loc.longitude)
            onShowMessage("Location captured from your device")
        } else {
            onShowMessage("Couldn't get your location — tap the map instead")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            captureDeviceLocation()
        } else {
            onShowMessage("Location permission denied — tap the map instead")
        }
    }

    if (receiptId != null) {
        val rid = receiptId!!
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ResQPanel(modifier = Modifier.widthIn(max = 600.dp)) {
                Text("SOS saved to ResQ-Flow", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Awaiting review by the project command centre. This does not confirm that rescue help has been dispatched.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Request ID: $rid", style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                if (busy) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Uploading photo…", style = MaterialTheme.typography.bodySmall, color = ResQColors.Primary)
                }
                if (failure.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(failure, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency)
                }
                if (photoPending && !busy && photoBytes != null && photoExt != null && photoMime != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy = true
                            scope.launch {
                                val res = onRetryPhoto(rid, photoBytes!!, photoExt!!, photoMime!!)
                                busy = false
                                if (res.isSuccess) {
                                    photoPending = false
                                    failure = ""
                                } else {
                                    failure = "SOS remains saved. Photo upload failed; retry when connected."
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Retry photo upload")
                    }
                }
                if (!busy) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { onViewMyReport(rid) }) {
                        Text("View my report", fontWeight = FontWeight.Bold, color = ResQColors.Primary)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                    },
                shape = RoundedCornerShape(12.dp),
                color = ResQColors.Emergency.copy(alpha = 0.08f),
            ) {
                Text(
                    text = "In immediate danger? Tap here to Call 112. Reports reach the project command centre. Official emergency-service dispatch is not connected.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = ResQColors.Emergency,
                    fontWeight = FontWeight.Medium,
                )
            }

            SectionTitle("What's happening?")
            CATEGORY_OPTIONS.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { item ->
                        val isSelected = selectedCat == item.category
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cat_${item.category.wire}")
                                .clickable(enabled = !busy) { selectedCat = item.category },
                            shape = RoundedCornerShape(16.dp),
                            color = ResQColors.Card,
                            border = BorderStroke(
                                width = 2.dp,
                                color = if (isSelected) ResQColors.Primary else Color.Transparent,
                            ),
                            shadowElevation = 1.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.category.label,
                                    tint = if (item.emergencyTone) ResQColors.Emergency else ResQColors.Primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = item.category.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
            errors["cat"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("life_threatening_toggle")
                    .clickable(enabled = !busy) { lifeThreatening = !lifeThreatening },
                shape = RoundedCornerShape(16.dp),
                color = if (lifeThreatening) ResQColors.Emergency.copy(alpha = 0.1f) else ResQColors.Card,
                border = BorderStroke(2.dp, if (lifeThreatening) ResQColors.Emergency else ResQColors.Border),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Life-threatening", tint = ResQColors.Emergency)
                    Column {
                        Text("Life-threatening emergency", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Someone's life is at immediate risk", style = MaterialTheme.typography.bodySmall, color = ResQColors.MutedForeground)
                    }
                }
            }

            if (!lifeThreatening) {
                SectionTitle("Severity")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(Severity.CRITICAL, Severity.HIGH, Severity.MEDIUM, Severity.LOW).forEach { s ->
                        val on = severity == s
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !busy) { severity = s },
                            shape = RoundedCornerShape(12.dp),
                            color = ResQColors.Card,
                            border = BorderStroke(2.dp, if (on) ResQColors.Primary else ResQColors.Border),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(s.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (selectedCat == Category.MISSING) {
                Spacer(modifier = Modifier.height(14.dp))
                ResQPanel {
                    Text("Missing person details", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Stored privately with your report for authorised review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ResQColors.MutedForeground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mpName,
                        onValueChange = { mpName = it },
                        label = { Text("Name or short description") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    errors["mpname"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mpAge,
                        onValueChange = { mpAge = it.filter(Char::isDigit).take(3) },
                        label = { Text("Age (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mpClothing,
                        onValueChange = { mpClothing = it },
                        label = { Text("Clothing / identifying features") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mpSeenText,
                        onValueChange = { mpSeenText = it },
                        label = { Text("Last seen (yyyy-MM-dd HH:mm)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    errors["seen"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }
                }
            }

            SectionTitle("Details")
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it.take(1000) },
                label = { Text("Describe the situation…") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_desc_input"),
                shape = RoundedCornerShape(12.dp),
            )
            errors["desc"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = peopleText,
                onValueChange = { peopleText = it.filter(Char::isDigit).take(5) },
                label = { Text("People affected") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_people_input"),
                shape = RoundedCornerShape(12.dp),
            )
            errors["people"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }

            SectionTitle(
                title = if (selectedCat == Category.MISSING) "Last-seen location" else "Current or last-known location",
                trailing = {
                    TextButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                captureDeviceLocation()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                                )
                            }
                        },
                    ) {
                        Text("Use my location", color = ResQColors.Primary, style = MaterialTheme.typography.labelMedium)
                    }
                },
            )
            FloodMapCanvas(
                center = pickedPt ?: SeedData.CENTER,
                height = 220.dp,
                markers = pickedPt?.let {
                    listOf(MapMarker("pick", it.lat, it.lng, ResQColors.Emergency, sizeDp = 10f))
                } ?: emptyList(),
                onPick = { lat, lng -> pickedPt = LatLngPoint(lat, lng) },
            )
            errors["pt"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }
            pickedPt?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Selected location: ${String.format(Locale.US, "%.5f, %.5f", it.lat, it.lng)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ResQColors.MutedForeground,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text("Landmark / area name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_place_input"),
                shape = RoundedCornerShape(12.dp),
            )
            errors["place"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }

            SectionTitle("Photo evidence (optional)")
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(if (photoUri == null) "Select photo (JPG/PNG/WebP ≤ 5 MB)" else "Change photo")
            }
            if (photoUri != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Evidence preview",
                    modifier = Modifier
                        .height(128.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            SectionTitle("Contact")
            Text(
                "Anonymous reporting omits contact fields. Your signed-in account remains linked to the report.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            ResQPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Report anonymously", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(checked = anonymous, onCheckedChange = { anonymous = it }, enabled = !busy)
                }
                if (!anonymous) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Your name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Contact phone (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    errors["phone"]?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ResQColors.EmergencyGradient)
                    .clickable(enabled = !busy) {
                        val e = mutableMapOf<String, String>()
                        val cat = selectedCat
                        val pt = pickedPt
                        val people = peopleText.toIntOrNull() ?: -1
                        if (cat == null) e["cat"] = "Choose a category"
                        if (desc.trim().length < 10) e["desc"] = "Describe the situation (at least 10 characters)"
                        if (pt == null) e["pt"] = "Tap the map or use your location"
                        if (place.isBlank()) e["place"] = "Add a landmark or area name"
                        if (!anonymous && contactPhone.isNotBlank() && !Regex("^[0-9+\\s-]{7,15}$").matches(contactPhone)) {
                            e["phone"] = "Enter a valid phone number"
                        }
                        if (people < 1 || people > 10000) e["people"] = "Enter a realistic number"

                        var parsedLastSeenIso: String? = null
                        if (cat == Category.MISSING) {
                            val ageVal = mpAge.toIntOrNull()
                            if (mpAge.isNotBlank() && (ageVal == null || ageVal > 130)) {
                                e["mpname"] = "Age must be between 0 and 130"
                            }
                            if (mpName.isBlank()) e["mpname"] = "Name or description required"
                            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                            val parsed = runCatching { fmt.parse(mpSeenText.trim()) }.getOrNull()
                            if (parsed == null) {
                                e["seen"] = "Use format yyyy-MM-dd HH:mm"
                            } else if (parsed.time > System.currentTimeMillis()) {
                                e["seen"] = "Time can't be in the future"
                            } else {
                                val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("UTC")
                                }
                                parsedLastSeenIso = isoFmt.format(parsed)
                            }
                        }

                        errors = e
                        if (e.isNotEmpty() || cat == null || pt == null) {
                            onShowMessage("Please fix the highlighted fields")
                            return@clickable
                        }

                        val payload = SosRequestPayload(
                            details = desc.trim(),
                            backendCategory = cat.backendWire,
                            severity = if (lifeThreatening) "critical" else severity.name.lowercase(),
                            people = people,
                            lifeThreatening = lifeThreatening,
                            latitude = pt.lat,
                            longitude = pt.lng,
                            landmark = place.trim(),
                            anonymous = anonymous,
                            name = if (anonymous) null else contactName.trim().ifBlank { null },
                            phone = if (anonymous) null else contactPhone.trim().ifBlank { null },
                            missing = if (cat == Category.MISSING && parsedLastSeenIso != null) {
                                MissingPersonPayload(
                                    description = mpName.trim(),
                                    age = mpAge.toIntOrNull(),
                                    identifyingFeatures = mpClothing.trim(),
                                    lastSeenAtIso = parsedLastSeenIso,
                                    latitude = pt.lat,
                                    longitude = pt.lng,
                                    landmark = place.trim(),
                                )
                            } else {
                                null
                            },
                        )

                        busy = true
                        failure = ""
                        scope.launch {
                            val res = onSubmitSos(payload, photoBytes, photoExt, photoMime)
                            busy = false
                            res.onSuccess { (id, pending) ->
                                receiptId = id
                                photoPending = pending
                                if (pending) {
                                    failure = "Your SOS is saved, but the photo upload failed. Retry the photo below; do not submit another SOS."
                                }
                            }.onFailure { err ->
                                failure = err.message ?: "Submission could not be confirmed. Retry the unchanged form to avoid duplicates."
                            }
                        }
                    }
                    .testTag("submit_sos_button")
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (busy) "Sending…" else "Send SOS / Submit emergency report",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Wait for the server receipt before assuming your report was received.",
                style = MaterialTheme.typography.bodySmall,
                color = ResQColors.MutedForeground,
            )
            if (failure.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(failure, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun TrackReportsScreen(
    state: ResQAppState,
    initialFilterId: String?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit,
    onClearAuthMessage: () -> Unit,
    onLoadReports: (String, Int) -> Unit,
    onLoadUpdates: (String) -> Unit,
    onOpenReport: () -> Unit,
) {
    RequireCitizenGate(
        auth = state.auth,
        onSignIn = onSignIn,
        onSignUp = onSignUp,
        onClearMessage = onClearAuthMessage,
    ) {
        var query by remember(initialFilterId) { mutableStateOf(initialFilterId.orEmpty()) }
        var filter by remember(initialFilterId) { mutableStateOf(initialFilterId.orEmpty()) }
        var page by remember { mutableStateOf(0) }
        var selectedId by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(state.auth.session?.userId, filter, page) {
            onLoadReports(filter, page)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp)) {
                Text("My reports · Supabase", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Only reports submitted by your signed-in account appear here. Refresh to check for officer updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ResQColors.MutedForeground,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Tracking code or request ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        onClick = {
                            page = 0
                            filter = query.trim()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Text("Search")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = { query = ""; filter = ""; page = 0 }) {
                        Text("All my reports", color = ResQColors.Primary)
                    }
                    TextButton(
                        onClick = { onLoadReports(filter, page) },
                        enabled = !state.track.busy,
                    ) {
                        Text("Refresh", color = ResQColors.Primary)
                    }
                }

                if (state.track.error.isNotBlank()) {
                    Text(state.track.error, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency)
                }

                when {
                    state.track.busy -> Text("Loading reports…", style = MaterialTheme.typography.bodyMedium)
                    state.track.error.isBlank() && state.track.rows.isEmpty() -> {
                        ResQPanel {
                            Text("No matching reports.", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = onOpenReport) {
                                Text("Send SOS", color = ResQColors.Primary)
                            }
                        }
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.track.rows.forEach { r ->
                                val expanded = selectedId == r.id
                                ResQPanel {
                                    Text(r.trackingCode, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(r.details, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Status: ${r.status.replace('_', ' ')} · Verification: ${r.verification.replace('_', ' ')}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Reported severity: ${r.reportedSeverity} · ${r.peopleAffected} people",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "${r.landmark.orEmpty()} · ${r.createdAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ResQColors.MutedForeground,
                                    )
                                    TextButton(
                                        onClick = {
                                            if (expanded) {
                                                selectedId = null
                                            } else {
                                                selectedId = r.id
                                                onLoadUpdates(r.id)
                                            }
                                        },
                                    ) {
                                        Text(if (expanded) "Hide updates" else "View updates", color = ResQColors.Primary)
                                    }
                                    if (expanded) {
                                        Text("Latest 100 public-to-reporter updates", style = MaterialTheme.typography.labelSmall)
                                        state.track.updateErrors[r.id]?.let { err ->
                                            Text(err, style = MaterialTheme.typography.bodySmall, color = ResQColors.Emergency)
                                        }
                                        val list = state.track.updates[r.id].orEmpty()
                                        list.forEach { u ->
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                            Text(u.message, style = MaterialTheme.typography.bodySmall)
                                            Text(u.createdAt, style = MaterialTheme.typography.labelSmall, color = ResQColors.MutedForeground)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { page = (page - 1).coerceAtLeast(0) },
                        enabled = !state.track.busy && page > 0,
                    ) {
                        Text("Previous")
                    }
                    Text("Page ${page + 1}", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { page += 1 },
                        enabled = !state.track.busy && state.track.more,
                    ) {
                        Text("Next")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
