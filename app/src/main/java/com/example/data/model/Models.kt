package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class UserRole(val dbValue: String, val label: String) {
    STUDENT("student", "Student"),
    ADMIN("admin", "Administrator"),
    STAFF("staff", "Campus Staff");

    companion object {
        fun fromDb(value: String?): UserRole =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: STUDENT
    }
}

enum class ComplaintCategory(val label: String) {
    INFRASTRUCTURE("Infrastructure"),
    IT_WIFI("IT & Wi-Fi"),
    HOSTEL_DINING("Hostel & Dining"),
    ELECTRICAL("Electrical"),
    PLUMBING("Plumbing"),
    SANITATION("Sanitation"),
    SECURITY("Security"),
    ACADEMICS("Academics"),
    TRANSPORT("Transport"),
    OTHER("Other");

    companion object {
        fun fromLabel(value: String?): ComplaintCategory =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class ComplaintPriority(val dbValue: String, val label: String) {
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High"),
    URGENT("urgent", "Urgent");

    companion object {
        fun fromDb(value: String?): ComplaintPriority =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class ComplaintStatus(val dbValue: String, val label: String) {
    SUBMITTED("submitted", "Submitted"),
    UNDER_REVIEW("under_review", "Under Review"),
    ASSIGNED("assigned", "Assigned"),
    IN_PROGRESS("in_progress", "In Progress"),
    RESOLVED("resolved", "Resolved"),
    VERIFIED("verified", "Verified"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromDb(value: String?): ComplaintStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: SUBMITTED
    }
}

enum class StaffApprovalStatus(val dbValue: String, val label: String) {
    PENDING("pending", "Pending Approval"),
    APPROVED("approved", "Approved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromDb(value: String?): StaffApprovalStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

object CampusLocations {
    val all = listOf(
        "Central Library",
        "Engineering Block A",
        "Engineering Block B",
        "Science & Labs Complex",
        "North Residence Hostel",
        "South Residence Hostel",
        "Main Cafeteria & Dining",
        "Sports & Recreation Center",
        "Administrative Building",
        "Main Campus Quad & Parking"
    )
}

// ============================================================================
// Supabase Auth DTOs
// ============================================================================

@JsonClass(generateAdapter = true)
data class AuthSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class AuthRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: AuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    val message: String? = null,
    val msg: String? = null,
    val error: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val details: String? = null,
    val hint: String? = null
)

// ============================================================================
// PostgreSQL Table DTOs
// ============================================================================

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String,
    val email: String,
    @Json(name = "full_name") val fullName: String,
    val role: String,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class StudentProfileDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "student_id_number") val studentIdNumber: String,
    val department: String,
    @Json(name = "year_of_study") val yearOfStudy: Int,
    @Json(name = "campus_block") val campusBlock: String? = null,
    @Json(name = "phone_number") val phoneNumber: String? = null
)

@JsonClass(generateAdapter = true)
data class StaffProfileDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "employee_id") val employeeId: String,
    val department: String,
    @Json(name = "expertise_areas") val expertiseAreas: List<String> = emptyList(),
    @Json(name = "approval_status") val approvalStatus: String = "pending",
    @Json(name = "approved_by") val approvedBy: String? = null,
    @Json(name = "approved_at") val approvedAt: String? = null,
    @Json(name = "is_available") val isAvailable: Boolean = true
)

@JsonClass(generateAdapter = true)
data class StaffDirectoryItem(
    val user: UserDto,
    val profile: StaffProfileDto
)

@JsonClass(generateAdapter = true)
data class PublicComplaintDto(
    val id: String,
    @Json(name = "ticket_code") val ticketCode: String = "",
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    val priority: String = "medium",
    val status: String = "submitted",
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "ai_suggested_category") val aiSuggestedCategory: String? = null,
    @Json(name = "ai_confidence") val aiConfidence: Double? = null,
    @Json(name = "ai_summary") val aiSummary: String? = null,
    @Json(name = "duplicate_of_id") val duplicateOfId: String? = null,
    @Json(name = "similarity_score") val similarityScore: Double? = null,
    @Json(name = "upvote_count") val upvoteCount: Int = 0,
    @Json(name = "verified_at") val verifiedAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "is_mine") val isMine: Boolean = false,
    @Json(name = "has_upvoted") val hasUpvoted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ComplaintDto(
    val id: String,
    @Json(name = "ticket_code") val ticketCode: String = "",
    @Json(name = "student_id") val studentId: String,
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    val priority: String = "medium",
    val status: String = "submitted",
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "ai_suggested_category") val aiSuggestedCategory: String? = null,
    @Json(name = "ai_confidence") val aiConfidence: Double? = null,
    @Json(name = "ai_summary") val aiSummary: String? = null,
    @Json(name = "duplicate_of_id") val duplicateOfId: String? = null,
    @Json(name = "similarity_score") val similarityScore: Double? = null,
    @Json(name = "upvote_count") val upvoteCount: Int = 0,
    @Json(name = "verified_by") val verifiedBy: String? = null,
    @Json(name = "verified_at") val verifiedAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateComplaintRequest(
    @Json(name = "student_id") val studentId: String,
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    val priority: String,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "ai_suggested_category") val aiSuggestedCategory: String? = null,
    @Json(name = "ai_confidence") val aiConfidence: Double? = null,
    @Json(name = "ai_summary") val aiSummary: String? = null,
    @Json(name = "duplicate_of_id") val duplicateOfId: String? = null,
    @Json(name = "similarity_score") val similarityScore: Double? = null
)

@JsonClass(generateAdapter = true)
data class UpdateComplaintStatusRequest(
    val status: String
)

@JsonClass(generateAdapter = true)
data class StudentEditComplaintRequest(
    val title: String,
    val description: String,
    val category: String,
    val location: String
)

@JsonClass(generateAdapter = true)
data class LinkDuplicateRequest(
    @Json(name = "duplicate_of_id") val duplicateOfId: String,
    @Json(name = "similarity_score") val similarityScore: Double
)

@JsonClass(generateAdapter = true)
data class UpvoteRequest(
    @Json(name = "complaint_id") val complaintId: String,
    @Json(name = "user_id") val userId: String
)

@JsonClass(generateAdapter = true)
data class AssignmentDto(
    val id: String,
    @Json(name = "complaint_id") val complaintId: String,
    @Json(name = "staff_id") val staffId: String,
    @Json(name = "assigned_by") val assignedBy: String,
    @Json(name = "priority_override") val priorityOverride: String? = null,
    @Json(name = "due_date") val dueDate: String? = null,
    val notes: String? = null,
    val status: String = "active",
    @Json(name = "assigned_at") val assignedAt: String? = null,
    @Json(name = "completed_at") val completedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateAssignmentRequest(
    @Json(name = "complaint_id") val complaintId: String,
    @Json(name = "staff_id") val staffId: String,
    @Json(name = "assigned_by") val assignedBy: String,
    @Json(name = "priority_override") val priorityOverride: String? = null,
    val notes: String? = null
)

@JsonClass(generateAdapter = true)
data class UpdateAssignmentStatusRequest(
    val status: String,
    @Json(name = "completed_at") val completedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ComplaintUpdateDto(
    val id: String,
    @Json(name = "complaint_id") val complaintId: String,
    @Json(name = "actor_id") val actorId: String,
    @Json(name = "actor_role") val actorRole: String,
    @Json(name = "previous_status") val previousStatus: String? = null,
    @Json(name = "new_status") val newStatus: String,
    val note: String,
    @Json(name = "attachment_url") val attachmentUrl: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateComplaintUpdateRequest(
    @Json(name = "complaint_id") val complaintId: String,
    @Json(name = "actor_id") val actorId: String,
    @Json(name = "actor_role") val actorRole: String,
    @Json(name = "previous_status") val previousStatus: String? = null,
    @Json(name = "new_status") val newStatus: String,
    val note: String,
    @Json(name = "attachment_url") val attachmentUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "complaint_id") val complaintId: String? = null,
    val title: String,
    val message: String,
    val type: String = "status_update",
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MarkNotificationReadRequest(
    @Json(name = "is_read") val isRead: Boolean = true
)

@JsonClass(generateAdapter = true)
data class UpdateStaffApprovalRequest(
    @Json(name = "approval_status") val approvalStatus: String
)

// ============================================================================
// AI Analysis Models (Gemini + Offline Fallback)
// ============================================================================

data class AiTriageResult(
    val suggestedCategory: ComplaintCategory,
    val suggestedPriority: ComplaintPriority,
    val confidence: Double,
    val summary: String,
    val similarMatches: List<SimilarityMatch>,
    val source: AiSource
)

data class SimilarityMatch(
    val complaintId: String,
    val ticketCode: String,
    val title: String,
    val location: String,
    val status: ComplaintStatus,
    val similarityScore: Double,
    val reason: String
)

data class SimilarityCluster(
    val primaryComplaint: ComplaintDto,
    val relatedComplaints: List<SimilarityMatch>,
    val summary: String,
    val source: AiSource
)

enum class AiSource(val badgeLabel: String) {
    GEMINI_CLOUD("Gemini AI Live"),
    OFFLINE_FALLBACK("Offline Smart Engine")
}

// ============================================================================
// Session State
// ============================================================================

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val role: UserRole
)
