package com.example.domain

object SeedData {
    private const val H = 3_600_000L
    val CENTER = LatLngPoint(26.175, 91.76)

    fun makeSeed(now: Long = System.currentTimeMillis()): PersistedDemoState {
        fun rep(
            id: String,
            category: Category,
            severity: Severity,
            lat: Double,
            lng: Double,
            place: String,
            description: String,
            agoH: Double,
            status: ReportStatus = ReportStatus.REPORTED,
            people: Int = 3,
            anonymous: Boolean = false,
            contactName: String? = null,
            contactPhone: String? = null,
            teamId: String? = null,
        ): Report {
            val createdAt = now - (agoH * H).toLong()
            val idx = ReportStatus.FLOW.indexOf(status)
            val history = ReportStatus.FLOW.take(idx + 1).mapIndexed { i, st ->
                StatusHistoryEntry(status = st, at = createdAt + (i * 0.4 * H).toLong())
            }
            return Report(
                id = id,
                category = category,
                severity = severity,
                lifeThreatening = severity == Severity.CRITICAL,
                people = people,
                description = description,
                lat = lat,
                lng = lng,
                place = place,
                contactName = contactName,
                contactPhone = contactPhone,
                anonymous = anonymous,
                createdAt = createdAt,
                status = status,
                verified = status != ReportStatus.REPORTED,
                teamId = teamId,
                equipment = emptyList(),
                history = history,
                simulated = true,
            )
        }

        val reports = listOf(
            rep(
                id = "R-1042",
                category = Category.RESCUE,
                severity = Severity.CRITICAL,
                lat = 26.181,
                lng = 91.745,
                place = "Pandu, Ward 4",
                description = "Family of 5 on rooftop, water rising past first floor.",
                agoH = 1.5,
                status = ReportStatus.VERIFIED,
                people = 5,
                contactName = "Ritu D.",
                contactPhone = "98xxxx1120",
            ),
            rep(
                id = "R-1043",
                category = Category.MEDICAL,
                severity = Severity.HIGH,
                lat = 26.165,
                lng = 91.775,
                place = "Fatasil Ambari",
                description = "Elderly diabetic patient needs insulin, roads cut off.",
                agoH = 3.0,
                people = 1,
            ),
            rep(
                id = "R-1044",
                category = Category.FOOD,
                severity = Severity.MEDIUM,
                lat = 26.152,
                lng = 91.79,
                place = "Lokhra relief point",
                description = "120 people without food for a day.",
                agoH = 6.0,
                status = ReportStatus.ASSIGNED,
                people = 120,
                teamId = "T-2",
            ),
            rep(
                id = "R-1045",
                category = Category.WATER,
                severity = Severity.HIGH,
                lat = 26.19,
                lng = 91.72,
                place = "Jalukbari low-lying lane",
                description = "Drinking water contaminated, children with diarrhoea.",
                agoH = 4.0,
                people = 40,
                anonymous = true,
            ),
            rep(
                id = "R-1046",
                category = Category.UTILITIES,
                severity = Severity.LOW,
                lat = 26.17,
                lng = 91.8,
                place = "Zoo Road",
                description = "Fallen electric pole, area cordoned.",
                agoH = 9.0,
                status = ReportStatus.RESCUED,
                people = 0,
            ),
            rep(
                id = "R-1047",
                category = Category.SHELTER,
                severity = Severity.MEDIUM,
                lat = 26.14,
                lng = 91.74,
                place = "Garchuk",
                description = "30 households need temporary shelter.",
                agoH = 7.0,
                status = ReportStatus.EN_ROUTE,
                people = 110,
                teamId = "T-4",
            ),
            rep(
                id = "R-1048",
                category = Category.MISSING,
                severity = Severity.CRITICAL,
                lat = 26.186,
                lng = 91.752,
                place = "Maligaon ghat",
                description = "Teenager swept away near ghat steps.",
                agoH = 5.0,
                status = ReportStatus.VERIFIED,
                people = 1,
            ),
        )

        val cases = listOf(
            MissingCase(
                id = "MC-07",
                name = "Arjun B. (age 15)",
                age = 15,
                description = "Blue school shirt, black trousers, ~165 cm.",
                lastLat = 26.186,
                lastLng = 91.752,
                lastPlace = "Maligaon ghat steps",
                lastSeenAt = now - 5 * H,
                status = MissingCaseStatus.ACTIVE,
                createdAt = now - (4.5 * H).toLong(),
                simulated = true,
            ),
            MissingCase(
                id = "MC-08",
                name = "Unidentified adult male",
                description = "Red raincoat, seen holding onto debris.",
                lastLat = 26.195,
                lastLng = 91.79,
                lastPlace = "Uzan Bazar riverfront",
                lastSeenAt = now - 14 * H,
                status = MissingCaseStatus.ACTIVE,
                createdAt = now - 13 * H,
                simulated = true,
            ),
        )

        val flood = FloodConditions(
            source = "Simulated scenario (no live gauge connected)",
            observedAt = now - 2 * H,
            simulated = true,
            flowBearing = 265.0,
            velocityMin = 0.8,
            velocityMax = 2.2,
            depthM = 1.6,
            extentKm2 = 38.0,
        )

        val observations = listOf(
            Observation(
                id = "O-1",
                caseId = "MC-07",
                lat = 26.184,
                lng = 91.733,
                note = "Fisherman saw a person in blue near floating bamboo.",
                at = now - 3 * H,
                verified = false,
                reliability = 0.6,
            ),
            Observation(
                id = "O-2",
                caseId = "MC-07",
                lat = 26.1835,
                lng = 91.744,
                note = "School bag recovered at bank (verified by police).",
                at = now - 2 * H,
                verified = true,
                reliability = 0.9,
            ),
            Observation(
                id = "O-3",
                caseId = "MC-08",
                lat = 26.19,
                lng = 91.74,
                note = "Red cloth caught on fence, unconfirmed.",
                at = now - 8 * H,
                verified = false,
                reliability = 0.4,
            ),
        )

        val searches = listOf(
            SearchRecord(
                id = "SR-1",
                caseId = "MC-07",
                sectorId = "MC-07-S1",
                teamId = "T-3",
                outcome = Outcome.NOT_FOUND,
                coverage = 0.7,
                at = now - (3.5 * H).toLong(),
                note = "Ghat and adjoining lanes swept.",
            ),
        )

        val teams = listOf(
            Team("T-1", "NDRF Boat Unit Alpha", listOf("swiftwater", "first aid"), listOf("inflatable boat", "life jackets", "rope"), true, 26.18, 91.77, 8),
            Team("T-2", "SDRF Bravo", listOf("ground search", "first aid"), listOf("stretcher", "torch"), false, 26.155, 91.785, 6, "R-1044"),
            Team("T-3", "Civil Defence K9", listOf("ground search", "k9"), listOf("K9 dogs", "drone"), true, 26.188, 91.755, 4),
            Team("T-4", "Volunteer Rafters", listOf("swiftwater"), listOf("raft boat", "life jackets"), false, 26.14, 91.745, 5, "R-1047"),
            Team("T-5", "Medical Response 1", listOf("first aid", "paramedic"), listOf("medical kit", "ambulance"), true, 26.16, 91.77, 3),
        )

        val tasks = listOf(
            VolunteerTask("TK-1", "Distribute food packets at Lokhra", TaskKind.RELIEF, "Lokhra relief point", listOf("logistics"), TaskStatus.IN_PROGRESS, "SDRF Bravo", progress = 0.5, createdAt = now - 5 * H),
            VolunteerTask("TK-2", "Deliver insulin to Fatasil Ambari", TaskKind.MEDICAL, "Fatasil Ambari", listOf("first aid", "boat"), TaskStatus.OPEN, progress = 0.0, createdAt = now - 2 * H),
            VolunteerTask("TK-3", "Shelter registration desk", TaskKind.RELIEF, "Cotton College shelter", listOf("data entry"), TaskStatus.OPEN, progress = 0.0, createdAt = now - 6 * H),
            VolunteerTask("TK-4", "Water purification tablets — Jalukbari", TaskKind.RELIEF, "Jalukbari", listOf("logistics"), TaskStatus.COMPLETED, "Asha (you)", progress = 1.0, createdAt = now - 20 * H),
        )

        val inventory = listOf(
            InventoryItem("I-1", "Food packets", "packs", 860, 500),
            InventoryItem("I-2", "Drinking water", "L", 1200, 2000),
            InventoryItem("I-3", "Medical kits", "kits", 42, 30),
            InventoryItem("I-4", "Life jackets", "pcs", 18, 40),
            InventoryItem("I-5", "Rescue boats", "boats", 4, 3),
            InventoryItem("I-6", "Blankets", "pcs", 310, 200),
        )

        val dispatches = listOf(
            Dispatch("D-1", "I-1", 200, "Lokhra relief point", "AS01 TR 4411", DispatchStatus.IN_TRANSIT, now - 2 * H),
            Dispatch("D-2", "I-6", 80, "Garchuk shelter", "AS01 BK 2290", DispatchStatus.DELIVERED, now - 9 * H),
        )

        val shelters = listOf(
            Shelter("SH-1", "Cotton College Hall", 26.186, 91.744 + 0.04, 400, 362, listOf("toilets", "kitchen", "power"), true, now - 1 * H, ShelterKind.SHELTER),
            Shelter("SH-2", "Garchuk Govt School", 26.142, 91.738, 250, 251, listOf("toilets"), false, now - 10 * H, ShelterKind.SHELTER),
            Shelter("SH-3", "Beltola Community Centre", 26.13, 91.8, 300, 140, listOf("toilets", "kitchen", "ramp"), true, now - 3 * H, ShelterKind.SHELTER),
            Shelter("MD-1", "GMCH Flood Medical Camp", 26.158, 91.765, 60, 48, listOf("ambulance"), true, now - (0.5 * H).toLong(), ShelterKind.MEDICAL, services = listOf("trauma", "dehydration", "maternity"), medicalUrgent = 7),
            Shelter("MD-2", "Pandu Mobile Clinic", 26.175, 91.735, 20, 9, emptyList(), true, now - 7 * H, ShelterKind.MEDICAL, services = listOf("first aid", "ORS"), medicalUrgent = 2),
        )

        val updates = listOf(
            SafetyUpdate("U-1", "Evacuate low-lying areas of Pandu & Maligaon", "Move to Cotton College Hall or Beltola Community Centre. Carry documents and medicines.", UpdateKind.EVACUATION, "District Disaster Mgmt Authority (demo)", true, now - 2 * H),
            SafetyUpdate("U-2", "River level above danger mark (simulated)", "Demo scenario: Brahmaputra at Guwahati assumed 0.8 m above danger level. No live gauge is connected.", UpdateKind.ALERT, "Simulated scenario", false, now - 3 * H),
            SafetyUpdate("U-3", "Boil drinking water", "Boil water for at least 1 minute or use chlorine tablets distributed at relief points.", UpdateKind.NOTICE, "Health Dept (demo)", true, now - 8 * H),
        )

        val orgs = listOf(
            Org("OG-1", "Brahmaputra Relief Trust", "Kamrup Metro", true, "Food & shelter"),
            Org("OG-2", "Assam Youth Rafters", "Riverfront wards", false, "Water rescue"),
        )

        val zones = listOf(
            RiskZone("Z-1", "Pandu", 26.18, 91.74, 1200.0, 18000, 2.1, 24, 0.2, true, 0.8, now - 1 * H),
            RiskZone("Z-2", "Maligaon", 26.165, 91.705 + 0.05, 1000.0, 12000, 1.4, 12, 0.5, true, 0.7, now - 2 * H),
            RiskZone("Z-3", "Jalukbari", 26.19, 91.715, 1100.0, 9000, 1.0, 6, 0.6, false, 0.5, now - 5 * H),
            RiskZone("Z-4", "Uzan Bazar", 26.192, 91.79, 900.0, 15000, 0.6, 4, 0.8, true, 0.75, now - 3 * H),
            RiskZone("Z-5", "Garchuk", 26.14, 91.74, 1000.0, 7000, 0.4, 2, 0.9, false, 0.6, now - 6 * H),
            RiskZone("Z-6", "North Bank char", 26.205, 91.75, 1300.0, 4000, 1.8, 0, 0.1, false, 0.2, now - 20 * H),
        )

        return PersistedDemoState(
            user = UserProfile(),
            reports = reports,
            cases = cases,
            flood = flood,
            observations = observations,
            searches = searches,
            teams = teams,
            tasks = tasks,
            inventory = inventory,
            dispatches = dispatches,
            shelters = shelters,
            updates = updates,
            orgs = orgs,
            zones = zones,
            weights = PriorityWeights(),
            drift = DriftParams(),
            myReportIds = emptyList(),
        )
    }
}
