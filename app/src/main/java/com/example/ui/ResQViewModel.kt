package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConnectedReportRow
import com.example.data.ConnectedReportUpdate
import com.example.data.ResQPreferences
import com.example.data.SosRequestPayload
import com.example.data.SupabaseClient
import com.example.data.SupabaseSession
import com.example.domain.Category
import com.example.domain.Dispatch
import com.example.domain.DispatchStatus
import com.example.domain.DriftParams
import com.example.domain.FloodConditions
import com.example.domain.MissingCase
import com.example.domain.MissingCaseStatus
import com.example.domain.Observation
import com.example.domain.Org
import com.example.domain.Outcome
import com.example.domain.PersistedDemoState
import com.example.domain.PriorityEngine
import com.example.domain.PriorityWeights
import com.example.domain.Report
import com.example.domain.ReportStatus
import com.example.domain.Role
import com.example.domain.Roles
import com.example.domain.SearchRecord
import com.example.domain.SeedData
import com.example.domain.Severity
import com.example.domain.StatusHistoryEntry
import com.example.domain.TaskKind
import com.example.domain.TaskStatus
import com.example.domain.UserProfile
import com.example.domain.VolunteerTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AuthUiState(
    val ready: Boolean = false,
    val session: SupabaseSession? = null,
    val busy: Boolean = false,
    val message: String = "",
)

data class TrackUiState(
    val rows: List<ConnectedReportRow> = emptyList(),
    val more: Boolean = false,
    val busy: Boolean = false,
    val error: String = "",
    val updates: Map<String, List<ConnectedReportUpdate>> = emptyMap(),
    val updateErrors: Map<String, String> = emptyMap(),
)

data class ResQAppState(
    val demo: PersistedDemoState = SeedData.makeSeed(),
    val auth: AuthUiState = AuthUiState(),
    val track: TrackUiState = TrackUiState(),
)

class ResQViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = ResQPreferences(application)
    val supabase = SupabaseClient()

    private val _state = MutableStateFlow(ResQAppState())
    val state: StateFlow<ResQAppState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedDemo = prefs.loadDemoState()
            val loadedSession = prefs.loadSession()
            _state.update {
                it.copy(
                    demo = loadedDemo,
                    auth = AuthUiState(ready = true, session = loadedSession),
                )
            }
        }
    }

    private fun uid(prefix: String): String =
        "$prefix-${UUID.randomUUID().toString().take(5).uppercase()}"

    private fun updateDemo(transform: (PersistedDemoState) -> PersistedDemoState) {
        _state.update { current ->
            val next = transform(current.demo)
            viewModelScope.launch { prefs.saveDemoState(next) }
            current.copy(demo = next)
        }
    }

    fun setRole(role: Role) {
        val safe = Roles.normalizeRole(role)
        updateDemo { it.copy(user = it.user.copy(role = safe)) }
    }

    fun setName(name: String) {
        updateDemo { it.copy(user = it.user.copy(name = name.take(40))) }
    }

    fun addReport(
        category: Category,
        severity: Severity,
        lifeThreatening: Boolean,
        people: Int,
        description: String,
        lat: Double,
        lng: Double,
        place: String,
        anonymous: Boolean,
        contactName: String? = null,
        contactPhone: String? = null,
        image: String? = null,
    ): String {
        val id = "R-${1049 + _state.value.demo.reports.size}"
        val now = System.currentTimeMillis()
        val report = Report(
            id = id,
            category = category,
            severity = severity,
            lifeThreatening = lifeThreatening,
            people = people,
            description = description,
            lat = lat,
            lng = lng,
            place = place,
            contactName = contactName,
            contactPhone = contactPhone,
            anonymous = anonymous,
            image = image,
            createdAt = now,
            status = ReportStatus.REPORTED,
            verified = false,
            equipment = emptyList(),
            history = listOf(StatusHistoryEntry(ReportStatus.REPORTED, now)),
            simulated = false,
        )
        updateDemo {
            it.copy(
                reports = listOf(report) + it.reports,
                myReportIds = listOf(id) + it.myReportIds,
            )
        }
        return id
    }

    fun advanceReport(id: String) {
        updateDemo { s ->
            val target = s.reports.find { it.id == id }
            s.copy(
                reports = s.reports.map { r ->
                    if (r.id != id) r
                    else {
                        val i = ReportStatus.FLOW.indexOf(r.status)
                        if (i >= ReportStatus.FLOW.lastIndex) r
                        else {
                            val next = ReportStatus.FLOW[i + 1]
                            r.copy(
                                status = next,
                                verified = true,
                                history = r.history + StatusHistoryEntry(next, System.currentTimeMillis()),
                            )
                        }
                    }
                },
                teams = s.teams.map { t ->
                    if (target != null && t.id == target.teamId && target.status == ReportStatus.RESCUED) {
                        t.copy(available = true, assignment = null)
                    } else {
                        t
                    }
                },
            )
        }
    }

    fun verifyReport(id: String) {
        updateDemo { s ->
            s.copy(
                reports = s.reports.map { r ->
                    if (r.id == id && r.status == ReportStatus.REPORTED) {
                        r.copy(
                            verified = true,
                            status = ReportStatus.VERIFIED,
                            history = r.history + StatusHistoryEntry(ReportStatus.VERIFIED, System.currentTimeMillis()),
                        )
                    } else {
                        r
                    }
                },
            )
        }
    }

    fun assignTeam(reportId: String, teamId: String) {
        val now = System.currentTimeMillis()
        updateDemo { s ->
            s.copy(
                reports = s.reports.map { r ->
                    if (r.id != reportId) r
                    else {
                        val filtered = r.history.filter { it.status != ReportStatus.ASSIGNED }
                        val verEntry = if (r.status == ReportStatus.REPORTED) {
                            listOf(StatusHistoryEntry(ReportStatus.VERIFIED, now))
                        } else {
                            emptyList()
                        }
                        r.copy(
                            teamId = teamId,
                            verified = true,
                            status = ReportStatus.ASSIGNED,
                            history = filtered + verEntry + StatusHistoryEntry(ReportStatus.ASSIGNED, now),
                        )
                    }
                },
                teams = s.teams.map { t ->
                    if (t.id == teamId) t.copy(available = false, assignment = reportId) else t
                },
            )
        }
    }

    fun setEquipment(id: String, equipment: List<String>) {
        updateDemo { s ->
            s.copy(reports = s.reports.map { r -> if (r.id == id) r.copy(equipment = equipment) else r })
        }
    }

    fun addCase(
        name: String,
        age: Int? = null,
        description: String,
        lastLat: Double,
        lastLng: Double,
        lastPlace: String,
        lastSeenAt: Long,
    ): String {
        val id = uid("MC")
        val mc = MissingCase(
            id = id,
            name = name,
            age = age,
            description = description,
            lastLat = lastLat,
            lastLng = lastLng,
            lastPlace = lastPlace,
            lastSeenAt = lastSeenAt,
            status = MissingCaseStatus.ACTIVE,
            createdAt = System.currentTimeMillis(),
            simulated = false,
        )
        updateDemo { it.copy(cases = listOf(mc) + it.cases) }
        return id
    }

    fun addObservation(
        caseId: String,
        lat: Double,
        lng: Double,
        note: String,
        at: Long,
        reliability: Double,
    ) {
        val obs = Observation(
            id = uid("O"),
            caseId = caseId,
            lat = lat,
            lng = lng,
            note = note,
            at = at,
            verified = false,
            reliability = reliability,
        )
        updateDemo { it.copy(observations = listOf(obs) + it.observations) }
    }

    fun addSearch(
        caseId: String,
        sectorId: String,
        teamId: String?,
        outcome: Outcome,
        coverage: Double,
        note: String,
    ) {
        val rec = SearchRecord(
            id = uid("SR"),
            caseId = caseId,
            sectorId = sectorId,
            teamId = teamId,
            outcome = outcome,
            coverage = coverage,
            at = System.currentTimeMillis(),
            note = note,
        )
        updateDemo { s ->
            s.copy(
                searches = listOf(rec) + s.searches,
                teams = if (teamId != null) {
                    s.teams.map { t -> if (t.id == teamId) t.copy(available = true, assignment = null) else t }
                } else {
                    s.teams
                },
                tasks = s.tasks.map { t ->
                    if (t.sectorId == sectorId && t.status != TaskStatus.COMPLETED) {
                        t.copy(status = TaskStatus.COMPLETED, progress = 1.0)
                    } else {
                        t
                    }
                },
                cases = if (outcome == Outcome.FOUND_PERSON) {
                    s.cases.map { c -> if (c.id == caseId) c.copy(status = MissingCaseStatus.FOUND) else c }
                } else {
                    s.cases
                },
            )
        }
    }

    fun updateFlood(transform: (FloodConditions) -> FloodConditions) {
        updateDemo { it.copy(flood = transform(it.flood)) }
    }

    fun updateDrift(transform: (DriftParams) -> DriftParams) {
        updateDemo { it.copy(drift = transform(it.drift)) }
    }

    fun updateWeights(transform: (PriorityWeights) -> PriorityWeights) {
        updateDemo { it.copy(weights = transform(it.weights)) }
    }

    fun resetWeights() {
        updateDemo { it.copy(weights = PriorityEngine.DEFAULT_WEIGHTS) }
    }

    fun toggleTeam(id: String) {
        updateDemo { s ->
            s.copy(
                teams = s.teams.map { t ->
                    if (t.id != id) t
                    else t.copy(
                        available = !t.available,
                        assignment = if (!t.available) null else t.assignment,
                    )
                },
            )
        }
    }

    fun acceptTask(id: String) {
        updateDemo { s ->
            s.copy(
                tasks = s.tasks.map { t ->
                    if (t.id == id) {
                        t.copy(status = TaskStatus.ASSIGNED, assignee = "${s.user.name} (you)", progress = 0.1)
                    } else {
                        t
                    }
                },
            )
        }
    }

    fun progressTask(id: String) {
        updateDemo { s ->
            s.copy(
                tasks = s.tasks.map { t ->
                    if (t.id != id) t
                    else when (t.status) {
                        TaskStatus.ASSIGNED -> t.copy(status = TaskStatus.IN_PROGRESS, progress = 0.5)
                        TaskStatus.IN_PROGRESS -> t.copy(status = TaskStatus.COMPLETED, progress = 1.0)
                        else -> t
                    }
                },
            )
        }
    }

    fun addTask(title: String, kind: TaskKind, location: String, needs: List<String>) {
        val task = VolunteerTask(
            id = uid("TK"),
            title = title,
            kind = kind,
            location = location,
            needs = needs,
            status = TaskStatus.OPEN,
            progress = 0.0,
            createdAt = System.currentTimeMillis(),
        )
        updateDemo { it.copy(tasks = listOf(task) + it.tasks) }
    }

    fun dispatchItem(itemId: String, qty: Int, destination: String, vehicle: String): String? {
        val item = _state.value.demo.inventory.find { it.id == itemId }
        if (item == null || qty <= 0 || qty > item.qty) {
            return "Quantity exceeds available stock"
        }
        val d = Dispatch(
            id = uid("D"),
            itemId = itemId,
            qty = qty,
            destination = destination,
            vehicle = vehicle,
            status = DispatchStatus.PACKED,
            createdAt = System.currentTimeMillis(),
        )
        updateDemo { s ->
            s.copy(
                inventory = s.inventory.map { i -> if (i.id == itemId) i.copy(qty = i.qty - qty) else i },
                dispatches = listOf(d) + s.dispatches,
            )
        }
        return null
    }

    fun advanceDispatch(id: String) {
        updateDemo { s ->
            s.copy(
                dispatches = s.dispatches.map { d ->
                    if (d.id != id) d
                    else d.copy(
                        status = if (d.status == DispatchStatus.PACKED) {
                            DispatchStatus.IN_TRANSIT
                        } else {
                            DispatchStatus.DELIVERED
                        },
                    )
                },
            )
        }
    }

    fun restock(itemId: String, qty: Int) {
        updateDemo { s ->
            s.copy(inventory = s.inventory.map { i -> if (i.id == itemId) i.copy(qty = i.qty + qty) else i })
        }
    }

    fun updateShelter(id: String, occupancy: Int) {
        updateDemo { s ->
            s.copy(
                shelters = s.shelters.map { sh ->
                    if (sh.id == id) sh.copy(occupancy = occupancy, updatedAt = System.currentTimeMillis()) else sh
                },
            )
        }
    }

    fun addOrg(name: String, area: String, focus: String) {
        val org = Org(id = uid("OG"), name = name, area = area, verified = false, focus = focus)
        updateDemo { it.copy(orgs = it.orgs + org) }
    }

    fun resetDemo() {
        updateDemo { current ->
            SeedData.makeSeed().copy(user = current.user)
        }
    }

    // --- Supabase Auth & Connected Reporting ---

    fun signIn(email: String, password: String) {
        if (_state.value.auth.busy) return
        viewModelScope.launch {
            _state.update { it.copy(auth = it.auth.copy(busy = true, message = "")) }
            try {
                val session = supabase.signInWithPassword(email, password)
                prefs.saveSession(session)
                _state.update { it.copy(auth = AuthUiState(ready = true, session = session, busy = false, message = "")) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(auth = it.auth.copy(busy = false, message = e.message ?: "Unable to sign in. Please retry."))
                }
            }
        }
    }

    fun signUp(email: String, password: String) {
        if (_state.value.auth.busy) return
        viewModelScope.launch {
            _state.update { it.copy(auth = it.auth.copy(busy = true, message = "")) }
            try {
                val outcome = supabase.signUp(email, password)
                if (outcome.session != null) {
                    prefs.saveSession(outcome.session)
                }
                _state.update {
                    it.copy(
                        auth = AuthUiState(
                            ready = true,
                            session = outcome.session ?: it.auth.session,
                            busy = false,
                            message = outcome.message,
                        ),
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(auth = it.auth.copy(busy = false, message = e.message ?: "Unable to create account. Please retry."))
                }
            }
        }
    }

    fun signOut() {
        val session = _state.value.auth.session ?: return
        if (_state.value.auth.busy) return
        viewModelScope.launch {
            _state.update { it.copy(auth = it.auth.copy(busy = true, message = "")) }
            try {
                supabase.signOut(session.accessToken)
                prefs.saveSession(null)
                _state.update {
                    it.copy(
                        auth = AuthUiState(ready = true, session = null, busy = false, message = ""),
                        track = TrackUiState(),
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(auth = it.auth.copy(busy = false, message = e.message ?: "Sign-out failed. Please retry."))
                }
            }
        }
    }

    fun clearAuthMessage() {
        _state.update { it.copy(auth = it.auth.copy(message = "")) }
    }

    fun isOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun submitConnectedSos(
        payload: SosRequestPayload,
        photoBytes: ByteArray?,
        photoExtension: String?,
        photoMimeType: String?,
    ): Result<Pair<String, Boolean>> {
        val session = _state.value.auth.session
            ?: return Result.failure(IllegalStateException("Sign in required to submit."))
        if (!isOnline()) {
            return Result.failure(IllegalStateException("You are offline. This report has not been sent. Reconnect and retry; keep this screen open."))
        }
        val hash = supabase.sha256Hex(payload.canonicalHashInput())
        val retryKey = "resq_submit_${session.userId}_$hash"
        val submissionId = prefs.getOrCreateSubmissionId(retryKey)

        return try {
            val requestId = supabase.submitRequest(session.accessToken, payload, submissionId)
            prefs.clearSubmissionId(retryKey)
            var photoPending = false
            if (photoBytes != null && photoExtension != null && photoMimeType != null) {
                try {
                    supabase.reserveAndUploadPhoto(session.accessToken, requestId, photoExtension, photoMimeType, photoBytes)
                } catch (_: Exception) {
                    photoPending = true
                }
            }
            Result.success(requestId to photoPending)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun retryConnectedPhotoUpload(
        requestId: String,
        photoBytes: ByteArray,
        photoExtension: String,
        photoMimeType: String,
    ): Result<Unit> {
        val session = _state.value.auth.session
            ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            supabase.reserveAndUploadPhoto(session.accessToken, requestId, photoExtension, photoMimeType, photoBytes)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun loadMyReports(filter: String, page: Int) {
        val session = _state.value.auth.session ?: return
        viewModelScope.launch {
            _state.update { it.copy(track = it.track.copy(busy = true, error = "", rows = emptyList())) }
            try {
                val (rows, more) = supabase.fetchMyReports(session.accessToken, session.userId, filter, page)
                _state.update { it.copy(track = it.track.copy(rows = rows, more = more, busy = false, error = "")) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(track = it.track.copy(busy = false, error = e.message ?: "Unable to load reports. Retry."))
                }
            }
        }
    }

    fun loadReportUpdates(requestId: String) {
        val session = _state.value.auth.session ?: return
        viewModelScope.launch {
            try {
                val list = supabase.fetchRequestUpdates(session.accessToken, requestId)
                _state.update {
                    it.copy(
                        track = it.track.copy(
                            updates = it.track.updates + (requestId to list),
                            updateErrors = it.track.updateErrors - requestId,
                        ),
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        track = it.track.copy(
                            updateErrors = it.track.updateErrors + (requestId to "Unable to load updates. Close and reopen this report to retry."),
                        ),
                    )
                }
            }
        }
    }
}
