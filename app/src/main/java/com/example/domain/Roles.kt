package com.example.domain

object Roles {
    val AVAILABLE_ROLES: List<Role> = listOf(Role.CITIZEN, Role.VOLUNTEER, Role.MANAGER)

    // Retired or invalid roles (including "coordinator") fall back to the citizen experience.
    fun normalizeRole(role: String?): Role {
        return AVAILABLE_ROLES.firstOrNull { it.wire == role?.lowercase() } ?: Role.CITIZEN
    }

    fun normalizeRole(role: Role?): Role {
        return if (role in AVAILABLE_ROLES) role!! else Role.CITIZEN
    }

    fun canPlanSearch(role: Role): Boolean = role == Role.VOLUNTEER

    fun canManageResources(role: Role): Boolean = role == Role.MANAGER
}
