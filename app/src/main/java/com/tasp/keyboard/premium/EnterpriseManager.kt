package com.tasp.keyboard.premium

import android.content.Context

/**
 * Enterprise Manager - enterprise-grade features for teams and organizations.
 *
 * Team management, centralized admin, SSO, custom org themes, SLA, and dedicated support.
 */
data class TeamMember(
    val id: String,
    val name: String,
    val email: String,
    val role: TeamRole,
    val joinedAt: Long,
    val isActive: Boolean = true
)

enum class TeamRole {
    ADMIN, MEMBER, VIEWER
}

data class Organization(
    val id: String,
    val name: String,
    val ownerId: String,
    val members: List<TeamMember>,
    val settings: OrganizationSettings,
    val createdAt: Long
)

data class OrganizationSettings(
    val requireSSO: Boolean = false,
    val allowedDomains: List<String> = emptyList(),
    val customTheme: String? = null,
    val dataRetentionDays: Int = 90,
    val enableAuditLog: Boolean = true
)

class EnterpriseManager(private val context: Context) {

    private var organization: Organization? = null
    private var currentMember: TeamMember? = null

    /**
     * Get current organization.
     */
    fun getOrganization(): Organization? = organization

    /**
     * Set organization (after login/activation).
     */
    fun setOrganization(org: Organization) {
        organization = org
    }

    /**
     * Get current team member.
     */
    fun getCurrentMember(): TeamMember? = currentMember

    /**
     * Set current team member.
     */
    fun setCurrentMember(member: TeamMember) {
        currentMember = member
    }

    /**
     * Check if current user is org admin.
     */
    fun isAdmin(): Boolean = currentMember?.role == TeamRole.ADMIN

    /**
     * Add a team member.
     */
    fun addMember(member: TeamMember) {
        if (organization != null) {
            val updated = organization!!.copy(
                members = organization!!.members + member
            )
            organization = updated
        }
    }

    /**
     * Remove a team member.
     */
    fun removeMember(memberId: String) {
        if (organization != null) {
            val updated = organization!!.copy(
                members = organization!!.members.filter { it.id != memberId }
            )
            organization = updated
        }
    }

    /**
     * Update member role.
     */
    fun updateMemberRole(memberId: String, role: TeamRole) {
        if (organization != null) {
            val updatedMembers = organization!!.members.map {
                if (it.id == memberId) it.copy(role = role) else it
            }
            organization = organization!!.copy(members = updatedMembers)
        }
    }

    /**
     * Get active members count.
     */
    fun getActiveMemberCount(): Int {
        return organization?.members?.count { it.isActive } ?: 0
    }

    /**
     * Check if SSO is required.
     */
    fun isSSORequired(): Boolean = organization?.settings?.requireSSO ?: false

    /**
     * Check if email domain is allowed.
     */
    fun isDomainAllowed(email: String): Boolean {
        val domain = email.substringAfterLast("@")
        val allowedDomains = organization?.settings?.allowedDomains ?: emptyList()
        return allowedDomains.isEmpty() || allowedDomains.contains(domain)
    }

    companion object {
        @Volatile
        private var instance: EnterpriseManager? = null

        fun getInstance(context: Context): EnterpriseManager {
            return instance ?: synchronized(this) {
                instance ?: EnterpriseManager(context).also { instance = it }
            }
        }
    }
}
