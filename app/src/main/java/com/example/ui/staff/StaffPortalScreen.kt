package com.example.ui.staff

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.UserSession
import com.example.ui.components.CampusPulseLogo
import com.example.ui.components.ComplaintTimelineSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.PriorityPill
import com.example.ui.components.StatusPill
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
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

@Composable
fun StaffPortalScreen(
    session: UserSession,
    viewModel: StaffViewModel,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = SlateBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(color = PureWhite, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CampusPulseLogo(subtitle = "Staff • ${session.fullName}")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.refreshAll() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = Navy900)
                            }
                            IconButton(onClick = { viewModel.toggleNotificationsSheet(true) }) {
                                BadgedBox(
                                    badge = {
                                        if (state.unreadNotificationsCount > 0) {
                                            Badge { Text(state.unreadNotificationsCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = Navy900)
                                }
                            }
                            IconButton(onClick = onSignOut) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = Navy900)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail && state.approvalStatus == StaffApprovalStatus.APPROVED) {
                    NavigationBar(
                        containerColor = PureWhite,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        StaffTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                StaffTab.TASKS -> Icons.Rounded.Assignment
                                StaffTab.HISTORY -> Icons.Rounded.History
                                StaffTab.PROFILE -> Icons.Rounded.Badge
                            }
                            NavigationBarItem(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RoyalBlue700,
                                    selectedTextColor = RoyalBlue700,
                                    indicatorColor = RoyalBlue100
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && state.approvalStatus == StaffApprovalStatus.APPROVED) {
                    NavigationRail(containerColor = PureWhite, modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StaffTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                StaffTab.TASKS -> Icons.Rounded.Assignment
                                StaffTab.HISTORY -> Icons.Rounded.History
                                StaffTab.PROFILE -> Icons.Rounded.Badge
                            }
                            NavigationRailItem(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                    ) {
                        StaffBanners(state, viewModel::clearBanner)

                        if (state.isLoading && state.staffProfile == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RoyalBlue700)
                            }
                        } else if (state.approvalStatus != StaffApprovalStatus.APPROVED) {
                            StaffApprovalGate(
                                status = state.approvalStatus,
                                onRefresh = viewModel::refreshAll
                            )
                        } else {
                            when (state.activeTab) {
                                StaffTab.TASKS -> StaffTasksTab(state, viewModel)
                                StaffTab.HISTORY -> StaffHistoryTab(state, viewModel)
                                StaffTab.PROFILE -> StaffProfileTab(session, state)
                            }
                        }
                    }
                }
            }
        }
    }

    state.updatingComplaint?.let { complaint ->
        UpdateTaskStatusDialog(
            complaint = complaint,
            isSubmitting = state.isSubmittingUpdate,
            onDismiss = viewModel::closeUpdateDialog,
            onSubmit = { status, note, uri ->
                viewModel.submitProgressUpdate(context, complaint, status, note, uri)
            }
        )
    }

    if (state.timelineTargetTicket != null) {
        ComplaintTimelineSheet(
            ticketCode = state.timelineTargetTicket.orEmpty(),
            title = state.timelineTargetTitle.orEmpty(),
            currentStatus = state.timelineTargetStatus,
            updates = state.timelineUpdates,
            isLoading = state.isLoadingTimeline,
            onDismiss = viewModel::closeTimeline
        )
    }

    if (state.showNotificationsSheet) {
        NotificationsSheet(
            notifications = state.notifications,
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onDismiss = { viewModel.toggleNotificationsSheet(false) }
        )
    }
}

@Composable
private fun StaffBanners(state: StaffUiState, onDismiss: () -> Unit) {
    state.statusBanner?.let { msg ->
        Surface(
            color = Emerald100,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(msg, style = MaterialTheme.typography.bodySmall, color = EmeraldDarkText, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = EmeraldDarkText)
                }
            }
        }
    }
    state.errorMessage?.let { err ->
        Surface(
            color = Rose100,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(err, style = MaterialTheme.typography.bodySmall, color = RoseDarkText, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = RoseDarkText)
                }
            }
        }
    }
}

@Composable
private fun StaffApprovalGate(
    status: StaffApprovalStatus,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        EmptyStateCard(
            icon = Icons.Rounded.HourglassTop,
            title = if (status == StaffApprovalStatus.PENDING) {
                "Administrator Approval Pending"
            } else {
                "Staff Registration Declined"
            },
            subtitle = if (status == StaffApprovalStatus.PENDING) {
                "Your staff profile has been created in Supabase. An administrator must approve your account before assigned campus tasks are unlocked."
            } else {
                "Your staff account request was declined by an administrator. Contact campus operations for assistance."
            },
            actionLabel = "Check Approval Status",
            onAction = onRefresh
        )
    }
}

@Composable
private fun StaffTasksTab(
    state: StaffUiState,
    viewModel: StaffViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricKpiCard(
                    title = "Active Queue",
                    value = state.activeTasks.size.toString(),
                    subtitle = state.staffProfile?.department ?: "Operations",
                    icon = Icons.Rounded.Assignment,
                    accentColor = RoyalBlue700,
                    modifier = Modifier.weight(1f)
                )
                MetricKpiCard(
                    title = "Completed",
                    value = state.workHistory.size.toString(),
                    subtitle = "Resolved / Verified",
                    icon = Icons.Rounded.CheckCircle,
                    accentColor = Emerald600,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.activeTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Engineering,
                    title = "No active tasks assigned",
                    subtitle = "When a campus administrator dispatches a complaint to you, it will appear here with priority and location details."
                )
            }
        } else {
            items(state.activeTasks, key = { it.id }) { task ->
                StaffTaskCard(
                    complaint = task,
                    onUpdateClick = { viewModel.openUpdateDialog(task) },
                    onTimelineClick = { viewModel.openTimeline(task) }
                )
            }
        }
    }
}

@Composable
private fun StaffTaskCard(
    complaint: ComplaintDto,
    onUpdateClick: (() -> Unit)?,
    onTimelineClick: () -> Unit
) {
    val status = ComplaintStatus.fromDb(complaint.status)
    val priority = ComplaintPriority.fromDb(complaint.priority)
    val progressFraction = when (status) {
        ComplaintStatus.ASSIGNED -> 0.35f
        ComplaintStatus.IN_PROGRESS -> 0.68f
        ComplaintStatus.RESOLVED -> 0.90f
        ComplaintStatus.VERIFIED -> 1.0f
        else -> 0.15f
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = complaint.ticketCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue700
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityPill(priority)
                    StatusPill(status)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(text = complaint.title, style = MaterialTheme.typography.titleMedium, color = Navy900)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${complaint.location} • ${complaint.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateTextSecondary
            )

            if (!complaint.imageUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = complaint.imageUrl,
                    contentDescription = "Complaint attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            // Task Progress Tracker Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Task Progress", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                Text("${(progressFraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = RoyalBlue700)
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progressFraction },
                color = if (status == ComplaintStatus.VERIFIED) Emerald600 else RoyalBlue700,
                trackColor = SlateSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onTimelineClick, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("History")
                }

                if (onUpdateClick != null) {
                    Button(
                        onClick = onUpdateClick,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("staff_update_task_${complaint.id}")
                    ) {
                        Icon(Icons.Rounded.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Progress")
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffHistoryTab(
    state: StaffUiState,
    viewModel: StaffViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Completed Work History",
                style = MaterialTheme.typography.headlineSmall,
                color = Navy900
            )
            Text(
                text = "Tasks marked Resolved are finalized as Verified by Campus Administrators.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
        }

        if (state.workHistory.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No completed tasks yet",
                    subtitle = "Resolved and verified assignments will be archived here."
                )
            }
        } else {
            items(state.workHistory, key = { it.id }) { task ->
                StaffTaskCard(
                    complaint = task,
                    onUpdateClick = null,
                    onTimelineClick = { viewModel.openTimeline(task) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffProfileTab(
    session: UserSession,
    state: StaffUiState
) {
    val profile = state.staffProfile
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(RoyalBlue700),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Engineering, contentDescription = null, tint = PureWhite, modifier = Modifier.size(26.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(session.fullName, style = MaterialTheme.typography.titleLarge, color = Navy900)
                        Text(session.email, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                }
                HorizontalDivider(color = SlateBorder)
                Text(
                    "Employee ID: ${profile?.employeeId ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Navy900
                )
                Text(
                    "Department: ${profile?.department ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Navy900
                )
                Text("Verified Expertise Areas:", style = MaterialTheme.typography.labelLarge, color = Navy900)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (profile?.expertiseAreas ?: emptyList()).forEach { area ->
                        Surface(color = RoyalBlue50, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, RoyalBlue100)) {
                            Text(
                                text = area,
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalBlue700,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateTaskStatusDialog(
    complaint: ComplaintDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ComplaintStatus, String, Uri?) -> Unit
) {
    var selectedStatus by remember {
        mutableStateOf(
            if (complaint.status == ComplaintStatus.ASSIGNED.dbValue) {
                ComplaintStatus.IN_PROGRESS
            } else {
                ComplaintStatus.RESOLVED
            }
        )
    }
    var note by remember { mutableStateOf("") }
    var proofUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) proofUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Update ${complaint.ticketCode}", color = Navy900) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("New Workflow Stage:", style = MaterialTheme.typography.labelMedium, color = Navy900)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (st == ComplaintStatus.RESOLVED) Emerald600 else RoyalBlue700,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Work Progress Notes") },
                    placeholder = { Text("Describe diagnostics, parts replaced, or repair details...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (proofUri == null) "Attach Completion Photo (Optional)" else "Photo Attached")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedStatus, note, proofUri) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text("Save Update")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
