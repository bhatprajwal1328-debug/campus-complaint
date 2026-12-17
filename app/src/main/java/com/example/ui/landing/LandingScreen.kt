package com.example.ui.landing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserRole
import com.example.data.remote.SupabaseConfig
import com.example.ui.components.AiBadge
import com.example.ui.components.CampusPulseLogo
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo100
import com.example.ui.theme.IndigoDarkText
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue100
import com.example.ui.theme.RoyalBlue50
import com.example.ui.theme.RoyalBlue500
import com.example.ui.theme.RoyalBlue600
import com.example.ui.theme.RoyalBlue700
import com.example.ui.theme.Sky600
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateTextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandingScreen(
    onGetStarted: (UserRole) -> Unit,
    onLoginClick: (UserRole) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showSupabaseGuide by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SlateBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = PureWhite.copy(alpha = 0.96f),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val isWide = maxWidth >= 700.dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1160.dp)
                            .align(Alignment.Center),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CampusPulseLogo(
                            subtitle = if (isWide) "Smart Campus Operations" else null
                        )

                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { scope.launch { listState.animateScrollToItem(1) } }) {
                                    Text("Workflow", color = Navy900)
                                }
                                TextButton(onClick = { scope.launch { listState.animateScrollToItem(2) } }) {
                                    Text("Portals", color = Navy900)
                                }
                                TextButton(onClick = { scope.launch { listState.animateScrollToItem(3) } }) {
                                    Text("AI Detection", color = Navy900)
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onLoginClick(UserRole.STUDENT) },
                                border = BorderStroke(1.dp, SlateBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("landing_nav_login")
                            ) {
                                Text("Login", color = Navy900)
                            }
                            Button(
                                onClick = { onGetStarted(UserRole.STUDENT) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("landing_nav_get_started")
                            ) {
                                Text("Get Started")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 0.dp)
        ) {
            // Item 0: Hero Section
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Navy950, Navy900, RoyalBlue700)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 32.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1160.dp)
                            .align(Alignment.Center)
                    ) {
                        val isWide = maxWidth >= 760.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HeroTextColumn(
                                    onGetStarted = { onGetStarted(UserRole.STUDENT) },
                                    onLogin = { onLoginClick(UserRole.STUDENT) },
                                    modifier = Modifier.weight(1.1f)
                                )
                                HeroVisualCard(modifier = Modifier.weight(1f))
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                HeroTextColumn(
                                    onGetStarted = { onGetStarted(UserRole.STUDENT) },
                                    onLogin = { onLoginClick(UserRole.STUDENT) }
                                )
                                HeroVisualCard()
                            }
                        }
                    }
                }
            }

            // Item 1: Supabase Readiness Banner (if needed) + Complaint Management Workflow
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(modifier = Modifier.widthIn(max = 1160.dp)) {
                        if (!SupabaseConfig.isConfigured) {
                            SupabaseSetupBanner(
                                onOpenGuide = { showSupabaseGuide = true },
                                modifier = Modifier.padding(bottom = 24.dp)
                            )
                        }

                        SectionHeader(
                            eyebrow = "END-TO-END WORKFLOW",
                            title = "From Campus Issue to Verified Resolution",
                            subtitle = "Every complaint flows through a transparent, role-secured pipeline backed by PostgreSQL Row Level Security."
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        val steps = listOf(
                            WorkflowStepData("01", "Smart Report", "Students submit issues with photo proof; Gemini AI auto-tags category & urgency.", Icons.Rounded.ReportProblem),
                            WorkflowStepData("02", "Duplicate Stack", "Similar campus reports stack cleanly onto one primary ticket instead of spamming feeds.", Icons.Rounded.Layers),
                            WorkflowStepData("03", "Staff Dispatch", "Admins assign approved specialists who log live progress updates and field photos.", Icons.Rounded.Engineering),
                            WorkflowStepData("04", "Admin Verify", "Final quality verification closes the loop and notifies the student immediately.", Icons.Rounded.Verified)
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            maxItemsInEachRow = 4
                        ) {
                            steps.forEach { step ->
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 220.dp),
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
                                            Surface(
                                                color = RoyalBlue50,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = step.number,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RoyalBlue700,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Icon(
                                                imageVector = step.icon,
                                                contentDescription = step.title,
                                                tint = RoyalBlue700,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Navy900
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = step.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Item 2: Student, Admin, and Staff Portals
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PureWhite)
                        .padding(horizontal = 16.dp, vertical = 32.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1160.dp)
                            .align(Alignment.Center)
                    ) {
                        SectionHeader(
                            eyebrow = "THREE DEDICATED PORTALS",
                            title = "Built for Every Campus Stakeholder",
                            subtitle = "One unified PostgreSQL backend with strict role-scoped access across Student, Admin, and Staff workspaces."
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            maxItemsInEachRow = 3
                        ) {
                            PortalShowcaseCard(
                                title = "Student Portal",
                                badge = "Self-Service & Feed",
                                icon = Icons.Rounded.School,
                                accentColor = RoyalBlue700,
                                bullets = listOf(
                                    "Privacy-safe campus-wide complaint feed",
                                    "AI-assisted submission with photo upload",
                                    "Interactive timeline & upvote stacking"
                                ),
                                ctaLabel = "Open Student Login",
                                onClick = { onLoginClick(UserRole.STUDENT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 260.dp)
                            )
                            PortalShowcaseCard(
                                title = "Admin Console",
                                badge = "Governance & Analytics",
                                icon = Icons.Rounded.AdminPanelSettings,
                                accentColor = Navy900,
                                bullets = listOf(
                                    "KPI metrics, charts & management table",
                                    "Staff registration approval & dispatch",
                                    "AI similarity clustering & final verification"
                                ),
                                ctaLabel = "Open Admin Login",
                                onClick = { onLoginClick(UserRole.ADMIN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 260.dp)
                            )
                            PortalShowcaseCard(
                                title = "Staff Workspace",
                                badge = "Field Execution",
                                icon = Icons.Rounded.Engineering,
                                accentColor = Sky600,
                                bullets = listOf(
                                    "Assigned-only task queue with priority flags",
                                    "Progress stepper & status updates with proof",
                                    "Department expertise & work history log"
                                ),
                                ctaLabel = "Open Staff Login",
                                onClick = { onLoginClick(UserRole.STAFF) },
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 260.dp)
                            )
                        }
                    }
                }
            }

            // Item 3: AI-Powered Complaint Detection Showcase
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 32.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 1160.dp)
                            .align(Alignment.Center),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, RoyalBlue100),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        BoxWithConstraints(modifier = Modifier.padding(22.dp)) {
                            val isWide = maxWidth >= 740.dp
                            if (isWide) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AiFeatureText(
                                        onTryNow = { onGetStarted(UserRole.STUDENT) },
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    AiFeatureVisual(modifier = Modifier.weight(1f))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                    AiFeatureText(onTryNow = { onGetStarted(UserRole.STUDENT) })
                                    AiFeatureVisual()
                                }
                            }
                        }
                    }
                }
            }

            // Item 4: Footer with working navigation links
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy950)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1160.dp)
                            .align(Alignment.Center)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                CampusPulseLogo(
                                    darkBackground = true,
                                    subtitle = "Smart Campus Complaint Management"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Unified student reporting, AI duplicate stacking, and verified staff resolution powered by Supabase PostgreSQL.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalBlue100.copy(alpha = 0.78f),
                                    modifier = Modifier.widthIn(max = 360.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = Navy800)
                        Spacer(modifier = Modifier.height(14.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = { onGetStarted(UserRole.STUDENT) }) {
                                Text("Get Started", color = PureWhite)
                            }
                            TextButton(onClick = { onLoginClick(UserRole.STUDENT) }) {
                                Text("Student Portal", color = RoyalBlue100)
                            }
                            TextButton(onClick = { onLoginClick(UserRole.ADMIN) }) {
                                Text("Admin Console", color = RoyalBlue100)
                            }
                            TextButton(onClick = { onLoginClick(UserRole.STAFF) }) {
                                Text("Staff Portal", color = RoyalBlue100)
                            }
                            TextButton(onClick = { showSupabaseGuide = true }) {
                                Text("Database & RLS Setup", color = RoyalBlue100)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "© 2026 CampusPulse Platform • Supabase Auth + PostgreSQL RLS + Gemini AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        }
    }

    if (showSupabaseGuide) {
        AlertDialog(
            onDismissRequest = { showSupabaseGuide = false },
            containerColor = PureWhite,
            title = {
                Text("Supabase Database & Secrets Setup", color = Navy900)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Open your Supabase project Dashboard → SQL Editor and run the complete script in supabase/schema.sql.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTextSecondary
                    )
                    Text(
                        "2. It creates users, student_profiles, staff_profiles, complaints, assignments, complaint_updates, notifications, the privacy-safe campus_complaints_public view, RLS policies, and the complaint-images Storage bucket.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTextSecondary
                    )
                    Text(
                        "3. In AI Studio Secrets, set SUPABASE_URL and SUPABASE_ANON_KEY so all three portals connect directly to your PostgreSQL backend.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSupabaseGuide = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700)
                ) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun HeroTextColumn(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Surface(
            color = RoyalBlue600.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, RoyalBlue500.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = RoyalBlue100,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AI-Powered Smart Campus SaaS",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalBlue100
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Making Our Campus Better, Together.",
            style = MaterialTheme.typography.displayMedium,
            color = PureWhite
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Report campus facility and IT issues in seconds, automatically stack duplicate reports with Gemini AI, and track verified resolutions from submission to completion.",
            style = MaterialTheme.typography.bodyLarge,
            color = RoyalBlue100.copy(alpha = 0.9f)
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onGetStarted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = Navy900
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("hero_get_started_button")
            ) {
                Text("Get Started", fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onLogin,
                border = BorderStroke(1.dp, RoyalBlue100.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.testTag("hero_login_button")
            ) {
                Text("Login", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            TrustBadge(Icons.Rounded.Security, "PostgreSQL RLS")
            TrustBadge(Icons.Rounded.Speed, "Live Gemini Triage")
        }
    }
}

@Composable
private fun TrustBadge(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RoyalBlue100,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = RoyalBlue100.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun HeroVisualCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.18f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_campus_hero),
                contentDescription = "Smart campus illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Unified Campus Operations",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "Student • Staff • Administrator Portals",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalBlue100
                    )
                }
                Surface(
                    color = Emerald600,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "RLS Protected",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String
) {
    Column {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = RoyalBlue700
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Navy900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SlateTextSecondary
        )
    }
}

private data class WorkflowStepData(
    val number: String,
    val title: String,
    val description: String,
    val icon: ImageVector
)

@Composable
private fun PortalShowcaseCard(
    title: String,
    badge: String,
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    bullets: List<String>,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SlateBackground),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Navy900
            )
            Spacer(modifier = Modifier.height(10.dp))

            bullets.forEach { bullet ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Emerald600,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, accentColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(ctaLabel, color = accentColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AiFeatureText(
    onTryNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        AiBadge(label = "Gemini AI Complaint Intelligence")
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Instant Categorization & Duplicate Stacking",
            style = MaterialTheme.typography.headlineMedium,
            color = Navy900
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "When multiple students report the same outage or broken fixture, CampusPulse's AI engine detects the overlap and stacks duplicate reports cleanly onto one primary ticket—boosting priority without flooding feeds.",
            style = MaterialTheme.typography.bodyMedium,
            color = SlateTextSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Mini stacked preview
        Surface(
            color = Indigo100.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Indigo100)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = IndigoDarkText
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Example: North Hostel Wi-Fi Outage",
                        style = MaterialTheme.typography.titleSmall,
                        color = Navy900
                    )
                    Text(
                        text = "4 similar reports stacked onto CMP-A84F21 • Auto-elevated to High Priority",
                        style = MaterialTheme.typography.bodySmall,
                        color = IndigoDarkText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onTryNow,
            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue700),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Submit a Smart Report")
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AiFeatureVisual(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.img_ai_triage),
        contentDescription = "AI complaint detection and duplicate clustering diagram",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
    )
}
