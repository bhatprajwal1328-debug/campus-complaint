package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CampusAiRepository
import com.example.data.model.AssignmentDto
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintUpdateDto
import com.example.data.model.NotificationDto
import com.example.data.model.SimilarityCluster
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.StaffDirectoryItem
import com.example.data.repository.AdminComplaintStackGroup
import com.example.data.repository.CampusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminSection(val label: String) {
    OVERVIEW("Dashboard"),
    COMPLAINTS("Complaints"),
    AI_SIMILARITY("AI Similarity"),
    STAFF_APPROVALS("Staff & Approvals")
}

data class AdminUiState(
    val activeSection: AdminSection = AdminSection.OVERVIEW,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val complaints: List<ComplaintDto> = emptyList(),
    val assignments: List<AssignmentDto> = emptyList(),
    val staffDirectory: List<StaffDirectoryItem> = emptyList(),
    val notifications: List<NotificationDto> = emptyList(),
    val showNotificationsSheet: Boolean = false,
    // Filters
    val searchQuery: String = "",
    val statusFilter: String = "All",
    // Staff Assignment Sheet
    val assigningComplaint: ComplaintDto? = null,
    // Verification Dialog
    val verifyingComplaint: ComplaintDto? = null,
    // AI Similarity
    val isScanningAi: Boolean = false,
    val aiClusters: List<SimilarityCluster> = emptyList(),
    val hasRunAiScan: Boolean = false,
    // Timeline Sheet
    val timelineTargetTicket: String? = null,
    val timelineTargetTitle: String? = null,
    val timelineTargetStatus: ComplaintStatus = ComplaintStatus.SUBMITTED,
    val timelineUpdates: List<ComplaintUpdateDto> = emptyList(),
    val isLoadingTimeline: Boolean = false
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }

    val pendingStaff: List<StaffDirectoryItem>
        get() = staffDirectory.filter { it.profile.approvalStatus == StaffApprovalStatus.PENDING.dbValue }

    val approvedStaff: List<StaffDirectoryItem>
        get() = staffDirectory.filter { it.profile.approvalStatus == StaffApprovalStatus.APPROVED.dbValue }
}

class AdminViewModel(
    private val repository: CampusRepository,
    private val aiRepository: CampusAiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun selectSection(section: AdminSection) {
        _uiState.update { it.copy(activeSection = section, statusBanner = null, errorMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectStatusFilter(status: String) {
        _uiState.update { it.copy(statusFilter = status) }
    }

    fun stackedComplaints(): List<AdminComplaintStackGroup> {
        val state = _uiState.value
        val stacked = repository.stackAdminComplaints(state.complaints)
        val q = state.searchQuery.trim().lowercase()

        return stacked.filter { group ->
            val p = group.primary
            val matchesStatus = state.statusFilter == "All" ||
                p.status.equals(state.statusFilter, ignoreCase = true)
            val matchesQuery = q.isBlank() ||
                p.title.lowercase().contains(q) ||
                p.ticketCode.lowercase().contains(q) ||
                p.location.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val complaintsRes = repository.getAllComplaintsAdmin()
            val assignRes = repository.getAllAssignments()
            val staffRes = repository.getAllStaffDirectory()
            val notifRes = repository.getMyNotifications()

            val firstError = listOf(complaintsRes, assignRes, staffRes, notifRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    complaints = complaintsRes.getOrDefault(it.complaints),
                    assignments = assignRes.getOrDefault(it.assignments),
                    staffDirectory = staffRes.getOrDefault(it.staffDirectory),
                    notifications = notifRes.getOrDefault(it.notifications),
                    errorMessage = firstError
                )
            }
        }
    }

    fun openAssignModal(complaint: ComplaintDto) {
        _uiState.update { it.copy(assigningComplaint = complaint) }
    }

    fun closeAssignModal() {
        _uiState.update { it.copy(assigningComplaint = null) }
    }

    fun assignComplaint(
        complaintId: String,
        staffId: String,
        priorityOverride: ComplaintPriority?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.assignComplaintToStaff(complaintId, staffId, priorityOverride, notes)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            assigningComplaint = null,
                            statusBanner = "Complaint assigned and staff notified."
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(assigningComplaint = null, errorMessage = err.message)
                    }
                }
        }
    }

    fun openVerifyDialog(complaint: ComplaintDto) {
        _uiState.update { it.copy(verifyingComplaint = complaint) }
    }

    fun closeVerifyDialog() {
        _uiState.update { it.copy(verifyingComplaint = null) }
    }

    fun verifyResolution(complaint: ComplaintDto, note: String) {
        viewModelScope.launch {
            repository.adminVerifyComplaintResolution(
                complaintId = complaint.id,
                previousStatus = ComplaintStatus.fromDb(complaint.status),
                verificationNote = note
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        verifyingComplaint = null,
                        statusBanner = "${complaint.ticketCode} marked Verified."
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(verifyingComplaint = null, errorMessage = err.message)
                }
            }
        }
    }

    fun updateComplaintStatus(complaint: ComplaintDto, newStatus: ComplaintStatus, note: String) {
        viewModelScope.launch {
            repository.adminUpdateComplaintStatus(
                complaintId = complaint.id,
                previousStatus = ComplaintStatus.fromDb(complaint.status),
                newStatus = newStatus,
                note = note
            ).onSuccess {
                _uiState.update { it.copy(statusBanner = "${complaint.ticketCode} moved to ${newStatus.label}.") }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun approveOrRejectStaff(staffUserId: String, status: StaffApprovalStatus) {
        viewModelScope.launch {
            repository.updateStaffApproval(staffUserId, status)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusBanner = "Staff registration ${status.label.lowercase()}.")
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
        }
    }

    fun runSimilarityScan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningAi = true, errorMessage = null) }
            val clusters = aiRepository.detectDuplicateClusters(_uiState.value.complaints)
            _uiState.update {
                it.copy(
                    isScanningAi = false,
                    hasRunAiScan = true,
                    aiClusters = clusters
                )
            }
        }
    }

    fun stackDuplicateOntoPrimary(
        duplicateId: String,
        primaryId: String,
        similarityScore: Double
    ) {
        viewModelScope.launch {
            repository.stackDuplicateComplaint(duplicateId, primaryId, similarityScore)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusBanner = "Duplicate report stacked onto primary ticket.")
                    }
                    refreshAll()
                    runSimilarityScan()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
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
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingTimeline = false, timelineUpdates = list) }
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
