package com.example.ui.student

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.CampusLocations
import com.example.data.model.ComplaintCategory
import com.example.data.model.ComplaintDto
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.UserSession
import com.example.ui.components.AiBadge
import com.example.ui.components.CampusPulseLogo
import com.example.ui.components.ComplaintTimelineSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.MyComplaintCard
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.StackedPublicComplaintCard
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.EmeraldDarkText
import com.example.ui.theme.Indigo100
import com.example.ui.theme.IndigoDarkText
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
import kotlin.math.roundToInt

@Composable
fun StudentPortalScreen(
    session: UserSession,
    viewModel: StudentViewModel,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stackedFeed = remember(
        state.rawCampusFeed,
        state.searchQuery,
        state.selectedCategoryFilter,
        state.selectedLocationFilter
    ) { viewModel.filteredStackedFeed() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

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
                        CampusPulseLogo(
                            subtitle = "Student • ${session.fullName}"
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.refreshAll() },
                                modifier = Modifier.testTag("student_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh campus feed",
                                    tint = Navy900
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleNotificationsSheet(true) },
                                modifier = Modifier.testTag("student_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (state.unreadNotificationsCount > 0) {
                                            Badge {
                                                Text(state.unreadNotificationsCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = Navy900
                                    )
                                }
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("student_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = Navy900
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = PureWhite,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        StudentTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                StudentTab.FEED -> Icons.Rounded.DynamicFeed
                                StudentTab.SUBMIT -> Icons.Rounded.PostAdd
                                StudentTab.MY_COMPLAINTS -> Icons.Rounded.FolderShared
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
                                ),
                                modifier = Modifier.testTag("student_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (state.activeTab != StudentTab.SUBMIT) {
                    FloatingActionButton(
                        onClick = { viewModel.selectTab(StudentTab.SUBMIT) },
                        containerColor = RoyalBlue700,
                        contentColor = PureWhite,
                        modifier = Modifier.testTag("student_fab_report")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Submit complaint")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StudentTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                StudentTab.FEED -> Icons.Rounded.DynamicFeed
                                StudentTab.SUBMIT -> Icons.Rounded.PostAdd
                                StudentTab.MY_COMPLAINTS -> Icons.Rounded.FolderShared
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
                        // Feedback Banners
                        state.statusBanner?.let { msg ->
                            Surface(
                                color = Emerald100,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldDarkText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldDarkText
                                        )
                                    }
                                    IconButton(onClick = viewModel::clearBanner) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = EmeraldDarkText)
                                    }
                                }
                            }
                        }

                        state.errorMessage?.let { err ->
                            Surface(
                                color = Rose100,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoseDarkText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = viewModel::clearBanner) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = RoseDarkText)
                                    }
                                }
                            }
                        }

                        when (state.activeTab) {
                            StudentTab.FEED -> CampusFeedTab(
                                state = state,
                                stackedFeed = stackedFeed,
                                viewModel = viewModel
                            )
                            StudentTab.SUBMIT -> SubmitComplaintTab(
                                state = state,
                                viewModel = viewModel
                            )
                            StudentTab.MY_COMPLAINTS -> MyComplaintsTab(
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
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

    state.editingComplaint?.let { complaint ->
        EditComplaintDialog(
            complaint = complaint,
            onDismiss = viewModel::dismissEditing,
            onSave = { title, desc, cat, loc ->
                viewModel.saveComplaintEdit(complaint.id, title, desc, cat, loc)
            }
        )
    }
}

@Composable
private fun CampusFeedTab(
    state: StudentUiState,
    stackedFeed: List<com.example.data.repository.ComplaintStackGroup>,
    viewModel: StudentViewModel
) {
    var locationDropdownOpen by remember { mutableStateOf(false) }
    val resolvedCount = state.rawCampusFeed.count {
        it.status == ComplaintStatus.RESOLVED.dbValue || it.status == ComplaintStatus.VERIFIED.dbValue
    }
    val stackedTotalCount = state.rawCampusFeed.count { it.duplicateOfId != null }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Student Dashboard KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricKpiCard(
                    title = "Campus Issues",
                    value = stackedFeed.size.toString(),
                    subtitle = "$stackedTotalCount stacked duplicates",
                    icon = Icons.Rounded.Layers,
                    accentColor = RoyalBlue700,
                    modifier = Modifier.weight(1f)
                )
                MetricKpiCard(
                    title = "Resolved",
                    value = resolvedCount.toString(),
                    subtitle = "My reports: ${state.myComplaints.size}",
                    icon = Icons.Rounded.TaskAlt,
                    accentColor = Emerald600,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search & Location Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = { Text("Search issues, ticket IDs, buildings...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_feed_search")
                    )

                    Box {
                        OutlinedButton(
                            onClick = { locationDropdownOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = "Filter by location",
                                tint = RoyalBlue700,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.selectedLocationFilter == "All Locations") "Location" else state.selectedLocationFilter.take(10),
                                color = Navy900
                            )
                        }
                        DropdownMenu(
                            expanded = locationDropdownOpen,
                            onDismissRequest = { locationDropdownOpen = false }
                        ) {
                            (listOf("All Locations") + CampusLocations.all).forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text(loc) },
                                    onClick = {
                                        viewModel.selectLocationFilter(loc)
                                        locationDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Category Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val categories = listOf("All") + ComplaintCategory.entries.map { it.label }
                    items(categories) { cat ->
                        val selected = state.selectedCategoryFilter == cat
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectCategoryFilter(cat) },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue700,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
        }

        if (state.isLoading && state.rawCampusFeed.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = RoyalBlue700)
                }
            }
        } else if (stackedFeed.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.DynamicFeed,
                    title = "No matching campus reports",
                    subtitle = "Try clearing your search filters or be the first to submit a report for this location.",
                    actionLabel = "Report an Issue",
                    onAction = { viewModel.selectTab(StudentTab.SUBMIT) }
                )
            }
        } else {
            items(stackedFeed, key = { it.primary.id }) { group ->
                StackedPublicComplaintCard(
                    group = group,
                    onUpvoteClick = viewModel::toggleUpvote,
                    onViewTimeline = { id ->
                        viewModel.openTimeline(
                            complaintId = id,
                            ticketCode = group.primary.ticketCode,
                            title = group.primary.title,
                            status = ComplaintStatus.fromDb(group.primary.status)
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitComplaintTab(
    state: StudentUiState,
    viewModel: StudentViewModel
) {
    val context = LocalContext.current
    var locationMenuOpen by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateDraftPhoto(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Submit Campus Complaint",
            style = MaterialTheme.typography.headlineSmall,
            color = Navy900
        )
        Text(
            text = "Your personal contact details stay private. Gemini AI checks for similar existing tickets so duplicates stack automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted
        )

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.draftTitle,
                    onValueChange = viewModel::updateDraftTitle,
                    label = { Text("Issue Title") },
                    placeholder = { Text("e.g., Wi-Fi router down on Library 2nd Floor") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_title_input")
                )

                OutlinedTextField(
                    value = state.draftDescription,
                    onValueChange = viewModel::updateDraftDescription,
                    label = { Text("Detailed Description") },
                    placeholder = { Text("Describe the exact room, impact, and how long it has persisted...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_description_input")
                )

                // Location Picker
                Box {
                    OutlinedTextField(
                        value = state.draftLocation,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Campus Location") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { locationMenuOpen = true }
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { locationMenuOpen = true }
                    )
                    DropdownMenu(
                        expanded = locationMenuOpen,
                        onDismissRequest = { locationMenuOpen = false }
                    ) {
                        CampusLocations.all.forEach { loc ->
                            DropdownMenuItem(
                                text = { Text(loc) },
                                onClick = {
                                    viewModel.updateDraftLocation(loc)
                                    locationMenuOpen = false
                                }
                            )
                        }
                    }
                }

                // AI Smart Triage Trigger
                OutlinedButton(
                    onClick = viewModel::runAiTriage,
                    enabled = !state.isAnalyzingAi,
                    border = BorderStroke(1.dp, RoyalBlue700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_analyze_draft_button")
                ) {
                    if (state.isAnalyzingAi) {
                        CircularProgressIndicator(
                            color = RoyalBlue700,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing with Gemini AI...", color = RoyalBlue700)
                    } else {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalBlue700,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Auto-Categorize & Check Duplicates", color = RoyalBlue700)
                    }
                }

                // AI Triage Result Card
                state.aiTriageResult?.let { ai ->
                    Surface(
                        color = RoyalBlue50,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoyalBlue100)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AiBadge(label = ai.source.badgeLabel)
                                Text(
                                    text = "${(ai.confidence * 100).roundToInt()}% confidence",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue700
                                )
                            }
                            Text(
                                text = ai.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Navy900
                            )

                            if (ai.similarMatches.isNotEmpty()) {
                                Text(
                                    text = "Similar Open Reports Found (Tap to Stack):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoDarkText
                                )
                                ai.similarMatches.forEach { match ->
                                    val isStacked = state.selectedDuplicateMatch?.complaintId == match.complaintId
                                    Surface(
                                        color = if (isStacked) Indigo100 else PureWhite,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isStacked) RoyalBlue700 else SlateBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectDuplicateToStack(if (isStacked) null else match)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Layers,
                                                contentDescription = null,
                                                tint = RoyalBlue700,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${match.ticketCode} • ${match.title}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Navy900
                                                )
                                                Text(
                                                    "${(match.similarityScore * 100).roundToInt()}% match • ${match.reason}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SlateTextSecondary
                                                )
                                            }
                                            Text(
                                                text = if (isStacked) "Stacked" else "Stack",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = RoyalBlue700
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Category Chips
                Text("Category", style = MaterialTheme.typography.labelLarge, color = Navy900)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ComplaintCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.draftCategory == cat,
                            onClick = { viewModel.updateDraftCategory(cat) },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue700,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                // Priority Chips
                Text("Urgency Priority", style = MaterialTheme.typography.labelLarge, color = Navy900)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComplaintPriority.entries.forEach { pri ->
                        FilterChip(
                            selected = state.draftPriority == pri,
                            onClick = { viewModel.updateDraftPriority(pri) },
                            label = { Text(pri.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Navy900,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                // Zero-Permission Photo Picker
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = RoyalBlue700)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.draftPhotoUri == null) "Attach Photo Evidence (Optional)" else "Change Attached Photo",
                        color = Navy900
                    )
                }

                state.draftPhotoUri?.let { uri ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Selected complaint photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        IconButton(
                            onClick = { viewModel.updateDraftPhoto(null) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Navy900.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = PureWhite)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { viewModel.submitComplaint(context) },
                    enabled = !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_complaint_button")
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = if (state.selectedDuplicateMatch != null) {
                                "Submit & Stack onto ${state.selectedDuplicateMatch.ticketCode}"
                            } else {
                                "Submit Complaint"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyComplaintsTab(
    state: StudentUiState,
    viewModel: StudentViewModel
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "My Complaints",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Navy900
                )
                Text(
                    text = "Tap any ticket to inspect its live progress timeline and administrator verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        }

        if (state.myComplaints.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FolderShared,
                    title = "No complaints submitted yet",
                    subtitle = "Reports you submit will appear here with real-time timeline updates from staff and admins.",
                    actionLabel = "Submit First Report",
                    onAction = { viewModel.selectTab(StudentTab.SUBMIT) }
                )
            }
        } else {
            items(state.myComplaints, key = { it.id }) { complaint ->
                MyComplaintCard(
                    complaint = complaint,
                    onTrackClick = {
                        viewModel.openTimeline(
                            complaintId = complaint.id,
                            ticketCode = complaint.ticketCode,
                            title = complaint.title,
                            status = ComplaintStatus.fromDb(complaint.status)
                        )
                    },
                    onEditClick = { viewModel.startEditing(complaint) }
                )
            }
        }
    }
}

@Composable
private fun EditComplaintDialog(
    complaint: ComplaintDto,
    onDismiss: () -> Unit,
    onSave: (String, String, ComplaintCategory, String) -> Unit
) {
    var title by remember { mutableStateOf(complaint.title) }
    var description by remember { mutableStateOf(complaint.description) }
    var category by remember { mutableStateOf(ComplaintCategory.fromLabel(complaint.category)) }
    var location by remember { mutableStateOf(complaint.location) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit ${complaint.ticketCode}", color = Navy900) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Only details can be edited before staff assignment. Status is managed by Campus Staff & Admins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, category, location) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700)
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
