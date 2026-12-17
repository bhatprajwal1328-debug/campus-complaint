package com.example.ui.student

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CampusAiRepository
import com.example.data.model.AiTriageResult
import com.example.data.model.CampusLocations
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintUpdateDto
import com.example.data.model.NotificationDto
import com.example.data.model.PublicComplaintDto
import com.example.data.model.SimilarityMatch
import com.example.data.model.StudentProfileDto
import com.example.data.repository.CampusRepository
import com.example.data.repository.ComplaintStackGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudentTab(val label: String) {
    FEED("Campus Feed"),
    SUBMIT("Report Issue"),
    MY_COMPLAINTS("My Reports")
}

data class StudentUiState(
    val activeTab: StudentTab = StudentTab.FEED,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val profile: StudentProfileDto? = null,
    // Campus Feed (stacked)
    val rawCampusFeed: List<PublicComplaintDto> = emptyList(),
    val searchQuery: String = "",
    val selectedCategoryFilter: String = "All",
    val selectedLocationFilter: String = "All Locations",
    // My Complaints
    val myComplaints: List<ComplaintDto> = emptyList(),
    // Submit Form
    val draftTitle: String = "",
    val draftDescription: String = "",
    val draftCategory: ComplaintCategory = ComplaintCategory.INFRASTRUCTURE,
    val draftLocation: String = CampusLocations.all.first(),
    val draftPriority: ComplaintPriority = ComplaintPriority.MEDIUM,
    val draftPhotoUri: Uri? = null,
    val isAnalyzingAi: Boolean = false,
    val aiTriageResult: AiTriageResult? = null,
    val selectedDuplicateMatch: SimilarityMatch? = null,
    val isSubmitting: Boolean = false,
    // Timeline Sheet
    val timelineTargetTicket: String? = null,
    val timelineTargetTitle: String? = null,
    val timelineTargetStatus: ComplaintStatus = ComplaintStatus.SUBMITTED,
    val timelineUpdates: List<ComplaintUpdateDto> = emptyList(),
    val isLoadingTimeline: Boolean = false,
    // Notifications
    val notifications: List<NotificationDto> = emptyList(),
    val showNotificationsSheet: Boolean = false,
    // Edit Dialog
    val editingComplaint: ComplaintDto? = null
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }
}

class StudentViewModel(
    private val repository: CampusRepository,
    private val aiRepository: CampusAiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentUiState())
    val uiState: StateFlow<StudentUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun selectTab(tab: StudentTab) {
        _uiState.update { it.copy(activeTab = tab, statusBanner = null, errorMessage = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategoryFilter(category: String) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun selectLocationFilter(location: String) {
        _uiState.update { it.copy(selectedLocationFilter = location) }
    }

    fun filteredStackedFeed(): List<ComplaintStackGroup> {
        val state = _uiState.value
        val stackedAll = repository.stackPublicComplaints(state.rawCampusFeed)
        val q = state.searchQuery.trim().lowercase()

        return stackedAll.filter { group ->
            val p = group.primary
            val matchesCategory = state.selectedCategoryFilter == "All" ||
                p.category.equals(state.selectedCategoryFilter, ignoreCase = true)
            val matchesLocation = state.selectedLocationFilter == "All Locations" ||
                p.location.equals(state.selectedLocationFilter, ignoreCase = true)
            val matchesQuery = q.isBlank() ||
                p.title.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.ticketCode.lowercase().contains(q) ||
                p.location.lowercase().contains(q) ||
                group.stackedDuplicates.any {
                    it.title.lowercase().contains(q) || it.ticketCode.lowercase().contains(q)
                }
            matchesCategory && matchesLocation && matchesQuery
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val feedRes = repository.getCampusFeed()
            val mineRes = repository.getMyComplaints()
            val profileRes = repository.getMyStudentProfile()
            val notifRes = repository.getMyNotifications()

            val firstError = listOf(feedRes, mineRes, notifRes)
                .firstOrNull { it.isFailure }
                ?.exceptionOrNull()
                ?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    rawCampusFeed = feedRes.getOrDefault(it.rawCampusFeed),
                    myComplaints = mineRes.getOrDefault(it.myComplaints),
                    profile = profileRes.getOrNull() ?: it.profile,
                    notifications = notifRes.getOrDefault(it.notifications),
                    errorMessage = firstError
                )
            }
        }
    }

    fun toggleUpvote(complaintId: String, currentlyUpvoted: Boolean) {
        viewModelScope.launch {
            // Optimistic UI update
            _uiState.update { state ->
                val updated = state.rawCampusFeed.map { item ->
                    if (item.id == complaintId) {
                        item.copy(
                            hasUpvoted = !currentlyUpvoted,
                            upvoteCount = (item.upvoteCount + if (currentlyUpvoted) -1 else 1).coerceAtLeast(0)
                        )
                    } else item
                }
                state.copy(rawCampusFeed = updated)
            }
            repository.toggleUpvote(complaintId, currentlyUpvoted)
                .onFailure { refreshAll() }
        }
    }

    // Draft form updates
    fun updateDraftTitle(v: String) = _uiState.update { it.copy(draftTitle = v, errorMessage = null) }
    fun updateDraftDescription(v: String) = _uiState.update { it.copy(draftDescription = v, errorMessage = null) }
    fun updateDraftCategory(v: ComplaintCategory) = _uiState.update { it.copy(draftCategory = v) }
    fun updateDraftLocation(v: String) = _uiState.update { it.copy(draftLocation = v) }
    fun updateDraftPriority(v: ComplaintPriority) = _uiState.update { it.copy(draftPriority = v) }
    fun updateDraftPhoto(uri: Uri?) = _uiState.update { it.copy(draftPhotoUri = uri) }
    fun selectDuplicateToStack(match: SimilarityMatch?) = _uiState.update { it.copy(selectedDuplicateMatch = match) }

    fun runAiTriage() {
        val state = _uiState.value
        if (state.draftTitle.trim().length < 4 || state.draftDescription.trim().length < 8) {
            _uiState.update {
                it.copy(errorMessage = "Enter a brief title and description first for AI analysis.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingAi = true, errorMessage = null) }
            val result = aiRepository.analyzeComplaintDraft(
                title = state.draftTitle,
                description = state.draftDescription,
                location = state.draftLocation,
                existingComplaints = state.rawCampusFeed
            )
            _uiState.update {
                it.copy(
                    isAnalyzingAi = false,
                    aiTriageResult = result,
                    draftCategory = result.suggestedCategory,
                    draftPriority = result.suggestedPriority,
                    selectedDuplicateMatch = result.similarMatches.firstOrNull { m -> m.similarityScore >= 0.72 }
                )
            }
        }
    }

    fun submitComplaint(context: Context) {
        val state = _uiState.value
        if (state.draftTitle.trim().length < 5) {
            _uiState.update { it.copy(errorMessage = "Title must be at least 5 characters.") }
            return
        }
        if (state.draftDescription.trim().length < 10) {
            _uiState.update { it.copy(errorMessage = "Description must be at least 10 characters.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            var uploadedUrl: String? = null
            if (state.draftPhotoUri != null) {
                val uploadRes = repository.uploadComplaintImage(context, state.draftPhotoUri)
                if (uploadRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = uploadRes.exceptionOrNull()?.message ?: "Photo upload failed."
                        )
                    }
                    return@launch
                }
                uploadedUrl = uploadRes.getOrNull()
            }

            // Ensure AI metadata is populated even if user submitted directly
            val triage = state.aiTriageResult ?: aiRepository.analyzeComplaintDraft(
                title = state.draftTitle,
                description = state.draftDescription,
                location = state.draftLocation,
                existingComplaints = state.rawCampusFeed
            )

            repository.submitComplaint(
                title = state.draftTitle,
                description = state.draftDescription,
                category = state.draftCategory,
                location = state.draftLocation,
                priority = state.draftPriority,
                imageUrl = uploadedUrl,
                aiSuggestedCategory = triage.suggestedCategory.label,
                aiConfidence = triage.confidence,
                aiSummary = triage.summary,
                duplicateOfId = state.selectedDuplicateMatch?.complaintId,
                similarityScore = state.selectedDuplicateMatch?.similarityScore
            ).onSuccess { created ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        draftTitle = "",
                        draftDescription = "",
                        draftPhotoUri = null,
                        aiTriageResult = null,
                        selectedDuplicateMatch = null,
                        activeTab = if (created.duplicateOfId != null) StudentTab.FEED else StudentTab.MY_COMPLAINTS,
                        statusBanner = if (created.duplicateOfId != null) {
                            "Report ${created.ticketCode} submitted & stacked onto existing issue!"
                        } else {
                            "Complaint ${created.ticketCode} submitted and sent to Campus Administration."
                        }
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = err.message ?: "Submission failed.")
                }
            }
        }
    }

    fun openTimeline(complaintId: String, ticketCode: String, title: String, status: ComplaintStatus) {
        _uiState.update {
            it.copy(
                timelineTargetTicket = ticketCode,
                timelineTargetTitle = title,
                timelineTargetStatus = status,
                timelineUpdates = emptyList(),
                isLoadingTimeline = true
            )
        }
        viewModelScope.launch {
            repository.getComplaintTimeline(complaintId)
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

    fun startEditing(complaint: ComplaintDto) {
        _uiState.update { it.copy(editingComplaint = complaint) }
    }

    fun dismissEditing() {
        _uiState.update { it.copy(editingComplaint = null) }
    }

    fun saveComplaintEdit(
        complaintId: String,
        title: String,
        description: String,
        category: ComplaintCategory,
        location: String
    ) {
        viewModelScope.launch {
            repository.editMyComplaint(complaintId, title, description, category, location)
                .onSuccess {
                    _uiState.update {
                        it.copy(editingComplaint = null, statusBanner = "Complaint details updated.")
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
        }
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
