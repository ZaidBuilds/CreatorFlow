package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.service.GeminiService
import com.example.ui.viewmodel.CreatorFlowViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: CreatorFlowViewModel,
    onNavigateToContent: () -> Unit,
    onNavigateToLeads: () -> Unit,
    onGoToLeadDetail: (Long) -> Unit,
    onCreatePostQuick: () -> Unit,
    onCreateLeadQuick: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val userProfile by viewModel.userProfile.collectAsState()
    val posts by viewModel.allPosts.collectAsState()
    val leads by viewModel.allLeads.collectAsState()
    val dueSteps by viewModel.dueSteps.collectAsState()

    val currentWorkspace by viewModel.currentWorkspace.collectAsState()
    val workspaces = viewModel.workspaces
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val streakDays by viewModel.dailyStreakCount.collectAsState()
    val completedToday by viewModel.completedTodayCount.collectAsState()
    val unifiedTasks by viewModel.unifiedTasks.collectAsState()
    val winLibrary by viewModel.winLibrary.collectAsState()

    val userName = userProfile?.name ?: "Zaid"

    // 1. Operational aggregates
    val totalPendingOutreaches = unifiedTasks.filterIsInstance<UnifiedTask.Outreach>().size
    val totalContentDrafts = unifiedTasks.filterIsInstance<UnifiedTask.ContentDraft>().size

    // 2. Cold Leads detection (Status != Won/Lost and added > 3 days ago)
    val coldLeads = leads.filter {
        it.status != "Closed-Won" && it.status != "Closed-Lost" &&
        it.createdAt < System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000
    }

    // Interactive Stepper Dialog States
    var showStepperDialog by remember { mutableStateOf(false) }
    var currentStepIndex by remember { mutableStateOf(0) }

    // Cold lead dialog/overlay
    var selectedColdLead by remember { mutableStateOf<Lead?>(null) }
    var aiReengagementSuggestion by remember { mutableStateOf("") }
    var isGeneratingReengagement by remember { mutableStateOf(false) }

    // Win Library Drawer / Selector
    var showWinLibraryDialog by remember { mutableStateOf(false) }

    // Workspace picker expanding state
    var showWorkspaceMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F7)) // Premium Apple Off-White
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 100.dp) // Generous negative space bottom cushion
    ) {
        // Upper Dynamic Status Bar (Workspaces SWITCHER + STREAK PILL)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Workspace Box
                Box {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.clickable { showWorkspaceMenu = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = "Workspaces",
                                tint = Color(0xFF5B5BD6),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentWorkspace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1C1E)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = Color(0xFF6E6E73),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Dropdown for switching client workspaces
                    DropdownMenu(
                        expanded = showWorkspaceMenu,
                        onDismissRequest = { showWorkspaceMenu = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        workspaces.forEach { ws ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = ws,
                                        fontWeight = if (ws == currentWorkspace) FontWeight.Bold else FontWeight.Normal,
                                        color = if (ws == currentWorkspace) Color(0xFF5B5BD6) else Color(0xFF1C1C1E)
                                    )
                                },
                                onClick = {
                                    viewModel.selectWorkspace(ws)
                                    showWorkspaceMenu = false
                                }
                            )
                        }
                    }
                }

                // Streaks Fire Meter
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFFFF7ED),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFED7AA))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "Streak",
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$streakDays Days Active",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC2410C)
                        )
                    }
                }
            }
        }

        // Apple-grade Hero Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Welcome back, $userName",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1C1E),
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Your unified solo + agency daily operation center.",
                    fontSize = 15.sp,
                    color = Color(0xFF6E6E73),
                    lineHeight = 22.sp
                )
            }
        }

        // 2.1 MORNING BRIEF HERO CARD (Always visible & auto-generated)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)), // Deep Midnight Black
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2C2C2E),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Brief Icon",
                                    tint = Color(0xFFC68B59),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "MORNING BRIEF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC68B59), // Brand Copper Accent
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val briefSentence = when {
                        totalPendingOutreaches == 0 && totalContentDrafts == 0 ->
                            "Perfect slate! All outbounds secured and content drafts completed. Focus on pipeline sourcing and organic network wins."
                        else ->
                            "You have $totalPendingOutreaches follow-ups due today, $totalContentDrafts posts to draft, and ${coldLeads.size} leads going cold. Let's conquer the cycle in priority order."
                    }

                    Text(
                        text = briefSentence,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (unifiedTasks.isNotEmpty()) {
                                currentStepIndex = 0
                                showStepperDialog = true
                            } else {
                                coroutineScope.launch {
                                    val dummyText = "Perfect! Start my day queue is secure."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(999.dp), // Apple Full Pill
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("start_my_day_btn"),
                        enabled = unifiedTasks.isNotEmpty()
                    ) {
                        Text(
                            text = if (unifiedTasks.isNotEmpty()) "Start my day" else "Operations Complete",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Quick Command Dock
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreatePostQuick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, tint = Color(0xFF5B5BD6), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Draft Post", fontSize = 12.sp, color = Color(0xFF1C1C1E), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onCreateLeadQuick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color(0xFF5B5BD6), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Lead", fontSize = 12.sp, color = Color(0xFF1C1C1E), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { showWinLibraryDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFEAB308), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wins Lib", fontSize = 12.sp, color = Color(0xFF1C1C1E), fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2.2 TASK QUEUE (Unified prioritized Inbox) Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Operational Queue (${unifiedTasks.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1C1E)
                )
                Text(
                    text = "View CRM",
                    fontSize = 13.sp,
                    color = Color(0xFF5B5BD6),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToLeads() }
                )
            }
        }

        if (unifiedTasks.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.AssignmentTurnedIn,
                            contentDescription = "Perfect Slates",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Daily Slate is Clear!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF1C1C1E)
                        )
                        Text(
                            text = "All outbounds dispatched and content drafts aligned for $currentWorkspace.",
                            fontSize = 12.sp,
                            color = Color(0xFF6E6E73),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(unifiedTasks) { task ->
                when (task) {
                    is UnifiedTask.Outreach -> {
                        UnifiedOutreachCard(
                            outreachTask = task,
                            onGoToLead = { onGoToLeadDetail(task.step.leadId) },
                            reduceMotion = reduceMotion,
                            onMarkDone = {
                                viewModel.updateStepStatus(task.step, "Done")
                                viewModel.incrementCompletedToday()
                                coroutineScope.launch {
                                    val copyText = task.step.templateText.replace("{Name}", task.lead.name)
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Copied Outreach", copyText))
                                }
                            },
                            onSkip = { viewModel.updateStepStatus(task.step, "Skipped") }
                        )
                    }
                    is UnifiedTask.ContentDraft -> {
                        UnifiedContentDraftCard(
                            contentTask = task,
                            onDraftGo = onNavigateToContent,
                            reduceMotion = reduceMotion,
                            onMarkPosted = {
                                viewModel.updatePost(task.post.copy(status = "Posted"))
                                viewModel.incrementCompletedToday()
                            }
                        )
                    }
                }
            }
        }

        // 2.3 "GOING COLD" ALERTS
        if (coldLeads.isNotEmpty()) {
            item {
                Text(
                    text = "❄ Going Cold Sentinels",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1C1E),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }

            items(coldLeads) { lead ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = lead.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1C1C1E)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFFFE4E6),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECDD3))
                                ) {
                                    Text(
                                        text = "COLD",
                                        color = Color(0xFFE11D48),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val addedDaysAgo = ((System.currentTimeMillis() - lead.createdAt) / (24 * 60 * 60 * 1000)).coerceAtLeast(1)
                            Text(
                                text = "Added $addedDaysAgo days ago · untouched inside $currentWorkspace",
                                fontSize = 11.sp,
                                color = Color(0xFF6E6E73)
                            )
                        }

                        Button(
                            onClick = {
                                selectedColdLead = lead
                                aiReengagementSuggestion = ""
                                isGeneratingReengagement = true
                                coroutineScope.launch {
                                    val prompt = """
                                        Write an ultra-brief, premium, highly engaging re-engagement outreach follow-up message on ${lead.platform} for a cold prospect named ${lead.name}.
                                        The user's agency niche is: ${userProfile?.niche ?: "SaaS workflows & Outbound Automations"}.
                                        Never reference template placeholders. Respond with exactly the direct copy message text, no quotes, no greeting prefixes. Max 1.5 sentences.
                                    """.trimIndent()
                                    try {
                                        val resp = GeminiService.generate(prompt)
                                        aiReengagementSuggestion = resp.ifBlank { "Hey ${lead.name}, quick follow-up to see if our recent workflow insights made sense for your team! Let me know." }
                                    } catch(e: Exception) {
                                        aiReengagementSuggestion = "Hey ${lead.name}, quick follow-up to see if our recent workflow insights made sense for your team! Let me know."
                                    } finally {
                                        isGeneratingReengagement = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Resume", fontSize = 11.sp, color = Color(0xFF1D4ED8), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2.4 END-OF-DAY MOTIVATIONAL RECAP
        item {
            Text(
                text = "📊 Nightly Performance Baseline",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1C1C1E),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "End-of-Day Output Comparison",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1C1E),
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Logs real-time completed outbounds & drafted content against your weekly base averages.",
                        fontSize = 11.sp,
                        color = Color(0xFF6E6E73)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Indicator 1: Completed Outbounds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's Dispatched Campagin Outbound", fontSize = 12.sp, color = Color(0xFF1C1C1E))
                        Text("$completedToday Completed vs 6 Weekly Avg", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5B5BD6))
                    }
                    LinearProgressIndicator(
                        progress = { (completedToday.toFloat() / 6f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFF5B5BD6),
                        trackColor = Color(0xFFE2E8F0)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Indicator 2: Maintain Habit Loop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Streak Shield Status", fontSize = 12.sp, color = Color(0xFF1C1C1E))
                        Text(if (completedToday >= 3) "🔥 SECURED" else "Pending 3 Items", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (completedToday >= 3) Color(0xFF10B981) else Color(0xFFEA580C))
                    }
                }
            }
        }
    }

    // ======================== DIALOG 1: INTERACTIVE "START MY DAY" STEPPER ========================
    if (showStepperDialog && unifiedTasks.isNotEmpty()) {
        val activeTask = unifiedTasks.getOrNull(currentStepIndex)
        AlertDialog(
            onDismissRequest = { showStepperDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Whatshot, contentDescription = null, tint = Color(0xFFEA580C))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Dynamic Queue (${currentStepIndex + 1}/${unifiedTasks.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1C1E)
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Small progress bar
                    LinearProgressIndicator(
                        progress = { ((currentStepIndex + 1).toFloat() / unifiedTasks.size.toFloat()) },
                        color = Color(0xFF10B981),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (activeTask != null) {
                        when (activeTask) {
                            is UnifiedTask.Outreach -> {
                                Text("EXECUTE OUTBOUND SEQUENCE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6E6E73))
                                Spacer(modifier = Modifier.height(6.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Contact: ${activeTask.lead.name}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF1C1C1E)
                                        )
                                        Text(
                                            text = "Platform: ${activeTask.lead.platform} · Outreach order ${activeTask.step.stepOrder}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF6E6E73)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        val actualMsg = activeTask.step.templateText.replace("{Name}", activeTask.lead.name)
                                        Text(
                                            text = actualMsg,
                                            fontSize = 13.sp,
                                            color = Color(0xFF1C1C1E),
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "💡 Clicking Done copies the message body automatically to your operational clipboard.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6E6E73)
                                )
                            }
                            is UnifiedTask.ContentDraft -> {
                                Text("DRAFT CONTENT DELIVERABLE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6E6E73))
                                Spacer(modifier = Modifier.height(6.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFEF3C7))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = activeTask.post.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color(0xFF1C1C1E)
                                        )
                                        Text(
                                            text = "Target platform: ${activeTask.post.platform}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFB5E3C7)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = activeTask.post.body,
                                            fontSize = 12.sp,
                                            color = Color(0xFF1C1C1E),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (activeTask != null) {
                            when (activeTask) {
                                is UnifiedTask.Outreach -> {
                                    viewModel.updateStepStatus(activeTask.step, "Done")
                                    viewModel.incrementCompletedToday()
                                    // Copy to clipboard
                                    val actualMsg = activeTask.step.templateText.replace("{Name}", activeTask.lead.name)
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Copied Outreach", actualMsg))
                                }
                                is UnifiedTask.ContentDraft -> {
                                    viewModel.updatePost(activeTask.post.copy(status = "Posted"))
                                    viewModel.incrementCompletedToday()
                                }
                            }
                        }
                        if (currentStepIndex < unifiedTasks.size - 1) {
                            currentStepIndex++
                        } else {
                            showStepperDialog = false
                            viewModel.incrementStreak() // complete start my day → maintain loop!
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text(if (currentStepIndex == unifiedTasks.size - 1) "Finish Day Wins" else "Secure & Next")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (currentStepIndex < unifiedTasks.size - 1) {
                        currentStepIndex++
                    } else {
                        showStepperDialog = false
                    }
                }) {
                    Text("Snooze / Skip", color = Color(0xFFE11D48))
                }
            },
            containerColor = Color.White
        )
    }

    // ======================== DIALOG 2: COLD RE-ENGAGEMENT MESSAGE OVERLAY ========================
    if (selectedColdLead != null) {
        val lead = selectedColdLead!!
        AlertDialog(
            onDismissRequest = { selectedColdLead = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color(0xFF2563EB))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cold Lead Re-engagement", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Suggested Gemini campaign copy tailored specifically for ${lead.name} (${lead.platform}):",
                        fontSize = 12.sp,
                        color = Color(0xFF6E6E73)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (isGeneratingReengagement) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF2563EB), modifier = Modifier.size(32.dp))
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDBEAFE))
                        ) {
                            Text(
                                text = aiReengagementSuggestion,
                                fontSize = 13.sp,
                                color = Color(0xFF1C1C1E),
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Reengagement CRM Copy", aiReengagementSuggestion))
                        // Move lead to Warm or New
                        viewModel.updateLeadStatus(lead.id, "Contacted")
                        selectedColdLead = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    enabled = !isGeneratingReengagement && aiReengagementSuggestion.isNotEmpty()
                ) {
                    Text("Copy & Log Contacted")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedColdLead = null }) {
                    Text("Cancel", color = Color(0xFF6E6E73))
                }
            },
            containerColor = Color.White
        )
    }

    // ======================== DIALOG 3: WIN LIBRARY & TEMPLATE PLAYBOOK ========================
    if (showWinLibraryDialog) {
        AlertDialog(
            onDismissRequest = { showWinLibraryDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFEAB308))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Win Library & Playbook", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp)) {
                    Text(
                        text = "Historical outbound templates that verified closed wins or calls booked. Select to copy.",
                        fontSize = 12.sp,
                        color = Color(0xFF6E6E73)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(winLibrary) { win ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF08A).copy(alpha = 0.2f)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFEF08A)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Win Template", win.text))
                                        showWinLibraryDialog = false
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Used with: ${win.leadName}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF854D0E)
                                        )
                                        Text(
                                            text = win.winType.uppercase(),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF15803D),
                                            modifier = Modifier
                                                .background(Color(0xFFDCFCE7), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = win.text,
                                        fontSize = 11.sp,
                                        color = Color(0xFF1C1C1E),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showWinLibraryDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C1C1E))
                ) {
                    Text("Done")
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
fun UnifiedOutreachCard(
    outreachTask: UnifiedTask.Outreach,
    onGoToLead: () -> Unit,
    reduceMotion: Boolean = false,
    onMarkDone: () -> Unit,
    onSkip: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clickable { onGoToLead() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = when (outreachTask.step.stepType.lowercase()) {
                    "dm", "linkedin" -> Color(0xFFE0E7FF)
                    "email" -> Color(0xFFFEE2E2)
                    "whatsapp" -> Color(0xFFD1FAE5)
                    else -> Color(0xFFFEF3C7)
                },
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val iconVector = when (outreachTask.step.stepType.lowercase()) {
                        "email" -> Icons.Default.Email
                        "whatsapp" -> Icons.Default.Phone
                        "comment reply" -> Icons.Default.ModeComment
                        else -> Icons.Default.Forum
                    }
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = when (outreachTask.step.stepType.lowercase()) {
                            "dm", "linkedin" -> Color(0xFF4F46E5)
                            "email" -> Color(0xFFEF4444)
                            "whatsapp" -> Color(0xFF10B981)
                            else -> Color(0xFFF59E0B)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        outreachTask.lead.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF1C1C1E)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (outreachTask.lead.status == "Warm" || outreachTask.lead.status == "Call Booked") {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFFEE2E2),
                        ) {
                            Text(
                                text = "PRIORITY",
                                color = Color(0xFFEF4444),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = outreachTask.step.templateText.replace("{Name}", outreachTask.lead.name),
                    fontSize = 11.sp,
                    color = Color(0xFF6E6E73),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color(0xFFFFE4E6), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Skip step", tint = Color(0xFFE11D48), modifier = Modifier.size(14.dp))
                }

                AnimatedDoneButton(
                    testTag = "step_done_${outreachTask.step.id}",
                    reduceMotion = reduceMotion,
                    uncheckedColor = Color(0xFF5B5BD6),
                    onComplete = onMarkDone
                )
            }
        }
    }
}

@Composable
fun UnifiedContentDraftCard(
    contentTask: UnifiedTask.ContentDraft,
    onDraftGo: () -> Unit,
    reduceMotion: Boolean = false,
    onMarkPosted: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFEF3C7)), // subtle copper outline to differentiate content
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clickable { onDraftGo() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFEF3C7),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.EditCalendar,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    contentTask.post.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF1C1C1E)
                )
                Text(
                    text = "Post Draft on ${contentTask.post.platform} · ${contentTask.post.status.uppercase()}",
                    fontSize = 11.sp,
                    color = Color(0xFFD97706),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            AnimatedDoneButton(
                testTag = "post_done_${contentTask.post.id}",
                reduceMotion = reduceMotion,
                uncheckedColor = Color(0xFF9333EA),
                onComplete = onMarkPosted
            )
        }
    }
}

@Composable
fun AnimatedDoneButton(
    modifier: Modifier = Modifier,
    testTag: String = "",
    reduceMotion: Boolean = false,
    checkedColor: Color = Color(0xFF10B981),
    uncheckedColor: Color = Color(0xFF5B5BD6),
    onComplete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isClicked by remember { mutableStateOf(false) }

    // Check stroke animation progress
    val progress = remember { Animatable(0f) }

    IconButton(
        onClick = {
            if (!isClicked) {
                isClicked = true
                // Perform tactile haptic click tick
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                if (reduceMotion) {
                    onComplete()
                } else {
                    scope.launch {
                        // Animate from 0f to 1f over 250ms with a fast easing Out
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 250,
                                easing = FastOutSlowInEasing
                            )
                        )
                        // Trigger final subtle success haptic
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onComplete()
                        // Reset state for when reused/recomposed
                        isClicked = false
                        progress.snapTo(0f)
                    }
                }
            }
        },
        modifier = modifier
            .size(32.dp)
            .testTag(testTag)
    ) {
        val backgroundColor = if (isClicked) checkedColor else uncheckedColor

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isClicked && !reduceMotion) {
                // Stroke Drawing Animation Canvas
                Canvas(modifier = Modifier.size(14.dp)) {
                    val p = progress.value
                    val strokeWidthPx = 2.dp.toPx()

                    val startX = size.width * 0.25f
                    val startY = size.height * 0.5f
                    val midX = size.width * 0.45f
                    val midY = size.height * 0.7f
                    val endX = size.width * 0.8f
                    val endY = size.height * 0.3f

                    if (p > 0f) {
                        if (p <= 0.4f) {
                            // Animating Line 1
                            val fraction = p / 0.4f
                            val curX = startX + (midX - startX) * fraction
                            val curY = startY + (midY - startY) * fraction
                            drawLine(
                                color = Color.White,
                                start = Offset(startX, startY),
                                end = Offset(curX, curY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                        } else {
                            // Line 1 is fully drawn
                            drawLine(
                                color = Color.White,
                                start = Offset(startX, startY),
                                end = Offset(midX, midY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                            // Animating Line 2
                            val fraction = (p - 0.4f) / 0.6f
                            val curX = midX + (endX - midX) * fraction
                            val curY = midY + (endY - midY) * fraction
                            drawLine(
                                color = Color.White,
                                start = Offset(midX, midY),
                                end = Offset(curX, curY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Complete",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
