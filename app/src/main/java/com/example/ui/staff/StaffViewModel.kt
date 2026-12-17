package com.example.ui.staff

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AssignmentDto
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintUpdateDto
import com.example.data.model.NotificationDto
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.StaffProfileDto
import com.example.data.repository.CampusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StaffTab(val label: String) {
    TASKS("Assigned Tasks"),
    HISTORY("Work History"),
    PROFILE("Department Info")
}

data class StaffUiState(
    val activeTab: StaffTab = StaffTab.TASKS,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val staffProfile: StaffProfileDto? = null,
    val assignments: List<AssignmentDto> = emptyList(),
    val assignedComplaints: List<ComplaintDto> = emptyList(),
    val notifications: List<NotificationDto> = emptyList(),
    val showNotificationsSheet: Boolean = false,
    // Update Progress Modal
    val updatingComplaint: ComplaintDto? = null,
    val isSubmittingUpdate: Boolean = false,
    // Timeline Sheet
    val timelineTargetTicket: String? = null,
    val timelineTargetTitle: String? = null,
    val timelineTargetStatus: ComplaintStatus = ComplaintStatus.ASSIGNED,
    val timelineUpdates: List<ComplaintUpdateDto> = emptyList(),
    val isLoadingTimeline: Boolean = false
) {
    val approvalStatus: StaffApprovalStatus
        get() = StaffApprovalStatus.fromDb(staffProfile?.approvalStatus)

    val activeTasks: List<ComplaintDto>
        get() = assignedComplaints.filter {
            val st = ComplaintStatus.fromDb(it.status)
            st == ComplaintStatus.ASSIGNED || st == ComplaintStatus.IN_PROGRESS
        }.sortedByDescending { priorityRank(ComplaintPriority.fromDb(it.priority)) }

    val workHistory: List<ComplaintDto>
        get() = assignedComplaints.filter {
            val st = ComplaintStatus.fromDb(it.status)
            st == ComplaintStatus.RESOLVED || st == ComplaintStatus.VERIFIED
        }

    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }

    private fun priorityRank(p: ComplaintPriority): Int = when (p) {
        ComplaintPriority.URGENT -> 4
        ComplaintPriority.HIGH -> 3
        ComplaintPriority.MEDIUM -> 2
        ComplaintPriority.LOW -> 1
    }
}

class StaffViewModel(
    private val repository: CampusRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun selectTab(tab: StaffTab) {
        _uiState.update { it.copy(activeTab = tab, statusBanner = null, errorMessage = null) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val profileRes = repository.getMyStaffProfile()
            val assignRes = repository.getMyAssignments()
            val complaintsRes = repository.getMyAssignedComplaints()
            val notifRes = repository.getMyNotifications()

            val firstError = listOf(profileRes, assignRes, complaintsRes, notifRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    staffProfile = profileRes.getOrNull() ?: it.staffProfile,
                    assignments = assignRes.getOrDefault(it.assignments),
                    assignedComplaints = complaintsRes.getOrDefault(it.assignedComplaints),
                    notifications = notifRes.getOrDefault(it.notifications),
                    errorMessage = firstError
                )
            }
        }
    }

    fun openUpdateDialog(complaint: ComplaintDto) {
        _uiState.update { it.copy(updatingComplaint = complaint) }
    }

    fun closeUpdateDialog() {
        _uiState.update { it.copy(updatingComplaint = null) }
    }

    fun submitProgressUpdate(
        context: Context,
        complaint: ComplaintDto,
        newStatus: ComplaintStatus,
        note: String,
        proofPhotoUri: Uri?
    ) {
        if (note.trim().length < 5) {
            _uiState.update { it.copy(errorMessage = "Please enter a brief work progress note.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingUpdate = true, errorMessage = null) }

            var uploadedUrl: String? = null
            if (proofPhotoUri != null) {
                val uploadRes = repository.uploadComplaintImage(context, proofPhotoUri)
                if (uploadRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmittingUpdate = false,
                            errorMessage = uploadRes.exceptionOrNull()?.message ?: "Proof upload failed."
                        )
                    }
                    return@launch
                }
                uploadedUrl = uploadRes.getOrNull()
            }

            val assignmentId = _uiState.value.assignments
                .firstOrNull { it.complaintId == complaint.id && it.status != "reassigned" }
                ?.id

            repository.staffUpdateTaskProgress(
                complaintId = complaint.id,
                assignmentId = assignmentId,
                previousStatus = ComplaintStatus.fromDb(complaint.status),
                newStatus = newStatus,
                note = note,
                proofImageUrl = uploadedUrl
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmittingUpdate = false,
                        updatingComplaint = null,
                        statusBanner = if (newStatus == ComplaintStatus.RESOLVED) {
                            "${complaint.ticketCode} marked Resolved. Awaiting administrator verification."
                        } else {
                            "${complaint.ticketCode} updated to ${newStatus.label}."
                        }
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingUpdate = false,
                        errorMessage = err.message ?: "Update failed."
                    )
                }
            }
        }
    }

    fun openTimeline(complaint: ComplaintDto) {
        _uiState.update {
            it.copy(
                timelineTargetTicket = complaint.ticketCode,
                timelineTargetTitle = complaint.title,
                timelineTargetStatus = ComplaintStatus.fromDb(complaint.status),
                timelineUpdates = emptyList(),
                isLoadingTimeline = true
            )
        }
        viewModelScope.launch {
            repository.getComplaintTimeline(complaint.id)
                .onSuccess { updates ->
                    _uiState.update { it.copy(isLoadingTimeline = false, timelineUpdates = updates) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingTimeline = false) }
                }
        }
    }

    fun closeTimeline() {
        _uiState.update { it.copy(timelineTargetTicket = null) }
    }

    fun toggleNotificationsSheet(show: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = show) }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id).onSuccess { refreshAll() }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead().onSuccess { refreshAll() }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null) }
    }
}
