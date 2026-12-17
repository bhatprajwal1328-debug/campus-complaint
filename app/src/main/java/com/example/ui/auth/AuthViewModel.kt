package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.repository.AuthOutcome
import com.example.data.repository.CampusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val selectedRole: UserRole = UserRole.STUDENT,
    val isRegisterMode: Boolean = false,
    val email: String = "",
    val password: String = "",
    val fullName: String = "",
    // Student fields
    val studentIdNumber: String = "",
    val studentDepartment: String = "",
    val yearOfStudy: String = "2",
    val campusBlock: String = "",
    val phoneNumber: String = "",
    // Staff fields
    val employeeId: String = "",
    val staffDepartment: String = "",
    val selectedExpertise: Set<String> = setOf("Electrical", "Infrastructure"),
    // Feedback states
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isSupabaseConfigured: Boolean = true
)

class AuthViewModel(
    private val repository: CampusRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isSupabaseConfigured = repository.isSupabaseConfigured())
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun setInitialMode(role: UserRole, register: Boolean) {
        _uiState.update {
            it.copy(
                selectedRole = role,
                isRegisterMode = register,
                errorMessage = null,
                successMessage = null,
                isSupabaseConfigured = repository.isSupabaseConfigured()
            )
        }
    }

    fun selectRole(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role, errorMessage = null, successMessage = null) }
    }

    fun toggleAuthMode(register: Boolean) {
        _uiState.update { it.copy(isRegisterMode = register, errorMessage = null, successMessage = null) }
    }

    fun updateEmail(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun updateFullName(value: String) = _uiState.update { it.copy(fullName = value, errorMessage = null) }
    fun updateStudentId(value: String) = _uiState.update { it.copy(studentIdNumber = value, errorMessage = null) }
    fun updateStudentDepartment(value: String) = _uiState.update { it.copy(studentDepartment = value, errorMessage = null) }
    fun updateYearOfStudy(value: String) = _uiState.update { it.copy(yearOfStudy = value.filter { ch -> ch.isDigit() }.take(1), errorMessage = null) }
    fun updateCampusBlock(value: String) = _uiState.update { it.copy(campusBlock = value, errorMessage = null) }
    fun updatePhoneNumber(value: String) = _uiState.update { it.copy(phoneNumber = value, errorMessage = null) }
    fun updateEmployeeId(value: String) = _uiState.update { it.copy(employeeId = value, errorMessage = null) }
    fun updateStaffDepartment(value: String) = _uiState.update { it.copy(staffDepartment = value, errorMessage = null) }

    fun toggleExpertise(area: String) {
        _uiState.update { state ->
            val updated = state.selectedExpertise.toMutableSet()
            if (area in updated && updated.size > 1) {
                updated.remove(area)
            } else {
                updated.add(area)
            }
            state.copy(selectedExpertise = updated, errorMessage = null)
        }
    }

    fun submit(onAuthenticated: (UserSession, StaffApprovalStatus?) -> Unit) {
        val state = _uiState.value
        val emailTrimmed = state.email.trim()

        if (!emailTrimmed.contains("@") || !emailTrimmed.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid campus email address.") }
            return
        }
        if (state.password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }

        if (!state.isRegisterMode) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
                repository.signIn(emailTrimmed, state.password, state.selectedRole)
                    .onSuccess { outcome ->
                        _uiState.update { it.copy(isLoading = false) }
                        if (outcome is AuthOutcome.Authenticated) {
                            onAuthenticated(outcome.session, outcome.staffApprovalStatus)
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = err.message ?: "Unable to sign in."
                            )
                        }
                    }
            }
            return
        }

        // Registration validation
        if (state.fullName.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Please enter your full name.") }
            return
        }

        when (state.selectedRole) {
            UserRole.STUDENT -> {
                if (state.studentIdNumber.isBlank() || state.studentDepartment.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Student ID and Department are required.") }
                    return
                }
                val year = state.yearOfStudy.toIntOrNull()?.coerceIn(1, 8) ?: 1
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
                    repository.registerStudent(
                        email = emailTrimmed,
                        password = state.password,
                        fullName = state.fullName,
                        studentIdNumber = state.studentIdNumber,
                        department = state.studentDepartment,
                        yearOfStudy = year,
                        campusBlock = state.campusBlock,
                        phoneNumber = state.phoneNumber
                    ).onSuccess { outcome ->
                        handleRegisterOutcome(outcome, onAuthenticated)
                    }.onFailure { err ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                    }
                }
            }

            UserRole.STAFF -> {
                if (state.employeeId.isBlank() || state.staffDepartment.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Employee ID and Department are required.") }
                    return
                }
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
                    repository.registerStaff(
                        email = emailTrimmed,
                        password = state.password,
                        fullName = state.fullName,
                        employeeId = state.employeeId,
                        department = state.staffDepartment,
                        expertiseAreas = state.selectedExpertise.toList()
                    ).onSuccess { outcome ->
                        handleRegisterOutcome(outcome, onAuthenticated)
                    }.onFailure { err ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                    }
                }
            }

            UserRole.ADMIN -> {
                viewModelScope.launch {
                    _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
                    repository.registerAdmin(
                        email = emailTrimmed,
                        password = state.password,
                        fullName = state.fullName
                    ).onSuccess { outcome ->
                        handleRegisterOutcome(outcome, onAuthenticated)
                    }.onFailure { err ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                    }
                }
            }
        }
    }

    private fun handleRegisterOutcome(
        outcome: AuthOutcome,
        onAuthenticated: (UserSession, StaffApprovalStatus?) -> Unit
    ) {
        when (outcome) {
            is AuthOutcome.Authenticated -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = "Account created successfully!"
                    )
                }
                onAuthenticated(outcome.session, outcome.staffApprovalStatus)
            }
            is AuthOutcome.EmailVerificationPending -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRegisterMode = false,
                        successMessage = "Confirmation email sent to ${outcome.email}. Verify your email, then sign in."
                    )
                }
            }
        }
    }
}
