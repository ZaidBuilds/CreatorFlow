package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Lead
import com.example.data.LeadMessage
import com.example.data.OutreachStep
import com.example.data.LeadUtils
import com.example.ui.viewmodel.CreatorFlowViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LeadScreens(
    viewModel: CreatorFlowViewModel,
    modifier: Modifier = Modifier
) {
    var isCreatingNewLead by remember { mutableStateOf(false) }
    val selectedLeadId by viewModel.selectedLeadId.collectAsState()

    AnimatedContent(
        targetState = Pair(selectedLeadId, isCreatingNewLead),
        transitionSpec = {
            val getOrder = { state: Pair<Long?, Boolean> ->
                val (selectedId, creating) = state
                when {
                    creating -> 2
                    selectedId != null -> 1
                    else -> 0
                }
            }
            val initialStateOrder = getOrder(initialState)
            val targetStateOrder = getOrder(targetState)
            val direction = if (targetStateOrder >= initialStateOrder) 1 else -1

            slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetX = { it * direction }
            ) + fadeIn(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) togetherWith slideOutHorizontally(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                targetOffsetX = { -it * direction }
            ) + fadeOut(
                animationSpec = spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        },
        label = "CRMSubNavigation"
    ) { (selectedId, creating) ->
        when {
            creating -> LeadCreatorScreen(
                viewModel = viewModel,
                onDismiss = { isCreatingNewLead = false }
            )
            selectedId != null -> LeadDetailScreen(
                viewModel = viewModel,
                onBack = { viewModel.selectLead(0) } // Clears active lead selection (passing 0-Long handles it properly in flatMapLatest fallback rules)
            )
            else -> LeadsListScreen(
                viewModel = viewModel,
                onGoToLead = { id -> viewModel.selectLead(id) },
                onAddLead = { isCreatingNewLead = true }
            )
        }
    }
}

// 1. LEADS SUMMARY LIST VIEW
@Composable
fun LeadsListScreen(
    viewModel: CreatorFlowViewModel,
    onGoToLead: (Long) -> Unit,
    onAddLead: () -> Unit
) {
    val leads by viewModel.allLeads.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("All") }
    var selectedPlatform by remember { mutableStateOf("All") }

    val statuses = listOf("All", "New", "Contacted", "Warm", "Call Booked", "Closed-Won", "Closed-Lost")
    val platforms = listOf("All", "LinkedIn", "X", "Email", "WhatsApp")

    val filteredLeads = leads.filter { lead ->
        val matchesSearch = lead.name.contains(searchQuery, ignoreCase = true) ||
                lead.notes.contains(searchQuery, ignoreCase = true)
        val matchesStatus = selectedStatus == "All" || lead.status == selectedStatus
        val matchesPlatform = selectedPlatform == "All" || lead.platform == selectedPlatform
        matchesSearch && matchesStatus && matchesPlatform
    }

    // AI Sourcing dialog states
    var showAiSourcer by remember { mutableStateOf(false) }
    var searchProfile by remember { mutableStateOf("SaaS Founders & AI Agency Owners") }
    var sourcedName by remember { mutableStateOf("") }
    var sourcedPlatform by remember { mutableStateOf("LinkedIn") }
    var sourcedLink by remember { mutableStateOf("") }
    var sourcedNotes by remember { mutableStateOf("") }
    var isSourcing by remember { mutableStateOf(false) }
    var sourcingComplete by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFCFB))
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pocket CRM", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F))
                    Text("Centralize your leads and automated follow-ups", fontSize = 13.sp, color = Color(0xFF64748B))
                }

                // AI Lead Finder Button
                IconButton(
                    onClick = { showAiSourcer = true },
                    modifier = Modifier.testTag("open_ai_lead_finder_btn")
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "AI Lead Finder",
                        tint = Color(0xFF6750A4)
                    )
                }
            }

            // AI Lead Sourcing Dialog
            if (showAiSourcer) {
                AlertDialog(
                    onDismissRequest = {
                        showAiSourcer = false
                        isSourcing = false
                        sourcingComplete = false
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF6750A4))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Lead Sourcing", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    text = {
                        Column {
                            Text(
                                "Describe your ideal prospect segment. The AI will look up or craft a highly validated lead with specific business pain points.",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = searchProfile,
                                onValueChange = { searchProfile = it },
                                label = { Text("Search Profile / Niche Tag", fontSize = 12.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF6750A4),
                                    unfocusedBorderColor = Color(0xFFE2E8F0)
                                )
                            )

                            if (isSourcing) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = Color(0xFF6750A4), modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Analyzing matching parameters...", fontSize = 11.sp, color = Color(0xFF64748B))
                                }
                            }

                            if (sourcingComplete) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(sourcedName, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 14.sp)
                                            SuggestionChip(
                                                onClick = {},
                                                label = { Text(sourcedPlatform, fontSize = 10.sp) },
                                                colors = SuggestionChipDefaults.suggestionChipColors(
                                                    containerColor = Color(0xFFEFF6FF),
                                                    labelColor = Color(0xFF1E40AF)
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(sourcedLink, color = Color(0xFF3B82F6), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(sourcedNotes, color = Color(0xFF475569), fontSize = 11.sp, lineHeight = 16.sp)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        if (sourcingComplete) {
                            Button(
                                onClick = {
                                    viewModel.addLead(
                                        name = sourcedName,
                                        platform = sourcedPlatform,
                                        profileLink = sourcedLink,
                                        status = "New",
                                        source = "AI Finder",
                                        notes = sourcedNotes
                                    )
                                    showAiSourcer = false
                                    sourcingComplete = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                            ) {
                                Text("Import to Pocket CRM")
                            }
                        } else {
                            Button(
                                onClick = {
                                    isSourcing = true
                                    viewModel.generateAiLead(searchProfile) { name, plat, link, notes ->
                                        sourcedName = name
                                        sourcedPlatform = plat
                                        sourcedLink = link
                                        sourcedNotes = notes
                                        isSourcing = false
                                        sourcingComplete = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                                enabled = !isSourcing
                            ) {
                                Text("Source via Gemini")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAiSourcer = false
                                isSourcing = false
                                sourcingComplete = false
                            }
                        ) {
                            Text("Dismiss", color = Color(0xFF64748B))
                        }
                    },
                    containerColor = Color.White
                )
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by name, tags or notes...", color = Color(0xFF64748B)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF6750A4)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .testTag("lead_search_bar"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1C1B1F),
                    unfocusedTextColor = Color(0xFF1C1B1F),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedLabelColor = Color(0xFF6750A4),
                    unfocusedLabelColor = Color(0xFF64748B),
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filters
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                // Status chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    items(statuses) { status ->
                        val isSelected = selectedStatus == status
                        FilterChipLite(
                            text = status,
                            isSelected = isSelected,
                            onSelected = { selectedStatus = status },
                            tag = "crm_status_$status"
                        )
                    }
                }

                // Platform chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    items(platforms) { platform ->
                        val isSelected = selectedPlatform == platform
                        FilterChipLite(
                            text = platform,
                            isSelected = isSelected,
                            onSelected = { selectedPlatform = platform },
                            tag = "crm_platform_$platform"
                        )
                    }
                }
            }

            // Leads list
            if (filteredLeads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Default.People, contentDescription = "Empty CRM", tint = Color(0xFF94A3B8), modifier = Modifier.size(72.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No creators or agency leads yet.",
                            color = Color(0xFF1C1B1F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the '+' button to capture outreach prospects from LinkedIn, X, or email and assign automated tasks.",
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(filteredLeads, key = { it.id }) { lead ->
                        LeadCardRow(lead = lead, onClick = { onGoToLead(lead.id) })
                    }
                }
            }
        }

        // FAB to Add Lead
        FloatingActionButton(
            onClick = onAddLead,
            containerColor = Color(0xFF6750A4),
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 100.dp)
                .testTag("add_lead_fab")
        ) {
            Icon(Icons.Default.PersonAdd, contentDescription = "Add CRM lead", modifier = Modifier.size(24.dp))
        }
    }
}

// 2. LEAD CREATOR VIEW
@Composable
fun LeadCreatorScreen(
    viewModel: CreatorFlowViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf("LinkedIn") }
    var profileLink by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("New") }
    var source by remember { mutableStateOf("Outbound DM") }
    var notes by remember { mutableStateOf("") }

    val platforms = listOf("LinkedIn", "X", "Email", "WhatsApp", "Other")
    val statuses = listOf("New", "Contacted", "Warm", "Call Booked", "Closed-Won", "Closed-Lost")

    Scaffold(
        containerColor = Color(0xFFFDFCFB),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF7F2FA))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("creator_lead_back")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1C1B1F))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Add Lead Profile", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF1C1B1F))
                }

                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addLead(name, selectedPlatform, profileLink, selectedStatus, source, notes)
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                    modifier = Modifier.testTag("save_lead_btn")
                ) {
                    Text("Save Lead", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFDFCFB))
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(24.dp)
        ) {
            // Name Input
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Lead's Full Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lead_name_input")
                    .padding(bottom = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1C1B1F),
                    unfocusedTextColor = Color(0xFF1C1B1F),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedLabelColor = Color(0xFF6750A4),
                    unfocusedLabelColor = Color(0xFF64748B),
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Platform selections
            Text("Outreach channel", color = Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(platforms) { platform ->
                    val isSelected = selectedPlatform == platform
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) Color(0xFF6750A4) else Color(0xFFF1F5F9),
                        modifier = Modifier
                            .clickable { selectedPlatform = platform }
                            .testTag("creator_platform_$platform")
                    ) {
                        Text(
                            platform,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Profile Link / Social URL
            OutlinedTextField(
                value = profileLink,
                onValueChange = { profileLink = it },
                label = { Text("Profile Link / Email address") },
                placeholder = { Text("https://linkedin.com/in/...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lead_link_input")
                    .padding(bottom = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1C1B1F),
                    unfocusedTextColor = Color(0xFF1C1B1F),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedLabelColor = Color(0xFF6750A4),
                    unfocusedLabelColor = Color(0xFF64748B),
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Status chip dropdown mapping
            Text("Lead Funnel status", color = Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(statuses) { status ->
                    val isSelected = selectedStatus == status
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) Color(0xFF10B981) else Color(0xFFF1F5F9),
                        modifier = Modifier
                            .clickable { selectedStatus = status }
                            .testTag("creator_status_$status")
                    ) {
                        Text(
                            status,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Lead Source
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                label = { Text("Lead traffic Source") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lead_source_input")
                    .padding(bottom = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1C1B1F),
                    unfocusedTextColor = Color(0xFF1C1B1F),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedLabelColor = Color(0xFF6750A4),
                    unfocusedLabelColor = Color(0xFF64748B),
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Notes / Project Context
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Internal Notes") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .testTag("lead_notes_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1C1B1F),
                    unfocusedTextColor = Color(0xFF1C1B1F),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedLabelColor = Color(0xFF6750A4),
                    unfocusedLabelColor = Color(0xFF64748B),
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp),
                maxLines = 5
            )
        }
    }
}

// 3. LEAD DETAIL SCREEN (TIMELINE + SEQUENCES WORKFLOW)
@Composable
fun LeadDetailScreen(
    viewModel: CreatorFlowViewModel,
    onBack: () -> Unit
) {
    val lead by viewModel.selectedLead.collectAsState()
    val messages by viewModel.activeLeadMessages.collectAsState()
    val steps by viewModel.activeLeadSteps.collectAsState()
    val aiLoading by viewModel.aiLoading.collectAsState()

    var activeTab by remember { mutableStateOf("timeline") } // "timeline", "sequence"
    var editableStatusDialog by remember { mutableStateOf(false) }

    // Dynamic field variables for message logs
    var msgContent by remember { mutableStateOf("") }
    var msgChannelDirection by remember { mutableStateOf("Outbound") }
    var msgChannelType by remember { mutableStateOf("DM") }

    // Custom step creator parameters
    var showAddStepDialog by remember { mutableStateOf(false) }
    var newStepType by remember { mutableStateOf("DM") }
    var newStepTemplate by remember { mutableStateOf("") }
    var newStepDelayDays by remember { mutableStateOf(3) }

    val activeLead = lead ?: return

    Scaffold(
        containerColor = Color(0xFFFDFCFB),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF7F2FA))
                    .statusBarsPadding()
            ) {
                // Main top row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back")) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1C1B1F))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(activeLead.name, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF1C1B1F))
                    }

                    // Status editor chip
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when (activeLead.status.lowercase()) {
                            "closed-won", "won" -> Color(0xFFD1FAE5)
                            "closed-lost" -> Color(0xFFFEE2E2)
                            "call booked" -> Color(0xFFFDF4FF)
                            "warm" -> Color(0xFFFEF9C3)
                            "contacted" -> Color(0xFFDBEAFE)
                            else -> Color(0xFFF1F5F9)
                        },
                        modifier = Modifier
                            .clickable { editableStatusDialog = true }
                            .testTag("lead_status_chip")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                activeLead.status,
                                color = when (activeLead.status.lowercase()) {
                                    "closed-won", "won" -> Color(0xFF065F46)
                                    "closed-lost" -> Color(0xFF991B1B)
                                    "call booked" -> Color(0xFF701A75)
                                    "warm" -> Color(0xFF854D0E)
                                    "contacted" -> Color(0xFF1E40AF)
                                    else -> Color(0xFF374151)
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = when (activeLead.status.lowercase()) {
                                    "closed-won", "won" -> Color(0xFF065F46)
                                    "closed-lost" -> Color(0xFF991B1B)
                                    "call booked" -> Color(0xFF701A75)
                                    "warm" -> Color(0xFF854D0E)
                                    "contacted" -> Color(0xFF1E40AF)
                                    else -> Color(0xFF374151)
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Lead quick stats row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Traffic: ${activeLead.source.ifBlank { "Unassigned" }}", fontSize = 12.sp, color = Color(0xFF64748B))
                    Text("Channel: ${activeLead.platform}", fontSize = 12.sp, color = Color(0xFF64748B))
                    Text("Created: " + SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(activeLead.createdAt)), fontSize = 12.sp, color = Color(0xFF64748B))
                }

                // Cold Lead Threshold Picker Row & Flag Indicator
                var thresholdDays by remember { mutableStateOf(7) }
                val lastContactDate = activeLead.lastContactedDate ?: activeLead.createdAt
                val elapsedDays = ((System.currentTimeMillis() - lastContactDate) / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
                val isCold = LeadUtils.isLeadCold(activeLead, thresholdDays)
                val aiReEngageText by viewModel.aiReEngageResult.collectAsState()
                var showReEngageDialog by remember { mutableStateOf(false) }
                var editedText by remember { mutableStateOf("") }

                LaunchedEffect(aiReEngageText) {
                    if (aiReEngageText.isNotEmpty()) {
                        editedText = aiReEngageText
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cold threshold:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF475569)
                    )
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 5, 7, 14, 30).forEach { days ->
                            val isSelected = thresholdDays == days
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xFFD97706) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clickable { thresholdDays = days }
                                    .testTag("threshold_chip_${days}")
                            ) {
                                Text(
                                    text = "${days}d",
                                    color = if (isSelected) Color.White else Color(0xFF475569),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (isCold) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)), // Creamy warm amber
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("cold_lead_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Warning",
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Cold Lead alert!",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                                Text(
                                    text = "No contact for $elapsedDays days (threshold: $thresholdDays days). Try warming them up with personal touch.",
                                    fontSize = 11.sp,
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.generateReEngagementMessage(activeLead)
                                    showReEngageDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("ai_reengage_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "AI Re-engage",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (showReEngageDialog) {
                    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
                    val context = androidx.compose.ui.platform.LocalContext.current
                    
                    AlertDialog(
                        onDismissRequest = { 
                            showReEngageDialog = false 
                            viewModel.clearReEngageResult()
                            editedText = ""
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Personalized Follow-up",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        },
                        text = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Gemini AI designed a custom message aligned with ${activeLead.name}'s context notes:",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                                
                                if (aiLoading && aiReEngageText.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = Color(0xFFD97706))
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = editedText,
                                        onValueChange = { editedText = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .testTag("ai_reengage_output_box"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF1C1B1F),
                                            unfocusedTextColor = Color(0xFF1C1B1F),
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = Color(0xFFD97706),
                                            unfocusedBorderColor = Color(0xFFE2E8F0)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        showReEngageDialog = false
                                        viewModel.clearReEngageResult()
                                        editedText = ""
                                    }
                                ) {
                                    Text("Cancel", color = Color(0xFF64748B))
                                }
                                
                                Spacer(modifier = Modifier.width(4.dp))
                                
                                Button(
                                    onClick = {
                                        if (editedText.isNotEmpty()) {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(editedText))
                                            android.widget.Toast.makeText(context, "Copied follow-up to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("ai_reengage_copy_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = Color(0xFF475569),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", color = Color(0xFF475569), fontSize = 12.sp)
                                }
                                
                                Spacer(modifier = Modifier.width(4.dp))
                                
                                Button(
                                    onClick = {
                                        if (editedText.isNotEmpty()) {
                                            viewModel.sendMessageOrNote(
                                                direction = "Outbound",
                                                channel = activeLead.platform,
                                                content = editedText
                                            )
                                            android.widget.Toast.makeText(context, "Logged to interaction history!", android.widget.Toast.LENGTH_SHORT).show()
                                            showReEngageDialog = false
                                            viewModel.clearReEngageResult()
                                            editedText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("ai_reengage_log_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Log Outbound", color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Segment Tab Bar Selector
                TabRow(
                    selectedTabIndex = if (activeTab == "timeline") 0 else 1,
                    containerColor = Color(0xFFF7F2FA),
                    contentColor = Color(0xFF6750A4)
                ) {
                    Tab(
                        selected = activeTab == "timeline",
                        onClick = { activeTab = "timeline" },
                        text = { Text("Interaction History", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (activeTab == "timeline") Color(0xFF6750A4) else Color(0xFF64748B)) },
                        modifier = Modifier.testTag("tab_timeline")
                    )
                    Tab(
                        selected = activeTab == "sequence",
                        onClick = { activeTab = "sequence" },
                        text = { Text("Outreach Process", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (activeTab == "sequence") Color(0xFF6750A4) else Color(0xFF64748B)) },
                        modifier = Modifier.testTag("tab_sequence")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFDFCFB))
        ) {
            when (activeTab) {
                "timeline" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Segment messages scroll
                        if (messages.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("No logged messages or comments. Try sending your first message below.", color = Color(0xFF64748B), fontSize = 13.sp, textAlign = TextAlign.Center)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(messages) { msg ->
                                    ConversationRowItem(msg = msg)
                                }
                            }
                        }

                        // Bottom log box inputs
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F2FA)),
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Directions type chips picker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Outbound vs Inbound log
                                    listOf("Outbound", "Inbound").forEach { dir ->
                                        val isSelected = msgChannelDirection == dir
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) Color(0xFF6750A4) else Color(0xFFF1F5F9),
                                            modifier = Modifier.clickable { msgChannelDirection = dir }
                                        ) {
                                            Text(dir, color = if (isSelected) Color.White else Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // Channels logging details picker
                                    listOf("DM", "Email", "WhatsApp", "Other").forEach { type ->
                                        val isSelected = msgChannelType == type
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) Color(0xFF10B981) else Color(0xFFF1F5F9),
                                            modifier = Modifier.clickable { msgChannelType = type }
                                        ) {
                                            Text(type, color = if (isSelected) Color.White else Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Active input row send message
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = msgContent,
                                        onValueChange = { msgContent = it },
                                        placeholder = { Text("Register outbound DM or inbound comment...", fontSize = 13.sp, color = Color(0xFF64748B)) },
                                        modifier = Modifier.weight(1f).testTag("note_input_box"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color(0xFF1C1B1F),
                                            unfocusedTextColor = Color(0xFF1C1B1F),
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = Color(0xFF6750A4),
                                            unfocusedBorderColor = Color(0xFFE2E8F0)
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )

                                    IconButton(
                                        onClick = {
                                            if (msgContent.isNotBlank()) {
                                                viewModel.sendMessageOrNote(msgChannelDirection, msgChannelType, msgContent)
                                                msgContent = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .size(46.dp)
                                            .background(Color(0xFF6750A4), CircleShape)
                                            .testTag("send_note_btn")
                                    ) {
                                        Icon(Icons.Default.Send, contentDescription = "Log outreach", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                "sequence" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(16.dp))

                            // AI Outreach generation block header
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E8FF)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("AI Sequence Builder", fontWeight = FontWeight.Bold, color = Color(0xFF21005D), fontSize = 14.sp)
                                        Text("Generate customized multi-step messaging based on niches context.", fontSize = 11.sp, color = Color(0xFF6B21A8))
                                    }

                                    if (aiLoading) {
                                        CircularProgressIndicator(color = Color(0xFF6750A4), modifier = Modifier.size(24.dp))
                                    } else {
                                        Button(
                                            onClick = {
                                                val nicheAudienceContext = "Niche of Prospect: ${activeLead.notes}. My Focus Niche: creator outreach tools."
                                                viewModel.generateAiOutreachSequence(nicheAudienceContext)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9D5FF)),
                                            modifier = Modifier.testTag("generate_ai_sequence_btn")
                                        ) {
                                            Text("Generate", fontSize = 12.sp, color = Color(0xFF21005D), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Sequence steps lists
                            if (steps.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No steps configured. Generate with AI or add standard sequence manually below.", color = Color(0xFF64748B), fontSize = 13.sp, textAlign = TextAlign.Center)
                                }
                            } else {
                                steps.forEach { step ->
                                    SequenceStepRow(
                                        step = step,
                                        onToggleStatus = {
                                            val currentStatus = step.status
                                            val nextStatus = if (currentStatus == "Pending") "Done" else "Pending"
                                            viewModel.updateStepStatus(step, nextStatus)
                                        }
                                    )
                                }
                            }
                        }

                        // Manual actions builder bottom row
                        Column(modifier = Modifier.padding(bottom = 32.dp)) {
                            OutlinedButton(
                                onClick = { showAddStepDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("manual_add_step_btn"),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF6750A4)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF6750A4)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.AddTask, contentDescription = null, tint = Color(0xFF6750A4))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Outreach Step Manually", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Editable status selectors dialog modal
    if (editableStatusDialog) {
        AlertDialog(
            onDismissRequest = { editableStatusDialog = false },
            title = { Text("Update CRM Pipeline Status", color = Color(0xFF1C1B1F), fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("New", "Contacted", "Warm", "Call Booked", "Closed-Won", "Closed-Lost").forEach { statusOption ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (activeLead.status == statusOption) Color(0xFF6750A4) else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateLeadStatus(activeLead.id, statusOption)
                                    editableStatusDialog = false
                                }
                                .testTag("update_to_$statusOption")
                        ) {
                            Text(statusOption, color = if (activeLead.status == statusOption) Color.White else Color(0xFF1C1B1F), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            containerColor = Color.White
        )
    }

    // Dialog setup for manual outreach step addition
    if (showAddStepDialog) {
        AlertDialog(
            onDismissRequest = { showAddStepDialog = false },
            title = { Text("Create Outreach Process Step", color = Color(0xFF1C1B1F), fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select Step Type:", color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(listOf("DM", "Email", "Comment Reply", "WhatsApp")) { type ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (newStepType == type) Color(0xFF6750A4) else Color(0xFFF1F5F9),
                                modifier = Modifier.clickable { newStepType = type }
                            ) {
                                Text(type, fontSize = 12.sp, color = if (newStepType == type) Color.White else Color(0xFF64748B), modifier = Modifier.padding(8.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Insert Pro Outreach Formula:", color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val templates = listOf(
                            Pair("Value Drop", "Hey ${activeLead.name}! I built a visual workflow solving custom pipeline delays for creators. Mind if I drop a 60s screen recording highlighting it?"),
                            Pair("Sincere Collab", "Hey ${activeLead.name}, loved your latest post about scaling CRM teams. I'm building a mobile companion for creators; would love to map your perspective!"),
                            Pair("Short Hook", "Quick question, ${activeLead.name} - are you still spending hours manually shifting conversation statuses across platforms, or are you automating this yet?"),
                            Pair("Direct Audit", "Hey ${activeLead.name} - audited your recent newsletter issues. Crafted 3 quick social hooks for your next topic ideas. Happy to send them over if you want!")
                        )
                        items(templates) { (titleText, bodyText) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF3E8FF),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8B4FE)),
                                modifier = Modifier.clickable {
                                    newStepTemplate = bodyText
                                }
                            ) {
                                Text(
                                    titleText,
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B21A8),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = newStepTemplate,
                        onValueChange = { newStepTemplate = it },
                        label = { Text("Template Outreach Message Body") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("new_step_template_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF1C1B1F),
                            unfocusedTextColor = Color(0xFF1C1B1F),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF6750A4),
                            unfocusedBorderColor = Color(0xFFE2E8F0)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Delay before executing this step:", color = Color(0xFF64748B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1, 2, 3, 5, 7)) { days ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (newStepDelayDays == days) Color(0xFF10B981) else Color(0xFFF1F5F9),
                                modifier = Modifier.clickable { newStepDelayDays = days }
                            ) {
                                Text("$days days", fontSize = 11.sp, color = if (newStepDelayDays == days) Color.White else Color(0xFF64748B), modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newStepTemplate.isNotBlank()) {
                            viewModel.addCustomOutreachStep(newStepType, newStepTemplate, newStepDelayDays)
                            newStepTemplate = ""
                            showAddStepDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_manual_step_btn")
                ) {
                    Text("Add Step", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStepDialog = false }) { Text("Cancel", color = Color(0xFF64748B)) }
            },
            containerColor = Color.White
        )
    }
}


// --- REUSABLE LEAD COMPONENT CARDWS ---

@Composable
fun LeadCardRow(
    lead: Lead,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Channel indicator circle profile
            Surface(
                shape = CircleShape,
                color = when (lead.platform.lowercase()) {
                    "linkedin" -> Color(0xFFEFF6FF)
                    "whatsapp" -> Color(0xFFEFFDF5)
                    "email" -> Color(0xFFFEE2E2)
                    else -> Color(0xFFF1F5F9)
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = lead.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = when (lead.platform.lowercase()) {
                            "linkedin" -> Color(0xFF2563EB)
                            "whatsapp" -> Color(0xFF059669)
                            "email" -> Color(0xFFDC2626)
                            else -> Color(0xFF64748B)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lead.name,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1B1F),
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = lead.notes.ifBlank { "No description logged" },
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Funnel Badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when (lead.status.lowercase()) {
                    "closed-won", "won" -> Color(0xFFD1FAE5)
                    "closed-lost" -> Color(0xFFFEE2E2)
                    "call booked" -> Color(0xFFFDF4FF)
                    "warm" -> Color(0xFFFEF9C3)
                    "contacted" -> Color(0xFFDBEAFE)
                    else -> Color(0xFFF1F5F9)
                }
            ) {
                Text(
                    lead.status.uppercase(),
                    color = when (lead.status.lowercase()) {
                        "closed-won", "won" -> Color(0xFF065F46)
                        "closed-lost" -> Color(0xFF991B1B)
                        "call booked" -> Color(0xFF701A75)
                        "warm" -> Color(0xFF854D0E)
                        "contacted" -> Color(0xFF1E40AF)
                        else -> Color(0xFF374151)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun ConversationRowItem(msg: LeadMessage) {
    val isOutbound = msg.direction.equals("Outbound", ignoreCase = true)
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOutbound) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (isOutbound) 12.dp else 0.dp,
                bottomEnd = if (isOutbound) 0.dp else 12.dp
            ),
            color = if (isOutbound) Color(0xFFF3E8FF) else Color(0xFFF1F5F9),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOutbound) "You via ${msg.channel}" else "Prospect via ${msg.channel}",
                        color = if (isOutbound) Color(0xFF6750A4) else Color(0xFF64748B),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(msg.sentAt)),
                        color = Color(0xFF64748B),
                        fontSize = 8.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.content,
                    color = Color(0xFF1C1B1F),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun SequenceStepRow(
    step: OutreachStep,
    onToggleStatus: () -> Unit
) {
    val isCompleted = step.status.equals("Done", ignoreCase = true)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive circle toggle status checkmark
            IconButton(
                onClick = onToggleStatus,
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        if (isCompleted) Color(0xFF10B981) else Color(0xFFF1F5F9),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (isCompleted) Color.White else Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Step ${step.stepOrder}: ${step.stepType}",
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) Color(0xFF94A3B8) else Color(0xFF1C1B1F),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Delayed ${step.delayDays}d",
                        color = Color(0xFF6750A4),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = step.templateText,
                    fontSize = 12.sp,
                    color = if (isCompleted) Color(0xFF94A3B8) else Color(0xFF64748B),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
