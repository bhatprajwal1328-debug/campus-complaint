package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ComplaintCategory
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.components.CampusPulseLogo
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.theme.Emerald100
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Rose100
import com.example.ui.theme.RoseDarkText
import com.example.ui.theme.RoyalBlue100
import com.example.ui.theme.RoyalBlue50
import com.example.ui.theme.RoyalBlue700
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SlateTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onBackToLanding: () -> Unit,
    onAuthenticated: (UserSession, StaffApprovalStatus?) -> Unit
) {
    BackHandler { onBackToLanding() }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SlateBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToLanding,
                            modifier = Modifier.testTag("auth_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to landing page",
                                tint = Navy900
                            )
                        }
                        CampusPulseLogo()
                    }
                    Text(
                        text = if (state.isRegisterMode) "Create Account" else "Portal Sign In",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalBlue700,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!state.isSupabaseConfigured) {
                    SupabaseSetupBanner(onOpenGuide = {
                        viewModel.updateEmail(state.email)
                    })
                }

                // Role Selection Cards
                Text(
                    text = "Select Your Campus Role",
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy900
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoleSelectionCard(
                        role = UserRole.STUDENT,
                        title = "Student",
                        subtitle = "Report & track",
                        icon = Icons.Rounded.School,
                        selected = state.selectedRole == UserRole.STUDENT,
                        onClick = { viewModel.selectRole(UserRole.STUDENT) },
                        modifier = Modifier.weight(1f)
                    )
                    RoleSelectionCard(
                        role = UserRole.ADMIN,
                        title = "Admin",
                        subtitle = "Manage & verify",
                        icon = Icons.Rounded.AdminPanelSettings,
                        selected = state.selectedRole == UserRole.ADMIN,
                        onClick = { viewModel.selectRole(UserRole.ADMIN) },
                        modifier = Modifier.weight(1f)
                    )
                    RoleSelectionCard(
                        role = UserRole.STAFF,
                        title = "Staff",
                        subtitle = "Resolve tasks",
                        icon = Icons.Rounded.Engineering,
                        selected = state.selectedRole == UserRole.STAFF,
                        onClick = { viewModel.selectRole(UserRole.STAFF) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Mode Switcher (Login <-> Register)
                Surface(
                    color = SlateSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        ModeTab(
                            label = "Sign In",
                            selected = !state.isRegisterMode,
                            onClick = { viewModel.toggleAuthMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_sign_in")
                        )
                        ModeTab(
                            label = "Create Account",
                            selected = state.isRegisterMode,
                            onClick = { viewModel.toggleAuthMode(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_register")
                        )
                    }
                }

                // Form Card with Smooth AnimatedContent
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SlateBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    AnimatedContent(
                        targetState = Pair(state.isRegisterMode, state.selectedRole),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_form_transition"
                    ) { (isRegister, role) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isRegister) {
                                    "Register ${role.label} Account"
                                } else {
                                    "Sign In as ${role.label}"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = Navy900
                            )
                            Text(
                                text = if (isRegister && role == UserRole.STAFF) {
                                    "Staff accounts require administrator approval before viewing assigned complaints."
                                } else if (isRegister) {
                                    "Secured with Supabase Authentication and PostgreSQL Row Level Security."
                                } else {
                                    "Enter your registered campus credentials to continue."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )

                            if (isRegister) {
                                OutlinedTextField(
                                    value = state.fullName,
                                    onValueChange = viewModel::updateFullName,
                                    label = { Text("Full Name") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_full_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = state.email,
                                onValueChange = viewModel::updateEmail,
                                label = { Text("Campus Email") },
                                leadingIcon = { Icon(Icons.Rounded.Mail, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input")
                            )

                            OutlinedTextField(
                                value = state.password,
                                onValueChange = viewModel::updatePassword,
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.testTag("toggle_password_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = if (passwordVisible) {
                                                "Hide password"
                                            } else {
                                                "Show password"
                                            }
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            if (isRegister && role == UserRole.STUDENT) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = state.studentIdNumber,
                                        onValueChange = viewModel::updateStudentId,
                                        label = { Text("Student ID") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.yearOfStudy,
                                        onValueChange = viewModel::updateYearOfStudy,
                                        label = { Text("Year (1-8)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(0.6f)
                                    )
                                }
                                OutlinedTextField(
                                    value = state.studentDepartment,
                                    onValueChange = viewModel::updateStudentDepartment,
                                    label = { Text("Academic Department") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = state.campusBlock,
                                        onValueChange = viewModel::updateCampusBlock,
                                        label = { Text("Hostel / Block") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.phoneNumber,
                                        onValueChange = viewModel::updatePhoneNumber,
                                        label = { Text("Phone (Private)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (isRegister && role == UserRole.STAFF) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = state.employeeId,
                                        onValueChange = viewModel::updateEmployeeId,
                                        label = { Text("Employee ID") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.staffDepartment,
                                        onValueChange = viewModel::updateStaffDepartment,
                                        label = { Text("Department") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text(
                                    text = "Expertise Areas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Navy900
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        ComplaintCategory.ELECTRICAL.label,
                                        ComplaintCategory.PLUMBING.label,
                                        ComplaintCategory.IT_WIFI.label,
                                        ComplaintCategory.INFRASTRUCTURE.label,
                                        ComplaintCategory.SANITATION.label,
                                        ComplaintCategory.SECURITY.label
                                    ).forEach { area ->
                                        val selected = area in state.selectedExpertise
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.toggleExpertise(area) },
                                            label = { Text(area) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoyalBlue100,
                                                selectedLabelColor = RoyalBlue700
                                            )
                                        )
                                    }
                                }
                            }

                            if (!state.errorMessage.isNullOrBlank()) {
                                Surface(
                                    color = Rose100,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = "Error",
                                            tint = RoseDarkText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = state.errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoseDarkText
                                        )
                                    }
                                }
                            }

                            if (!state.successMessage.isNullOrBlank()) {
                                Surface(
                                    color = Emerald100,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Success",
                                            tint = EmeraldDarkText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = state.successMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldDarkText
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = { viewModel.submit(onAuthenticated) },
                                enabled = !state.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_submit_button")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        color = PureWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (isRegister) "Create ${role.label} Account" else "Sign In to ${role.label} Portal",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSelectionCard(
    role: UserRole,
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("role_card_${role.dbValue}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) RoyalBlue50 else PureWhite,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) RoyalBlue700 else SlateBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) RoyalBlue700 else SlateSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) PureWhite else SlateTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) RoyalBlue700 else Navy900
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PureWhite else SlateSurfaceVariant,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Navy900 else SlateMuted
            )
        }
    }
}
