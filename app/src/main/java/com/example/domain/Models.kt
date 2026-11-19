package com.example.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Role(val wire: String, val label: String, val description: String) {
    @SerialName("citizen")
    CITIZEN("citizen", "Citizen", "Report emergencies and track your reports"),

    @SerialName("volunteer")
    VOLUNTEER("volunteer", "Volunteer", "Accept and complete rescue & relief tasks"),

    @SerialName("manager")
    MANAGER("manager", "Resource / Shelter Manager", "Update stock, dispatches and shelter capacity");
}

@Serializable
enum class Severity(val label: String) {
    @SerialName("critical")
    CRITICAL("Critical"),

    @SerialName("high")
    HIGH("High"),

    @SerialName("medium")
    MEDIUM("Medium"),

    @SerialName("low")
    LOW("Low"),

    @SerialName("unknown")
    UNKNOWN("Unknown");
}

@Serializable
enum class Category(val wire: String, val backendWire: String, val label: String) {
    @SerialName("rescue")
    RESCUE("rescue", "rescue", "Rescue required"),

    @SerialName("medical")
    MEDICAL("medical", "medical", "Medical"),

    @SerialName("food")
    FOOD("food", "food", "Food"),

    @SerialName("shelter")
    SHELTER("shelter", "shelter", "Shelter"),

    @SerialName("water")
    WATER("water", "water_sanitation", "Water & sanitation"),

    @SerialName("utilities")
    UTILITIES("utilities", "utilities", "Utilities"),

    @SerialName("missing")
    MISSING("missing", "missing_person", "Missing person"),

    @SerialName("other")
    OTHER("other", "other", "Other");
}

@Serializable
enum class ReportStatus(val label: String) {
    @SerialName("reported")
    REPORTED("Reported"),

    @SerialName("verified")
    VERIFIED("Verified"),

    @SerialName("assigned")
    ASSIGNED("Team assigned"),

    @SerialName("en_route")
    EN_ROUTE("En route"),

    @SerialName("rescued")
    RESCUED("Rescued / resolved"),

    @SerialName("handover")
    HANDOVER("Medical handover");

    companion object {
        val FLOW: List<ReportStatus> = listOf(REPORTED, VERIFIED, ASSIGNED, EN_ROUTE, RESCUED, HANDOVER)
    }
}

@Serializable
data class StatusHistoryEntry(
    val status: ReportStatus,
    val at: Long,
)

@Serializable
data class Report(
    val id: String,
    val category: Category,
    val severity: Severity,
    val lifeThreatening: Boolean,
    val people: Int,
    val description: String,
    val lat: Double,
    val lng: Double,
    val place: String,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val anonymous: Boolean = false,
    val image: String? = null,
    val createdAt: Long,
    val status: ReportStatus = ReportStatus.REPORTED,
    val verified: Boolean = false,
    val teamId: String? = null,
    val equipment: List<String> = emptyList(),
    val history: List<StatusHistoryEntry> = emptyList(),
    val simulated: Boolean = false,
)

@Serializable
enum class MissingCaseStatus(val label: String) {
    @SerialName("active")
    ACTIVE("active"),

    @SerialName("found")
    FOUND("found"),

    @SerialName("closed")
    CLOSED("closed");
}

@Serializable
data class MissingCase(
    val id: String,
    val name: String,
    val age: Int? = null,
    val description: String,
    val lastLat: Double,
    val lastLng: Double,
    val lastPlace: String,
    val lastSeenAt: Long,
    val status: MissingCaseStatus = MissingCaseStatus.ACTIVE,
    val createdAt: Long,
    val simulated: Boolean = false,
)

@Serializable
data class FloodConditions(
    val source: String,
    val observedAt: Long,
    val simulated: Boolean,
    val flowBearing: Double,
    val velocityMin: Double,
    val velocityMax: Double,
    val depthM: Double,
    val extentKm2: Double,
)

@Serializable
data class Observation(
    val id: String,
    val caseId: String,
    val lat: Double,
    val lng: Double,
    val note: String,
    val at: Long,
    val verified: Boolean,
    val reliability: Double,
)

@Serializable
enum class Outcome(val label: String) {
    @SerialName("not_found")
    NOT_FOUND("Searched – nothing"),

    @SerialName("partial")
    PARTIAL("Partially searched"),

    @SerialName("found_evidence")
    FOUND_EVIDENCE("Evidence found"),

    @SerialName("inaccessible")
    INACCESSIBLE("Inaccessible"),

    @SerialName("found_person")
    FOUND_PERSON("Person found");
}

@Serializable
data class SearchRecord(
    val id: String,
    val caseId: String,
    val sectorId: String,
    val teamId: String? = null,
    val outcome: Outcome,
    val coverage: Double,
    val at: Long,
    val note: String,
)

@Serializable
data class Team(
    val id: String,
    val name: String,
    val skills: List<String>,
    val equipment: List<String>,
    val available: Boolean,
    val lat: Double,
    val lng: Double,
    val members: Int,
    val assignment: String? = null,
)

@Serializable
enum class TaskKind(val label: String) {
    @SerialName("rescue")
    RESCUE("rescue"),

    @SerialName("search")
    SEARCH("search"),

    @SerialName("relief")
    RELIEF("relief"),

    @SerialName("medical")
    MEDICAL("medical");
}

@Serializable
enum class TaskStatus(val label: String) {
    @SerialName("open")
    OPEN("Open"),

    @SerialName("assigned")
    ASSIGNED("Assigned"),

    @SerialName("in_progress")
    IN_PROGRESS("In progress"),

    @SerialName("completed")
    COMPLETED("Completed");
}

@Serializable
data class VolunteerTask(
    val id: String,
    val title: String,
    val kind: TaskKind,
    val location: String,
    val needs: List<String>,
    val status: TaskStatus,
    val assignee: String? = null,
    val caseId: String? = null,
    val sectorId: String? = null,
    val progress: Double,
    val createdAt: Long,
)

@Serializable
data class InventoryItem(
    val id: String,
    val name: String,
    val unit: String,
    val qty: Int,
    val min: Int,
)

@Serializable
enum class DispatchStatus(val label: String) {
    @SerialName("packed")
    PACKED("packed"),

    @SerialName("in_transit")
    IN_TRANSIT("in transit"),

    @SerialName("delivered")
    DELIVERED("delivered");
}

@Serializable
data class Dispatch(
    val id: String,
    val itemId: String,
    val qty: Int,
    val destination: String,
    val vehicle: String,
    val status: DispatchStatus,
    val createdAt: Long,
)

@Serializable
enum class ShelterKind(val label: String) {
    @SerialName("shelter")
    SHELTER("Shelter"),

    @SerialName("medical")
    MEDICAL("Medical");
}

@Serializable
data class Shelter(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val capacity: Int,
    val occupancy: Int,
    val facilities: List<String>,
    val accessible: Boolean,
    val updatedAt: Long,
    val kind: ShelterKind,
    val services: List<String> = emptyList(),
    val medicalUrgent: Int? = null,
)

@Serializable
enum class UpdateKind(val label: String) {
    @SerialName("evacuation")
    EVACUATION("Evacuation"),

    @SerialName("alert")
    ALERT("Alerts"),

    @SerialName("notice")
    NOTICE("Notices");
}

@Serializable
data class SafetyUpdate(
    val id: String,
    val title: String,
    val body: String,
    val kind: UpdateKind,
    val source: String,
    val verified: Boolean,
    val at: Long,
)

@Serializable
data class Org(
    val id: String,
    val name: String,
    val area: String,
    val verified: Boolean,
    val focus: String,
)

@Serializable
data class RiskZone(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val radiusM: Double,
    val population: Int,
    val depthM: Double,
    val damageReports: Int,
    val accessibility: Double,
    val verifiedObs: Boolean,
    val confidence: Double,
    val updatedAt: Long,
)

@Serializable
data class PriorityWeights(
    val plausibility: Double = 3.0,
    val evidence: Double = 3.0,
    val urgency: Double = 2.0,
    val accessibility: Double = 1.5,
    val searchPenalty: Double = 0.7,
    val resources: Double = 1.0,
)

@Serializable
data class UserProfile(
    val name: String = "Asha",
    val role: Role = Role.CITIZEN,
)

@Serializable
data class PersistedDemoState(
    val user: UserProfile = UserProfile(),
    val reports: List<Report> = emptyList(),
    val cases: List<MissingCase> = emptyList(),
    val flood: FloodConditions,
    val observations: List<Observation> = emptyList(),
    val searches: List<SearchRecord> = emptyList(),
    val teams: List<Team> = emptyList(),
    val tasks: List<VolunteerTask> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val dispatches: List<Dispatch> = emptyList(),
    val shelters: List<Shelter> = emptyList(),
    val updates: List<SafetyUpdate> = emptyList(),
    val orgs: List<Org> = emptyList(),
    val zones: List<RiskZone> = emptyList(),
    val weights: PriorityWeights = PriorityWeights(),
    val drift: DriftParams = DriftParams(),
    val myReportIds: List<String> = emptyList(),
)

@Serializable
data class LatLngPoint(
    val lat: Double,
    val lng: Double,
)
