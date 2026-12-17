package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.StaffApprovalStatus
import com.example.data.model.StaffDirectoryItem
import com.example.data.model.UserSession
import com.example.data.repository.AdminComplaintStackGroup
import com.example.ui.components.AiBadge
import com.example.ui.components.CampusPulseLogo
import com.example.ui.components.CategoryBreakdownChart
import com.example.ui.components.ComplaintTimelineSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.PriorityPill
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusVolumeBarChart
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.Indigo100
import com.example.ui.theme.IndigoDarkText
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Rose100
import com.example.ui.theme.Rose600
import com.example.ui.theme.RoseDarkText
import com.example.ui.theme.RoyalBlue100
import com.example.ui.theme.RoyalBlue50
import com.example.ui.theme.RoyalBlue700
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateTextSecondary
import kotlin.math.roundToInt

@Composable
fun AdminPortalScreen(
    session: UserSession,
    viewModel: AdminViewModel,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stacked = remember(state.complaints, state.searchQuery, state.statusFilter) {
        viewModel.stackedComplaints()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showSidebar = maxWidth >= 760.dp

        Scaffold(
            containerColor = SlateBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = PureWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CampusPulseLogo(subtitle = "Admin Console • ${session.fullName}")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.refreshAll() },
                                modifier = Modifier.testTag("admin_refresh_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = Navy900)
                            }
                            IconButton(
                                onClick = { viewModel.toggleNotificationsSheet(true) },
                                modifier = Modifier.testTag("admin_notifications_button")
                            ) {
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
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("admin_logout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = Navy900)
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!showSidebar) {
                    NavigationBar(
                        containerColor = PureWhite,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        AdminSection.entries.forEach { section ->
                            val icon = sectionIcon(section)
                            NavigationBarItem(
                                selected = state.activeSection == section,
                                onClick = { viewModel.selectSection(section) },
                                icon = {
                                    if (section == AdminSection.STAFF_APPROVALS && state.pendingStaff.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text(state.pendingStaff.size.toString()) } }) {
                                            Icon(icon, contentDescription = section.label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = section.label)
                                    }
                                },
                                label = { Text(section.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RoyalBlue700,
                                    selectedTextColor = RoyalBlue700,
                                    indicatorColor = RoyalBlue100
                                ),
                                modifier = Modifier.testTag("admin_nav_${section.name.lowercase()}")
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
                if (showSidebar) {
                    AdminSidebar(
                        activeSection = state.activeSection,
                        pendingApprovalsCount = state.pendingStaff.size,
                        onSelectSection = viewModel::selectSection
                    )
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
                            .widthIn(max = 1080.dp)
                    ) {
                        AdminFeedbackBanners(state, viewModel::clearBanner)

                        when (state.activeSection) {
                            AdminSection.OVERVIEW -> AdminOverviewTab(state, stacked, viewModel)
                            AdminSection.COMPLAINTS -> AdminComplaintsTab(state, stacked, viewModel)
                            AdminSection.AI_SIMILARITY -> AdminAiSimilarityTab(state, viewModel)
                            AdminSection.STAFF_APPROVALS -> AdminStaffApprovalsTab(state, viewModel)
                        }
                    }
                }
            }
        }
    }

    state.assigningComplaint?.let { complaint ->
        AssignStaffDialog(
            complaint = complaint,
            approvedStaff = state.approvedStaff,
            onDismiss = viewModel::closeAssignModal,
            onAssign = { staffId, priority, notes ->
                viewModel.assignComplaint(complaint.id, staffId, priority, notes)
            }
        )
    }

    state.verifyingComplaint?.let { complaint ->
        VerifyResolutionDialog(
            complaint = complaint,
            onDismiss = viewModel::closeVerifyDialog,
            onVerify = { note -> viewModel.verifyResolution(complaint, note) }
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

private fun sectionIcon(section: AdminSection) = when (section) {
    AdminSection.OVERVIEW -> Icons.Rounded.Dashboard
    AdminSection.COMPLAINTS -> Icons.Rounded.ListAlt
    AdminSection.AI_SIMILARITY -> Icons.Rounded.AutoAwesome
    AdminSection.STAFF_APPROVALS -> Icons.Rounded.HowToReg
}

@Composable
private fun AdminSidebar(
    activeSection: AdminSection,
    pendingApprovalsCount: Int,
    onSelectSection: (AdminSection) -> Unit
) {
    Surface(
        color = Navy950,
        modifier = Modifier
            .width(232.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ADMINISTRATION",
                style = MaterialTheme.typography.labelSmall,
                color = RoyalBlue100.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
            AdminSection.entries.forEach { section ->
                val selected = activeSection == section
                Surface(
                    color = if (selected) RoyalBlue700 else Navy950,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectSection(section) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = sectionIcon(section),
                                contentDescription = section.label,
                                tint = if (selected) PureWhite else RoyalBlue100,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = section.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) PureWhite else RoyalBlue100
                            )
                        }
                        if (section == AdminSection.STAFF_APPROVALS && pendingApprovalsCount > 0) {
                            Badge { Text(pendingApprovalsCount.toString()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFeedbackBanners(state: AdminUiState, onDismiss: () -> Unit) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewTab(
    state: AdminUiState,
    stacked: List<AdminComplaintStackGroup>,
    viewModel: AdminViewModel
) {
    val totalCount = state.complaints.size
    val stackedCount = state.complaints.count { it.duplicateOfId != null }
    val awaitingVerifyCount = state.complaints.count { it.status == ComplaintStatus.RESOLVED.dbValue }
    val pendingStaffCount = state.pendingStaff.size

    val categoryCounts = remember(state.complaints) {
        state.complaints.groupingBy { it.category }.eachCount()
    }
    val submittedCount = state.complaints.count {
        it.status == ComplaintStatus.SUBMITTED.dbValue || it.status == ComplaintStatus.UNDER_REVIEW.dbValue
    }
    val inProgressCount = state.complaints.count {
        it.status == ComplaintStatus.ASSIGNED.dbValue || it.status == ComplaintStatus.IN_PROGRESS.dbValue
    }
    val resolvedCount = state.complaints.count { it.status == ComplaintStatus.RESOLVED.dbValue }
    val verifiedCount = state.complaints.count { it.status == ComplaintStatus.VERIFIED.dbValue }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Campus Operations Overview",
                style = MaterialTheme.typography.headlineSmall,
                color = Navy900
            )
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 4
            ) {
                MetricKpiCard(
                    title = "Active Stacks",
                    value = stacked.size.toString(),
                    subtitle = "$totalCount total ($stackedCount stacked)",
                    icon = Icons.Rounded.Layers,
                    accentColor = RoyalBlue700,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp)
                )
                MetricKpiCard(
                    title = "To Verify",
                    value = awaitingVerifyCount.toString(),
                    subtitle = "Staff-resolved tickets",
                    icon = Icons.Rounded.Verified,
                    accentColor = Emerald600,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp)
                )
                MetricKpiCard(
                    title = "In Progress",
                    value = inProgressCount.toString(),
                    subtitle = "${state.approvedStaff.size} active staff",
                    icon = Icons.Rounded.Engineering,
                    accentColor = Amber600,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp)
                )
                MetricKpiCard(
                    title = "Staff Queue",
                    value = pendingStaffCount.toString(),
                    subtitle = "Awaiting approval",
                    icon = Icons.Rounded.HowToReg,
                    accentColor = Rose600,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 150.dp)
                )
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2
            ) {
                CategoryBreakdownChart(
                    categoryCounts = categoryCounts,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 300.dp)
                )
                StatusVolumeBarChart(
                    submittedCount = submittedCount,
                    inProgressCount = inProgressCount,
                    resolvedCount = resolvedCount,
                    verifiedCount = verifiedCount,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 300.dp)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Awaiting Admin Action",
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy900
                )
                TextButton(onClick = { viewModel.selectSection(AdminSection.COMPLAINTS) }) {
                    Text("View Management Table")
                }
            }
        }

        val actionNeeded = stacked.filter {
            val st = ComplaintStatus.fromDb(it.primary.status)
            st == ComplaintStatus.SUBMITTED || st == ComplaintStatus.RESOLVED
        }.take(4)

        if (actionNeeded.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "All caught up",
                    subtitle = "No unassigned submissions or unverified resolutions waiting right now."
                )
            }
        } else {
            items(actionNeeded, key = { it.primary.id }) { group ->
                AdminComplaintRowCard(group = group, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AdminComplaintsTab(
    state: AdminUiState,
    stacked: List<AdminComplaintStackGroup>,
    viewModel: AdminViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Complaint Management & Dispatch",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Navy900
                )
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text("Filter by ticket code, title, category, or location...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statuses = listOf("All") + ComplaintStatus.entries.map { it.dbValue }
                    items(statuses) { st ->
                        val label = if (st == "All") "All" else ComplaintStatus.fromDb(st).label
                        FilterChip(
                            selected = state.statusFilter == st,
                            onClick = { viewModel.selectStatusFilter(st) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue700,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
        }

        if (state.isLoading && state.complaints.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue700)
                }
            }
        } else if (stacked.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ListAlt,
                    title = "No complaints found",
                    subtitle = "Complaints submitted by students will appear here for assignment and verification."
                )
            }
        } else {
            items(stacked, key = { it.primary.id }) { group ->
                AdminComplaintRowCard(group = group, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminComplaintRowCard(
    group: AdminComplaintStackGroup,
    viewModel: AdminViewModel
) {
    val c = group.primary
    val status = ComplaintStatus.fromDb(c.status)
    val priority = ComplaintPriority.fromDb(c.priority)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, if (group.stackedDuplicates.isNotEmpty()) RoyalBlue100 else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = c.ticketCode,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue700
                    )
                    if (group.stackedDuplicates.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(color = Indigo100, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "+${group.stackedDuplicates.size} stacked",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoDarkText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityPill(priority)
                    StatusPill(status)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = c.title, style = MaterialTheme.typography.titleMedium, color = Navy900)
            Text(
                text = "${c.category} • ${c.location} • ${group.combinedUpvotes} upvotes",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = c.description,
                style = MaterialTheme.typography.bodySmall,
                color = SlateTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SlateBorder)
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.openTimeline(c) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timeline")
                }

                if (status != ComplaintStatus.VERIFIED && status != ComplaintStatus.REJECTED) {
                    Button(
                        onClick = { viewModel.openAssignModal(c) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_assign_${c.id}")
                    ) {
                        Icon(Icons.Rounded.AssignmentInd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (status == ComplaintStatus.SUBMITTED) "Assign Staff" else "Reassign")
                    }
                }

                if (status == ComplaintStatus.RESOLVED) {
                    Button(
                        onClick = { viewModel.openVerifyDialog(c) },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_verify_${c.id}")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Verify Resolution")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAiSimilarityTab(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, RoyalBlue100)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    AiBadge(label = "Gemini AI Duplicate & Cluster Scanner")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "AI Similarity Detection Panel",
                        style = MaterialTheme.typography.titleLarge,
                        color = Navy900
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Scan open complaints to discover overlapping reports and stack duplicates onto a single primary ticket.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = viewModel::runSimilarityScan,
                        enabled = !state.isScanningAi,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_run_ai_scan")
                    ) {
                        if (state.isScanningAi) {
                            CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning Campus Complaints...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Run AI Similarity Detection")
                        }
                    }
                }
            }
        }

        if (state.hasRunAiScan && state.aiClusters.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Layers,
                    title = "No unstacked duplicates detected",
                    subtitle = "All current complaints appear distinct, or similar reports have already been stacked."
                )
            }
        } else {
            items(state.aiClusters, key = { it.primaryComplaint.id }) { cluster ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiBadge(label = cluster.source.badgeLabel)
                            Text(
                                text = "Primary: ${cluster.primaryComplaint.ticketCode}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue700
                            )
                        }
                        Text(
                            text = cluster.primaryComplaint.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Navy900
                        )
                        Text(
                            text = cluster.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )

                        HorizontalDivider(color = SlateBorder)

                        cluster.relatedComplaints.forEach { match ->
                            Surface(
                                color = SlateBackground,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${match.ticketCode} • ${(match.similarityScore * 100).roundToInt()}% match",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = IndigoDarkText
                                        )
                                        Text(
                                            text = match.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Navy900
                                        )
                                        Text(
                                            text = match.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            viewModel.stackDuplicateOntoPrimary(
                                                duplicateId = match.complaintId,
                                                primaryId = cluster.primaryComplaint.id,
                                                similarityScore = match.similarityScore
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Stack")
                                    }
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
private fun AdminStaffApprovalsTab(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "Staff Management & Approvals",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Navy900
                )
                Text(
                    text = "Only administrators can approve new staff registrations before they access assigned tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }

        if (state.pendingStaff.isNotEmpty()) {
            item {
                Text(
                    text = "Pending Approvals (${state.pendingStaff.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Navy900
                )
            }
            items(state.pendingStaff, key = { it.user.id }) { staff ->
                StaffDirectoryCard(
                    item = staff,
                    onApprove = { viewModel.approveOrRejectStaff(staff.user.id, StaffApprovalStatus.APPROVED) },
                    onReject = { viewModel.approveOrRejectStaff(staff.user.id, StaffApprovalStatus.REJECTED) }
                )
            }
        }

        item {
            Text(
                text = "Staff Directory (${state.staffDirectory.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Navy900,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (state.staffDirectory.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Engineering,
                    title = "No staff accounts registered",
                    subtitle = "When maintenance or IT staff register via the Staff portal, their profiles appear here for approval."
                )
            }
        } else {
            items(state.staffDirectory, key = { "dir_${it.user.id}" }) { staff ->
                StaffDirectoryCard(
                    item = staff,
                    onApprove = if (staff.profile.approvalStatus != StaffApprovalStatus.APPROVED.dbValue) {
                        { viewModel.approveOrRejectStaff(staff.user.id, StaffApprovalStatus.APPROVED) }
                    } else null,
                    onReject = if (staff.profile.approvalStatus == StaffApprovalStatus.PENDING.dbValue) {
                        { viewModel.approveOrRejectStaff(staff.user.id, StaffApprovalStatus.REJECTED) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun StaffDirectoryCard(
    item: StaffDirectoryItem,
    onApprove: (() -> Unit)?,
    onReject: (() -> Unit)?
) {
    val approval = StaffApprovalStatus.fromDb(item.profile.approvalStatus)
    val (bg, fg) = when (approval) {
        StaffApprovalStatus.APPROVED -> Emerald100 to EmeraldDarkText
        StaffApprovalStatus.PENDING -> RoyalBlue50 to RoyalBlue700
        StaffApprovalStatus.REJECTED -> Rose100 to RoseDarkText
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RoyalBlue50),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Engineering, contentDescription = null, tint = RoyalBlue700)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(item.user.fullName, style = MaterialTheme.typography.titleMedium, color = Navy900)
                        Text(
                            "${item.profile.employeeId} • ${item.profile.department}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                }
                Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = approval.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.profile.expertiseAreas.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Expertise: ${item.profile.expertiseAreas.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary
                )
            }

            if (onApprove != null || onReject != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onApprove != null) {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Approve Staff")
                        }
                    }
                    if (onReject != null) {
                        OutlinedButton(
                            onClick = onReject,
                            border = BorderStroke(1.dp, Rose600),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Decline", color = Rose600)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignStaffDialog(
    complaint: ComplaintDto,
    approvedStaff: List<StaffDirectoryItem>,
    onDismiss: () -> Unit,
    onAssign: (String, ComplaintPriority?, String) -> Unit
) {
    var selectedStaffId by remember { mutableStateOf(approvedStaff.firstOrNull()?.user?.id.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var priorityOverride by remember { mutableStateOf<ComplaintPriority?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Assign ${complaint.ticketCode}", color = Navy900) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(complaint.title, style = MaterialTheme.typography.titleSmall, color = Navy900)
                if (approvedStaff.isEmpty()) {
                    Text(
                        "No approved staff members available yet. Approve a staff account in the Staff & Approvals tab first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose600
                    )
                } else {
                    Text("Select Approved Specialist:", style = MaterialTheme.typography.labelMedium, color = Navy900)
                    approvedStaff.forEach { staff ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedStaffId = staff.user.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedStaffId == staff.user.id,
                                onClick = { selectedStaffId = staff.user.id }
                            )
                            Column {
                                Text(staff.user.fullName, style = MaterialTheme.typography.bodyMedium, color = Navy900)
                                Text(
                                    "${staff.profile.department} • ${staff.profile.expertiseAreas.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Dispatch Instructions") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selectedStaffId.isNotBlank()) onAssign(selectedStaffId, priorityOverride, notes) },
                enabled = selectedStaffId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700)
            ) {
                Text("Confirm Assignment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun VerifyResolutionDialog(
    complaint: ComplaintDto,
    onDismiss: () -> Unit,
    onVerify: (String) -> Unit
) {
    var note by remember { mutableStateOf("Verified quality and closed complaint.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Verify Final Resolution", color = Navy900) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Confirm that ${complaint.ticketCode} (${complaint.title}) has been satisfactorily resolved before closing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTextSecondary
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Verification Remarks") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onVerify(note) },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
            ) {
                Text("Mark Verified")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
