package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.local.SessionStore
import com.example.data.model.AssignmentDto
import com.example.data.model.AuthRefreshRequest
import com.example.data.model.AuthSignInRequest
import com.example.data.model.AuthSignUpRequest
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintUpdateDto
import com.example.data.model.CreateAssignmentRequest
import com.example.data.model.CreateComplaintRequest
import com.example.data.model.CreateComplaintUpdateRequest
import com.example.data.model.LinkDuplicateRequest
import com.example.data.model.MarkNotificationReadRequest
import com.example.data.model.NotificationDto
import com.example.data.model.PublicComplaintDto
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.StaffDirectoryItem
import com.example.data.model.StaffProfileDto
import com.example.data.model.StudentEditComplaintRequest
import com.example.data.model.StudentProfileDto
import com.example.data.model.UpdateAssignmentStatusRequest
import com.example.data.model.UpdateComplaintStatusRequest
import com.example.data.model.UpdateStaffApprovalRequest
import com.example.data.model.UpvoteRequest
import com.example.data.model.UserDto
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.ByteArrayOutputStream
import java.util.UUID

sealed interface AuthOutcome {
    data class Authenticated(
        val session: UserSession,
        val staffApprovalStatus: StaffApprovalStatus? = null
    ) : AuthOutcome

    data class EmailVerificationPending(val email: String) : AuthOutcome
}

data class ComplaintStackGroup(
    val primary: PublicComplaintDto,
    val stackedDuplicates: List<PublicComplaintDto>
) {
    val totalReportsCount: Int get() = 1 + stackedDuplicates.size
    val combinedUpvotes: Int get() = primary.upvoteCount + stackedDuplicates.sumOf { it.upvoteCount }
}

data class AdminComplaintStackGroup(
    val primary: ComplaintDto,
    val stackedDuplicates: List<ComplaintDto>
) {
    val totalReportsCount: Int get() = 1 + stackedDuplicates.size
    val combinedUpvotes: Int get() = primary.upvoteCount + stackedDuplicates.sumOf { it.upvoteCount }
}

class CampusRepository(
    private val sessionStore: SessionStore
) {
    private val api = SupabaseClientProvider.api

    val sessionFlow: Flow<UserSession?> = sessionStore.sessionFlow

    fun isSupabaseConfigured(): Boolean = SupabaseConfig.isConfigured

    private fun requireConfigured(): Result<Unit> {
        return if (!SupabaseConfig.isConfigured) {
            Result.failure(
                IllegalStateException(
                    "Supabase is not configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets and execute supabase/schema.sql in Supabase."
                )
            )
        } else {
            Result.success(Unit)
        }
    }

    private suspend fun <T> withAuth(
        block: suspend (authHeader: String, session: UserSession) -> Response<T>
    ): Result<T> {
        requireConfigured().onFailure { return Result.failure(it) }
        val session = sessionStore.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))

        return try {
            var response = block("Bearer ${session.accessToken}", session)
            if (response.code() == 401 && session.refreshToken.isNotBlank()) {
                val refreshed = refreshAccessToken(session)
                if (refreshed != null) {
                    response = block("Bearer ${refreshed.accessToken}", refreshed)
                }
            }
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(body)
                } else {
                    @Suppress("UNCHECKED_CAST")
                    Result.success(Unit as T)
                }
            } else {
                Result.failure(IllegalStateException(SupabaseClientProvider.parseError(response)))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network request failed."))
        }
    }

    private suspend fun refreshAccessToken(current: UserSession): UserSession? {
        return try {
            val resp = api.refreshSession(AuthRefreshRequest(current.refreshToken))
            val body = resp.body()
            if (resp.isSuccessful && body?.accessToken != null) {
                val updated = current.copy(
                    accessToken = body.accessToken,
                    refreshToken = body.refreshToken ?: current.refreshToken
                )
                sessionStore.saveSession(updated)
                updated
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    // =========================================================================
    // Authentication & Profiles
    // =========================================================================

    suspend fun signIn(
        email: String,
        password: String,
        selectedRole: UserRole? = null
    ): Result<AuthOutcome> = withContext(Dispatchers.IO) {
        requireConfigured().onFailure { return@withContext Result.failure(it) }
        try {
            val resp = api.signInWithPassword(AuthSignInRequest(email.trim(), password))
            if (!resp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(resp))
                )
            }
            val body = resp.body()
            val token = body?.accessToken
            val userId = body?.user?.id
            if (token.isNullOrBlank() || userId.isNullOrBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Unable to establish Supabase session.")
                )
            }

            val authHeader = "Bearer $token"
            val usersResp = api.getUsers(authHeader = authHeader, idFilter = "eq.$userId")
            val userRecord = usersResp.body()?.firstOrNull()
                ?: return@withContext Result.failure(
                    IllegalStateException("User profile not found in database. Please complete registration.")
                )

            val actualRole = UserRole.fromDb(userRecord.role)
            if (selectedRole != null && actualRole != selectedRole) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "This account is registered as ${actualRole.label}. Please switch to the ${actualRole.label} role card."
                    )
                )
            }

            var staffStatus: StaffApprovalStatus? = null
            if (actualRole == UserRole.STAFF) {
                val staffResp = api.getStaffProfiles(
                    authHeader = authHeader,
                    userIdFilter = "eq.$userId"
                )
                val staffProfile = staffResp.body()?.firstOrNull()
                staffStatus = StaffApprovalStatus.fromDb(staffProfile?.approvalStatus)
            }

            val session = UserSession(
                accessToken = token,
                refreshToken = body.refreshToken.orEmpty(),
                userId = userId,
                email = userRecord.email,
                fullName = userRecord.fullName,
                role = actualRole
            )
            sessionStore.saveSession(session)
            Result.success(AuthOutcome.Authenticated(session, staffStatus))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign in failed."))
        }
    }

    suspend fun registerStudent(
        email: String,
        password: String,
        fullName: String,
        studentIdNumber: String,
        department: String,
        yearOfStudy: Int,
        campusBlock: String,
        phoneNumber: String
    ): Result<AuthOutcome> = withContext(Dispatchers.IO) {
        requireConfigured().onFailure { return@withContext Result.failure(it) }
        try {
            val cleanEmail = email.trim()
            val signUpResp = api.signUp(
                AuthSignUpRequest(
                    email = cleanEmail,
                    password = password,
                    data = mapOf("full_name" to fullName.trim(), "role" to UserRole.STUDENT.dbValue)
                )
            )
            if (!signUpResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(signUpResp))
                )
            }
            val auth = signUpResp.body()
            val token = auth?.accessToken
            val userId = auth?.user?.id

            if (token.isNullOrBlank() || userId.isNullOrBlank()) {
                return@withContext Result.success(AuthOutcome.EmailVerificationPending(cleanEmail))
            }

            val authHeader = "Bearer $token"
            val userInsert = api.upsertUser(
                authHeader,
                UserDto(
                    id = userId,
                    email = cleanEmail,
                    fullName = fullName.trim(),
                    role = UserRole.STUDENT.dbValue
                )
            )
            if (!userInsert.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(userInsert))
                )
            }

            val studentInsert = api.upsertStudentProfile(
                authHeader,
                StudentProfileDto(
                    userId = userId,
                    studentIdNumber = studentIdNumber.trim(),
                    department = department.trim(),
                    yearOfStudy = yearOfStudy,
                    campusBlock = campusBlock.trim().ifBlank { null },
                    phoneNumber = phoneNumber.trim().ifBlank { null }
                )
            )
            if (!studentInsert.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(studentInsert))
                )
            }

            val session = UserSession(
                accessToken = token,
                refreshToken = auth.refreshToken.orEmpty(),
                userId = userId,
                email = cleanEmail,
                fullName = fullName.trim(),
                role = UserRole.STUDENT
            )
            sessionStore.saveSession(session)
            Result.success(AuthOutcome.Authenticated(session))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Registration failed."))
        }
    }

    suspend fun registerStaff(
        email: String,
        password: String,
        fullName: String,
        employeeId: String,
        department: String,
        expertiseAreas: List<String>
    ): Result<AuthOutcome> = withContext(Dispatchers.IO) {
        requireConfigured().onFailure { return@withContext Result.failure(it) }
        try {
            val cleanEmail = email.trim()
            val signUpResp = api.signUp(
                AuthSignUpRequest(
                    email = cleanEmail,
                    password = password,
                    data = mapOf("full_name" to fullName.trim(), "role" to UserRole.STAFF.dbValue)
                )
            )
            if (!signUpResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(signUpResp))
                )
            }
            val auth = signUpResp.body()
            val token = auth?.accessToken
            val userId = auth?.user?.id

            if (token.isNullOrBlank() || userId.isNullOrBlank()) {
                return@withContext Result.success(AuthOutcome.EmailVerificationPending(cleanEmail))
            }

            val authHeader = "Bearer $token"
            val userInsert = api.upsertUser(
                authHeader,
                UserDto(
                    id = userId,
                    email = cleanEmail,
                    fullName = fullName.trim(),
                    role = UserRole.STAFF.dbValue
                )
            )
            if (!userInsert.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(userInsert))
                )
            }

            val staffInsert = api.upsertStaffProfile(
                authHeader,
                StaffProfileDto(
                    userId = userId,
                    employeeId = employeeId.trim(),
                    department = department.trim(),
                    expertiseAreas = expertiseAreas,
                    approvalStatus = StaffApprovalStatus.PENDING.dbValue
                )
            )
            if (!staffInsert.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(staffInsert))
                )
            }

            val session = UserSession(
                accessToken = token,
                refreshToken = auth.refreshToken.orEmpty(),
                userId = userId,
                email = cleanEmail,
                fullName = fullName.trim(),
                role = UserRole.STAFF
            )
            sessionStore.saveSession(session)
            Result.success(AuthOutcome.Authenticated(session, StaffApprovalStatus.PENDING))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Staff registration failed."))
        }
    }

    suspend fun registerAdmin(
        email: String,
        password: String,
        fullName: String
    ): Result<AuthOutcome> = withContext(Dispatchers.IO) {
        requireConfigured().onFailure { return@withContext Result.failure(it) }
        try {
            val cleanEmail = email.trim()
            val signUpResp = api.signUp(
                AuthSignUpRequest(
                    email = cleanEmail,
                    password = password,
                    data = mapOf("full_name" to fullName.trim(), "role" to UserRole.ADMIN.dbValue)
                )
            )
            if (!signUpResp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(signUpResp))
                )
            }
            val auth = signUpResp.body()
            val token = auth?.accessToken
            val userId = auth?.user?.id

            if (token.isNullOrBlank() || userId.isNullOrBlank()) {
                return@withContext Result.success(AuthOutcome.EmailVerificationPending(cleanEmail))
            }

            val authHeader = "Bearer $token"
            val userInsert = api.upsertUser(
                authHeader,
                UserDto(
                    id = userId,
                    email = cleanEmail,
                    fullName = fullName.trim(),
                    role = UserRole.ADMIN.dbValue
                )
            )
            if (!userInsert.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException(SupabaseClientProvider.parseError(userInsert))
                )
            }

            val session = UserSession(
                accessToken = token,
                refreshToken = auth.refreshToken.orEmpty(),
                userId = userId,
                email = cleanEmail,
                fullName = fullName.trim(),
                role = UserRole.ADMIN
            )
            sessionStore.saveSession(session)
            Result.success(AuthOutcome.Authenticated(session))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Admin registration failed."))
        }
    }

    suspend fun signOut(): Unit = withContext(Dispatchers.IO) {
        val session = sessionStore.getCurrentSession()
        if (session != null && SupabaseConfig.isConfigured) {
            try {
                api.signOut("Bearer ${session.accessToken}")
            } catch (_: Exception) {
            }
        }
        sessionStore.clearSession()
    }

    suspend fun getMyStudentProfile(): Result<StudentProfileDto?> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.getStudentProfile(authHeader, "eq.${session.userId}")
        }.map { it.firstOrNull() }
    }

    suspend fun getMyStaffProfile(): Result<StaffProfileDto?> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.getStaffProfiles(authHeader, userIdFilter = "eq.${session.userId}")
        }.map { it.firstOrNull() }
    }

    // =========================================================================
    // Complaint Stacking Helper (Stacks duplicates onto primary parent)
    // =========================================================================

    fun stackPublicComplaints(complaints: List<PublicComplaintDto>): List<ComplaintStackGroup> {
        val byId = complaints.associateBy { it.id }
        val childrenByParent = mutableMapOf<String, MutableList<PublicComplaintDto>>()
        val topLevel = mutableListOf<PublicComplaintDto>()

        for (item in complaints) {
            val parentId = item.duplicateOfId
            if (parentId != null && parentId != item.id && byId.containsKey(parentId)) {
                childrenByParent.getOrPut(parentId) { mutableListOf() }.add(item)
            } else {
                topLevel.add(item)
            }
        }

        return topLevel.map { primary ->
            ComplaintStackGroup(
                primary = primary,
                stackedDuplicates = childrenByParent[primary.id].orEmpty()
            )
        }
    }

    fun stackAdminComplaints(complaints: List<ComplaintDto>): List<AdminComplaintStackGroup> {
        val byId = complaints.associateBy { it.id }
        val childrenByParent = mutableMapOf<String, MutableList<ComplaintDto>>()
        val topLevel = mutableListOf<ComplaintDto>()

        for (item in complaints) {
            val parentId = item.duplicateOfId
            if (parentId != null && parentId != item.id && byId.containsKey(parentId)) {
                childrenByParent.getOrPut(parentId) { mutableListOf() }.add(item)
            } else {
                topLevel.add(item)
            }
        }

        return topLevel.map { primary ->
            AdminComplaintStackGroup(
                primary = primary,
                stackedDuplicates = childrenByParent[primary.id].orEmpty()
            )
        }
    }

    // =========================================================================
    // Student & Public Feed Operations
    // =========================================================================

    suspend fun getCampusFeed(): Result<List<PublicComplaintDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.getCampusPublicFeed(authHeader)
        }
    }

    suspend fun getMyComplaints(): Result<List<ComplaintDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.getComplaints(authHeader, studentIdFilter = "eq.${session.userId}")
        }
    }

    suspend fun uploadComplaintImage(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            requireConfigured().onFailure { return@withContext Result.failure(it) }
            val session = sessionStore.getCurrentSession()
                ?: return@withContext Result.failure(IllegalStateException("Not signed in."))

            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val bitmap = BitmapFactory.decodeStream(input)
                        ?: return@withContext Result.failure(IllegalStateException("Could not decode selected image."))
                    val maxDim = 1280
                    val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                        Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * ratio).toInt().coerceAtLeast(1),
                            (bitmap.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        bitmap
                    }
                    ByteArrayOutputStream().use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        out.toByteArray()
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected image."))

                val objectPath = "${session.userId}/${UUID.randomUUID()}.jpg"
                val requestBody = bytes.toRequestBody("image/jpeg".toMediaType())

                val uploadResult = withAuth { authHeader, _ ->
                    api.uploadComplaintImage(
                        authHeader = authHeader,
                        objectPath = objectPath,
                        contentType = "image/jpeg",
                        fileBody = requestBody
                    )
                }
                uploadResult.map {
                    SupabaseConfig.publicStorageUrl("complaint-images", objectPath)
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.localizedMessage ?: "Image upload failed."))
            }
        }

    suspend fun submitComplaint(
        title: String,
        description: String,
        category: ComplaintCategory,
        location: String,
        priority: ComplaintPriority,
        imageUrl: String?,
        aiSuggestedCategory: String?,
        aiConfidence: Double?,
        aiSummary: String?,
        duplicateOfId: String?,
        similarityScore: Double?
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.createComplaint(
                authHeader,
                CreateComplaintRequest(
                    studentId = session.userId,
                    title = title.trim(),
                    description = description.trim(),
                    category = category.label,
                    location = location,
                    priority = priority.dbValue,
                    imageUrl = imageUrl,
                    aiSuggestedCategory = aiSuggestedCategory,
                    aiConfidence = aiConfidence,
                    aiSummary = aiSummary,
                    duplicateOfId = duplicateOfId,
                    similarityScore = similarityScore
                )
            )
        }.mapCatching { list ->
            list.firstOrNull() ?: throw IllegalStateException("Complaint creation returned empty response.")
        }
    }

    suspend fun editMyComplaint(
        complaintId: String,
        title: String,
        description: String,
        category: ComplaintCategory,
        location: String
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.studentEditComplaint(
                authHeader = authHeader,
                idFilter = "eq.$complaintId",
                body = StudentEditComplaintRequest(
                    title = title.trim(),
                    description = description.trim(),
                    category = category.label,
                    location = location
                )
            )
        }.mapCatching {
            it.firstOrNull() ?: throw IllegalStateException("Could not update complaint.")
        }
    }

    suspend fun toggleUpvote(complaintId: String, currentlyUpvoted: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            withAuth { authHeader, session ->
                if (currentlyUpvoted) {
                    api.removeUpvote(
                        authHeader = authHeader,
                        complaintIdFilter = "eq.$complaintId",
                        userIdFilter = "eq.${session.userId}"
                    )
                } else {
                    @Suppress("UNCHECKED_CAST")
                    api.addUpvote(
                        authHeader = authHeader,
                        body = UpvoteRequest(complaintId, session.userId)
                    ) as Response<Unit>
                }
            }
        }

    suspend fun getComplaintTimeline(complaintId: String): Result<List<ComplaintUpdateDto>> =
        withContext(Dispatchers.IO) {
            withAuth { authHeader, _ ->
                api.getComplaintUpdates(authHeader, complaintIdFilter = "eq.$complaintId")
            }
        }

    // =========================================================================
    // Admin Operations
    // =========================================================================

    suspend fun getAllComplaintsAdmin(): Result<List<ComplaintDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.getComplaints(authHeader)
        }
    }

    suspend fun getAllStaffDirectory(): Result<List<StaffDirectoryItem>> =
        withContext(Dispatchers.IO) {
            val usersResult = withAuth { authHeader, _ ->
                api.getUsers(authHeader = authHeader, roleFilter = "eq.staff")
            }
            val users = usersResult.getOrElse { return@withContext Result.failure(it) }

            val profilesResult = withAuth { authHeader, _ ->
                api.getStaffProfiles(authHeader = authHeader)
            }
            val profiles = profilesResult.getOrElse { return@withContext Result.failure(it) }
            val profileMap = profiles.associateBy { it.userId }

            val combined = users.mapNotNull { u ->
                profileMap[u.id]?.let { p -> StaffDirectoryItem(user = u, profile = p) }
            }
            Result.success(combined)
        }

    suspend fun updateStaffApproval(
        staffUserId: String,
        newStatus: StaffApprovalStatus
    ): Result<StaffProfileDto> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.updateStaffApproval(
                authHeader = authHeader,
                userIdFilter = "eq.$staffUserId",
                body = UpdateStaffApprovalRequest(newStatus.dbValue)
            )
        }.mapCatching {
            it.firstOrNull() ?: throw IllegalStateException("Staff profile not found.")
        }
    }

    suspend fun assignComplaintToStaff(
        complaintId: String,
        staffId: String,
        priorityOverride: ComplaintPriority?,
        notes: String
    ): Result<AssignmentDto> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.createAssignment(
                authHeader = authHeader,
                body = CreateAssignmentRequest(
                    complaintId = complaintId,
                    staffId = staffId,
                    assignedBy = session.userId,
                    priorityOverride = priorityOverride?.dbValue,
                    notes = notes.trim().ifBlank { null }
                )
            )
        }.mapCatching {
            it.firstOrNull() ?: throw IllegalStateException("Assignment creation failed.")
        }
    }

    suspend fun adminVerifyComplaintResolution(
        complaintId: String,
        previousStatus: ComplaintStatus,
        verificationNote: String
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        val statusRes = withAuth { authHeader, _ ->
            api.updateComplaintStatus(
                authHeader = authHeader,
                idFilter = "eq.$complaintId",
                body = UpdateComplaintStatusRequest(ComplaintStatus.VERIFIED.dbValue)
            )
        }
        val updated = statusRes.getOrElse { return@withContext Result.failure(it) }.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Complaint not found."))

        withAuth { authHeader, session ->
            api.createComplaintUpdate(
                authHeader = authHeader,
                body = CreateComplaintUpdateRequest(
                    complaintId = complaintId,
                    actorId = session.userId,
                    actorRole = UserRole.ADMIN.dbValue,
                    previousStatus = previousStatus.dbValue,
                    newStatus = ComplaintStatus.VERIFIED.dbValue,
                    note = verificationNote.trim().ifBlank { "Administrator verified final resolution." }
                )
            )
        }
        Result.success(updated)
    }

    suspend fun adminUpdateComplaintStatus(
        complaintId: String,
        previousStatus: ComplaintStatus,
        newStatus: ComplaintStatus,
        note: String
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        val statusRes = withAuth { authHeader, _ ->
            api.updateComplaintStatus(
                authHeader = authHeader,
                idFilter = "eq.$complaintId",
                body = UpdateComplaintStatusRequest(newStatus.dbValue)
            )
        }
        val updated = statusRes.getOrElse { return@withContext Result.failure(it) }.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Complaint not found."))

        withAuth { authHeader, session ->
            api.createComplaintUpdate(
                authHeader = authHeader,
                body = CreateComplaintUpdateRequest(
                    complaintId = complaintId,
                    actorId = session.userId,
                    actorRole = UserRole.ADMIN.dbValue,
                    previousStatus = previousStatus.dbValue,
                    newStatus = newStatus.dbValue,
                    note = note.trim().ifBlank { "Status updated by administrator." }
                )
            )
        }
        Result.success(updated)
    }

    suspend fun stackDuplicateComplaint(
        duplicateComplaintId: String,
        primaryComplaintId: String,
        similarityScore: Double
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.linkDuplicateComplaint(
                authHeader = authHeader,
                idFilter = "eq.$duplicateComplaintId",
                body = LinkDuplicateRequest(
                    duplicateOfId = primaryComplaintId,
                    similarityScore = similarityScore
                )
            )
        }.mapCatching {
            it.firstOrNull() ?: throw IllegalStateException("Could not stack duplicate complaint.")
        }
    }

    suspend fun getAllAssignments(): Result<List<AssignmentDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            api.getAssignments(authHeader = authHeader)
        }
    }

    // =========================================================================
    // Staff Operations
    // =========================================================================

    suspend fun getMyAssignments(): Result<List<AssignmentDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.getAssignments(authHeader = authHeader, staffIdFilter = "eq.${session.userId}")
        }
    }

    suspend fun getMyAssignedComplaints(): Result<List<ComplaintDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, _ ->
            // RLS ensures approved staff only receive their assigned complaints
            api.getComplaints(authHeader = authHeader)
        }
    }

    suspend fun staffUpdateTaskProgress(
        complaintId: String,
        assignmentId: String?,
        previousStatus: ComplaintStatus,
        newStatus: ComplaintStatus,
        note: String,
        proofImageUrl: String?
    ): Result<ComplaintDto> = withContext(Dispatchers.IO) {
        val statusRes = withAuth { authHeader, _ ->
            api.updateComplaintStatus(
                authHeader = authHeader,
                idFilter = "eq.$complaintId",
                body = UpdateComplaintStatusRequest(newStatus.dbValue)
            )
        }
        val updated = statusRes.getOrElse { return@withContext Result.failure(it) }.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Complaint update failed."))

        withAuth { authHeader, session ->
            api.createComplaintUpdate(
                authHeader = authHeader,
                body = CreateComplaintUpdateRequest(
                    complaintId = complaintId,
                    actorId = session.userId,
                    actorRole = UserRole.STAFF.dbValue,
                    previousStatus = previousStatus.dbValue,
                    newStatus = newStatus.dbValue,
                    note = note.trim(),
                    attachmentUrl = proofImageUrl
                )
            )
        }

        if (assignmentId != null) {
            val assignStatus = when (newStatus) {
                ComplaintStatus.RESOLVED -> "completed"
                ComplaintStatus.IN_PROGRESS -> "in_progress"
                else -> "active"
            }
            withAuth { authHeader, _ ->
                api.updateAssignmentStatus(
                    authHeader = authHeader,
                    idFilter = "eq.$assignmentId",
                    body = UpdateAssignmentStatusRequest(status = assignStatus)
                )
            }
        }

        Result.success(updated)
    }

    // =========================================================================
    // Notifications (All 3 Roles)
    // =========================================================================

    suspend fun getMyNotifications(): Result<List<NotificationDto>> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.getNotifications(authHeader = authHeader, userIdFilter = "eq.${session.userId}")
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            withAuth { authHeader, _ ->
                api.markNotificationRead(
                    authHeader = authHeader,
                    idFilter = "eq.$notificationId",
                    body = MarkNotificationReadRequest(true)
                )
            }.map { Unit }
        }

    suspend fun markAllNotificationsRead(): Result<Unit> = withContext(Dispatchers.IO) {
        withAuth { authHeader, session ->
            api.markAllNotificationsRead(
                authHeader = authHeader,
                userIdFilter = "eq.${session.userId}",
                body = MarkNotificationReadRequest(true)
            )
        }.map { Unit }
    }
}
