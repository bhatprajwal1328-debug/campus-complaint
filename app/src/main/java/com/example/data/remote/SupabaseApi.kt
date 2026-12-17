package com.example.data.remote

import com.example.data.model.AssignmentDto
import com.example.data.model.AuthRefreshRequest
import com.example.data.model.AuthSessionResponse
import com.example.data.model.AuthSignInRequest
import com.example.data.model.AuthSignUpRequest
import com.example.data.model.AuthUserDto
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintUpdateDto
import com.example.data.model.CreateAssignmentRequest
import com.example.data.model.CreateComplaintRequest
import com.example.data.model.CreateComplaintUpdateRequest
import com.example.data.model.LinkDuplicateRequest
import com.example.data.model.MarkNotificationReadRequest
import com.example.data.model.NotificationDto
import com.example.data.model.PublicComplaintDto
import com.example.data.model.StaffProfileDto
import com.example.data.model.StudentEditComplaintRequest
import com.example.data.model.StudentProfileDto
import com.example.data.model.UpdateAssignmentStatusRequest
import com.example.data.model.UpdateComplaintStatusRequest
import com.example.data.model.UpdateStaffApprovalRequest
import com.example.data.model.UpvoteRequest
import com.example.data.model.UserDto
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApi {

    // =========================================================================
    // GoTrue Auth Endpoints
    // =========================================================================

    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: AuthSignUpRequest): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body body: AuthSignInRequest): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(@Body body: AuthRefreshRequest): Response<AuthSessionResponse>

    @POST("auth/v1/logout")
    suspend fun signOut(@Header("Authorization") authHeader: String): Response<Unit>

    @GET("auth/v1/user")
    suspend fun getAuthUser(@Header("Authorization") authHeader: String): Response<AuthUserDto>

    // =========================================================================
    // Users & Profiles (PostgREST)
    // =========================================================================

    @GET("rest/v1/users")
    suspend fun getUsers(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String? = null,
        @Query("role") roleFilter: String? = null,
        @Query("select") select: String = "*"
    ): Response<List<UserDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/users")
    suspend fun upsertUser(
        @Header("Authorization") authHeader: String,
        @Body user: UserDto
    ): Response<List<UserDto>>

    @GET("rest/v1/student_profiles")
    suspend fun getStudentProfile(
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String
    ): Response<List<StudentProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/student_profiles")
    suspend fun upsertStudentProfile(
        @Header("Authorization") authHeader: String,
        @Body profile: StudentProfileDto
    ): Response<List<StudentProfileDto>>

    @GET("rest/v1/staff_profiles")
    suspend fun getStaffProfiles(
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String? = null,
        @Query("approval_status") approvalFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<StaffProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=representation")
    @POST("rest/v1/staff_profiles")
    suspend fun upsertStaffProfile(
        @Header("Authorization") authHeader: String,
        @Body profile: StaffProfileDto
    ): Response<List<StaffProfileDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/staff_profiles")
    suspend fun updateStaffApproval(
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String,
        @Body body: UpdateStaffApprovalRequest
    ): Response<List<StaffProfileDto>>

    // =========================================================================
    // Complaints & Privacy-Safe Public Campus Feed
    // =========================================================================

    @GET("rest/v1/campus_complaints_public")
    suspend fun getCampusPublicFeed(
        @Header("Authorization") authHeader: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<PublicComplaintDto>>

    @GET("rest/v1/complaints")
    suspend fun getComplaints(
        @Header("Authorization") authHeader: String,
        @Query("student_id") studentIdFilter: String? = null,
        @Query("id") idFilter: String? = null,
        @Query("status") statusFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ComplaintDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/complaints")
    suspend fun createComplaint(
        @Header("Authorization") authHeader: String,
        @Body body: CreateComplaintRequest
    ): Response<List<ComplaintDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/complaints")
    suspend fun updateComplaintStatus(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: UpdateComplaintStatusRequest
    ): Response<List<ComplaintDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/complaints")
    suspend fun studentEditComplaint(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: StudentEditComplaintRequest
    ): Response<List<ComplaintDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/complaints")
    suspend fun linkDuplicateComplaint(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: LinkDuplicateRequest
    ): Response<List<ComplaintDto>>

    @Headers("Prefer: resolution=ignore-duplicates,return=representation")
    @POST("rest/v1/complaint_upvotes")
    suspend fun addUpvote(
        @Header("Authorization") authHeader: String,
        @Body body: UpvoteRequest
    ): Response<List<UpvoteRequest>>

    @DELETE("rest/v1/complaint_upvotes")
    suspend fun removeUpvote(
        @Header("Authorization") authHeader: String,
        @Query("complaint_id") complaintIdFilter: String,
        @Query("user_id") userIdFilter: String
    ): Response<Unit>

    // =========================================================================
    // Assignments & Complaint Updates (Progress History)
    // =========================================================================

    @GET("rest/v1/assignments")
    suspend fun getAssignments(
        @Header("Authorization") authHeader: String,
        @Query("staff_id") staffIdFilter: String? = null,
        @Query("complaint_id") complaintIdFilter: String? = null,
        @Query("order") order: String = "assigned_at.desc"
    ): Response<List<AssignmentDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/assignments")
    suspend fun createAssignment(
        @Header("Authorization") authHeader: String,
        @Body body: CreateAssignmentRequest
    ): Response<List<AssignmentDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/assignments")
    suspend fun updateAssignmentStatus(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: UpdateAssignmentStatusRequest
    ): Response<List<AssignmentDto>>

    @GET("rest/v1/complaint_updates")
    suspend fun getComplaintUpdates(
        @Header("Authorization") authHeader: String,
        @Query("complaint_id") complaintIdFilter: String,
        @Query("order") order: String = "created_at.asc"
    ): Response<List<ComplaintUpdateDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/complaint_updates")
    suspend fun createComplaintUpdate(
        @Header("Authorization") authHeader: String,
        @Body body: CreateComplaintUpdateRequest
    ): Response<List<ComplaintUpdateDto>>

    // =========================================================================
    // Notifications
    // =========================================================================

    @GET("rest/v1/notifications")
    suspend fun getNotifications(
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<NotificationDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/notifications")
    suspend fun markNotificationRead(
        @Header("Authorization") authHeader: String,
        @Query("id") idFilter: String,
        @Body body: MarkNotificationReadRequest
    ): Response<List<NotificationDto>>

    @Headers("Prefer: return=representation")
    @PATCH("rest/v1/notifications")
    suspend fun markAllNotificationsRead(
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdFilter: String,
        @Body body: MarkNotificationReadRequest
    ): Response<List<NotificationDto>>

    // =========================================================================
    // Supabase Storage Upload
    // =========================================================================

    @Headers("x-upsert: true")
    @POST("storage/v1/object/complaint-images/{objectPath}")
    suspend fun uploadComplaintImage(
        @Header("Authorization") authHeader: String,
        @Path("objectPath", encoded = true) objectPath: String,
        @Header("Content-Type") contentType: String = "image/jpeg",
        @Body fileBody: RequestBody
    ): Response<Unit>
}
