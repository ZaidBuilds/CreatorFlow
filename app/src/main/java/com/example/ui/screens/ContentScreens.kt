package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.data.ContentPost
import com.example.ui.viewmodel.CreatorFlowViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ContentScreens(
    viewModel: CreatorFlowViewModel,
    modifier: Modifier = Modifier
) {
    // Sub-routing states: "list", "editor", "calendar"
    var currentSubScreen by remember { mutableStateOf("list") }
    var editingPost by remember { mutableStateOf<ContentPost?>(null) }

    AnimatedContent(
        targetState = currentSubScreen,
        transitionSpec = {
            val order = mapOf("list" to 0, "calendar" to 1, "editor" to 2)
            val initialStateOrder = order[initialState] ?: 0
            val targetStateOrder = order[targetState] ?: 0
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
        label = "ContentSubNavigation"
    ) { screen ->
        when (screen) {
            "list" -> ContentListScreen(
                viewModel = viewModel,
                onAddPost = {
                    editingPost = null
                    currentSubScreen = "editor"
                },
                onEditPost = { post ->
                    editingPost = post
                    currentSubScreen = "editor"
                },
                onToggleCalendar = { currentSubScreen = "calendar" }
            )
            "editor" -> PostEditorScreen(
                viewModel = viewModel,
                post = editingPost,
                onBack = { currentSubScreen = "list" }
            )
            "calendar" -> ContentCalendarScreen(
                viewModel = viewModel,
                onBack = { currentSubScreen = "list" },
                onEditPost = { post ->
                    editingPost = post
                    currentSubScreen = "editor"
                }
            )
        }
    }
}

// 1. CONTENT LIST WORKFLOW
@Composable
fun ContentListScreen(
    viewModel: CreatorFlowViewModel,
    onAddPost: () -> Unit,
    onEditPost: (ContentPost) -> Unit,
    onToggleCalendar: () -> Unit
) {
    val posts by viewModel.allPosts.collectAsState()

    var selectedStatus by remember { mutableStateOf("All") }
    var selectedPlatform by remember { mutableStateOf("All") }

    val statuses = listOf("All", "Idea", "Draft", "Scheduled", "Posted")
    val platforms = listOf("All", "LinkedIn", "X", "Instagram", "Other")

    val filteredPosts = posts.filter { post ->
        val matchStatus = selectedStatus == "All" || post.status.equals(selectedStatus, ignoreCase = true)
        val matchPlatform = selectedPlatform == "All" || post.platform.equals(selectedPlatform, ignoreCase = true)
        matchStatus && matchPlatform
    }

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
                Column {
                    Text("Content OS", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F))
                    Text("Your cross-platform ideas and scheduled posts", fontSize = 13.sp, color = Color(0xFF64748B))
                }

                IconButton(
                    onClick = onToggleCalendar,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .border(androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)), RoundedCornerShape(10.dp))
                        .testTag("content_calendar_toggle")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar view", tint = Color(0xFF6750A4))
                }
            }

            // Filters
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                // Status Row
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
                            tag = "status_$status"
                        )
                    }
                }

                // Platform Row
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
                            tag = "platform_$platform"
                        )
                    }
                }
            }

            // List of Posts
            if (filteredPosts.isEmpty()) {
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
                        Icon(Icons.Default.Feed, contentDescription = "Empty", tint = Color(0xFF94A3B8), modifier = Modifier.size(72.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No drafts or posts found.",
                            color = Color(0xFF1C1B1F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the '+' button to brainstorm content topics, write drafts, and run AI hook expansions.",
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
                    contentPadding = PaddingValues(bottom = 90.dp, top = 8.dp)
                ) {
                    items(filteredPosts, key = { it.id }) { post ->
                        PostCardRow(post = post, onClick = { onEditPost(post) })
                    }
                }
            }
        }

        // FAB to Add Post
        FloatingActionButton(
            onClick = onAddPost,
            containerColor = Color(0xFF6750A4),
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 100.dp)
                .testTag("add_post_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Content idea", modifier = Modifier.size(28.dp))
        }
    }
}

// 2. POST DRAFTING & AI HELPER EDITOR
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostEditorScreen(
    viewModel: CreatorFlowViewModel,
    post: ContentPost?,
    onBack: () -> Unit
) {
    val aiLoading by viewModel.aiLoading.collectAsState()
    val aiResponseText by viewModel.aiResult.collectAsState()

    var title by remember { mutableStateOf(post?.title ?: "") }
    var body by remember { mutableStateOf(post?.body ?: "") }
    var selectedPlatform by remember { mutableStateOf(post?.platform ?: "LinkedIn") }
    var selectedStatus by remember { mutableStateOf(post?.status ?: "Draft") }
    var tags by remember { mutableStateOf(post?.tags ?: "") }

    var scheduledForMillis by remember { mutableStateOf(post?.scheduledFor) }
    var showAiResultDialog by remember { mutableStateOf(false) }
    var aiActionType by remember { mutableStateOf("") } // "Hooks", "Rewrite", "Snippets"

    val platforms = listOf("LinkedIn", "X", "Instagram", "Other")
    val statuses = listOf("Idea", "Draft", "Scheduled", "Posted")

    // Show date picker state
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(aiResponseText) {
        if (aiResponseText.isNotEmpty()) {
            showAiResultDialog = true
        }
    }

    Scaffold(
        containerColor = Color(0xFFFDFCFB),
        topBar = {
            TopAppBar(
                title = { Text(if (post == null) "New Draft" else "Edit Post", color = Color(0xFF1C1B1F), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1C1B1F))
                    }
                },
                actions = {
                    if (post != null) {
                        IconButton(onClick = {
                            viewModel.deletePost(post)
                            onBack()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
                        }
                    }
                    Button(
                        onClick = {
                            if (post == null) {
                                viewModel.addPost(title, body, selectedPlatform, selectedStatus, scheduledForMillis, tags)
                            } else {
                                viewModel.updatePost(post.copy(title = title, body = body, platform = selectedPlatform, status = selectedStatus, scheduledFor = scheduledForMillis, tags = tags))
                            }
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        modifier = Modifier.padding(end = 8.dp).testTag("save_post_btn")
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF7F2FA))
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFDFCFB))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title or Topic") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_title_input")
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

            // Platform and Status rows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Platform selection dropdown mockup (uses row selection)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Select Platform", color = Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(platforms) { platform ->
                            val isSelected = selectedPlatform == platform
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) Color(0xFF6750A4) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clickable { selectedPlatform = platform }
                                    .testTag("platform_select_$platform")
                            ) {
                                Text(
                                    platform,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status selection
                Column(modifier = Modifier.weight(1f)) {
                    Text("Status", color = Color(0xFF64748B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(statuses) { status ->
                            val isSelected = selectedStatus == status
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) Color(0xFF10B981) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clickable {
                                        selectedStatus = status
                                        if (status == "Scheduled" && scheduledForMillis == null) {
                                            scheduledForMillis = System.currentTimeMillis() + 24 * 60 * 60 * 1000
                                        }
                                    }
                                    .testTag("status_select_$status")
                            ) {
                                Text(
                                    status,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Scheduled for Date Picker selector
            if (selectedStatus == "Scheduled") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Date", tint = Color(0xFF6750A4))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Scheduled Publish Date", fontSize = 11.sp, color = Color(0xFF64748B))
                            Text(
                                text = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault()).format(Date(scheduledForMillis ?: System.currentTimeMillis())),
                                color = Color(0xFF1C1B1F),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // Body Area Input
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("Write content body / copy text") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .testTag("post_body_input")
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
                maxLines = 15,
                shape = RoundedCornerShape(12.dp)
            )

            // Tags
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags (comma separated: e.g. lead-gen, personal)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_tags_input")
                    .padding(bottom = 24.dp),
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

            // AI Content Assistant Toolbar
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E8FF)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = Color(0xFF6750A4), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Content Co-pilot", fontWeight = FontWeight.Bold, color = Color(0xFF21005D), fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (aiLoading) {
                        LinearProgressIndicator(color = Color(0xFF6750A4), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    aiActionType = "Hooks"
                                    viewModel.generateHooks(title.ifBlank { "out outreach strategy" })
                                },
                                modifier = Modifier.weight(1f).testTag("ai_generate_hooks_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9D5FF)),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)
                            ) {
                                Text("Hooks", fontSize = 10.sp, color = Color(0xFF21005D), fontWeight = FontWeight.SemiBold)
                            }

                            Button(
                                onClick = {
                                    aiActionType = "Rewrite"
                                    viewModel.rewriteContent(body, "engaging & storytelling style")
                                },
                                modifier = Modifier.weight(1.3f).testTag("ai_rewrite_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9D5FF)),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)
                            ) {
                                Text("AI Rewrite", fontSize = 10.sp, color = Color(0xFF21005D), fontWeight = FontWeight.SemiBold)
                            }

                            Button(
                                onClick = {
                                    aiActionType = "Snippets"
                                    viewModel.generateTwitterSnippets(body)
                                },
                                modifier = Modifier.weight(1f).testTag("ai_snippets_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE9D5FF)),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)
                            ) {
                                Text("X Snippets", fontSize = 10.sp, color = Color(0xFF21005D), fontWeight = FontWeight.SemiBold)
                            }

                            Button(
                                onClick = {
                                    aiActionType = "Analysis"
                                    viewModel.analyzeDraft(body.ifBlank { "No content to analyze yet." })
                                },
                                modifier = Modifier.weight(1f).testTag("ai_analyze_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0E4FF)),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 6.dp)
                            ) {
                                Text("Analyze", fontSize = 10.sp, color = Color(0xFF001D36), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // AI generated suggestions model overlay
    if (showAiResultDialog) {
        val isAnalysis = aiActionType == "Analysis"
        AlertDialog(
            onDismissRequest = {
                showAiResultDialog = false
                viewModel.clearAiResult()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF6750A4))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = if (isAnalysis) "Copy Analysis Findings" else "Co-pilot suggests $aiActionType", color = Color(0xFF1C1B1F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (isAnalysis) {
                        var readability = "Grade 7 (Easy & Punchy)"
                        var sentiment = "Empowering & Action-Driven"
                        var keywords = listOf("CRM", "Prospects", "Friction")

                        val lines = aiResponseText.split("\n")
                        for (line in lines) {
                            if (line.startsWith("Readability:", ignoreCase = true)) {
                                readability = line.substringAfter(":").trim()
                            }
                            if (line.startsWith("Sentiment:", ignoreCase = true)) {
                                sentiment = line.substringAfter(":").trim()
                            }
                            if (line.startsWith("Keywords:", ignoreCase = true)) {
                                val kwPart = line.substringAfter(":").trim()
                                keywords = kwPart.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            }
                        }

                        Text("READABILITY SCORE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(4.dp))
                        SuggestionChip(
                            onClick = {},
                            label = { Text(readability, fontWeight = FontWeight.Bold) },
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFFEFF6FF), labelColor = Color(0xFF1E40AF))
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("EMOTIONAL TONE & SENTIMENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(4.dp))
                        SuggestionChip(
                            onClick = {},
                            label = { Text(sentiment, fontWeight = FontWeight.Bold) },
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFFD1FAE5), labelColor = Color(0xFF065F46))
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("EXTRACTED TOP KEYWORDS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            keywords.forEach { kw ->
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(kw) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFFF3E8FF), labelColor = Color(0xFF701A75))
                                )
                            }
                        }
                    } else {
                        Text(text = aiResponseText, color = Color(0xFF1C1B1F), fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!isAnalysis) {
                            if (aiActionType == "Rewrite") {
                                body = aiResponseText
                            } else {
                                body = "$aiResponseText\n\n$body"
                            }
                        }
                        showAiResultDialog = false
                        viewModel.clearAiResult()
                    },
                    modifier = Modifier.testTag("ai_result_apply")
                ) {
                    Text(if (isAnalysis) "Excellent" else "Apply/Merge into Body", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (!isAnalysis) {
                    TextButton(
                        onClick = {
                            showAiResultDialog = false
                            viewModel.clearAiResult()
                        }
                    ) {
                        Text("Cancel", color = Color(0xFF64748B))
                    }
                }
            },
            containerColor = Color.White,
            titleContentColor = Color(0xFF1C1B1F)
        )
    }

    // Date Picker Selector Dialog Setup (Mocked overlay for speed)
    if (showDatePicker) {
        AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = { Text("Pick scheduled date & time", color = Color(0xFF1C1B1F), fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Set publication delay:", color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1 Day", "3 Days", "7 Days", "Custom PM").forEach { delayLabel ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .clickable {
                                        val extraDays = when (delayLabel) {
                                            "1 Day" -> 1
                                            "3 Days" -> 3
                                            "7 Days" -> 7
                                            else -> 2
                                        }
                                        scheduledForMillis = System.currentTimeMillis() + extraDays * 24L * 60 * 60 * 1000
                                        showDatePicker = false
                                    }
                            ) {
                                Text(delayLabel, fontSize = 12.sp, color = Color(0xFF1C1B1F), modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Ok") }
            },
            containerColor = Color.White
        )
    }
}

// 3. CALENDAR WORKFLOW VIEW
@Composable
fun ContentCalendarScreen(
    viewModel: CreatorFlowViewModel,
    onBack: () -> Unit,
    onEditPost: (ContentPost) -> Unit
) {
    val posts by viewModel.allPosts.collectAsState()
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }

    val daysInMonth = remember(selectedDate) {
        val cal = selectedDate.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0-based index
        
        val list = mutableListOf<Calendar?>()
        for (i in 0 until firstDayOfWeek) {
            list.add(null) // Blank cells
        }
        for (i in 1..maxDays) {
            val cell = selectedDate.clone() as Calendar
            cell.set(Calendar.DAY_OF_MONTH, i)
            list.add(cell)
        }
        list
    }

    val selectedPostsForDay = remember(selectedDate, posts) {
        posts.filter { post ->
            val publishMillis = post.scheduledFor ?: post.createdAt
            val itemCal = Calendar.getInstance().apply { timeInMillis = publishMillis }
            itemCal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                    itemCal.get(Calendar.DAY_OF_MONTH) == selectedDate.get(Calendar.DAY_OF_MONTH) &&
                    itemCal.get(Calendar.MONTH) == selectedDate.get(Calendar.MONTH)
        }
    }

    Scaffold(
        containerColor = Color(0xFFFDFCFB),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF7F2FA))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_back")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1C1B1F))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("Planner Calendar", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF1C1B1F))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFDFCFB))
                .padding(24.dp)
        ) {
            // Month Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(selectedDate.time),
                    color = Color(0xFF1C1B1F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        val prev = selectedDate.clone() as Calendar
                        prev.add(Calendar.MONTH, -1)
                        selectedDate = prev
                    }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous Month", tint = Color(0xFF1C1B1F))
                    }

                    IconButton(onClick = {
                        val next = selectedDate.clone() as Calendar
                        next.add(Calendar.MONTH, 1)
                        selectedDate = next
                    }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Month", tint = Color(0xFF1C1B1F))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Weekday labels
            val weekdayLabels = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Calendar dates grid with dots indicators
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(daysInMonth) { date ->
                    if (date == null) {
                        Box(modifier = Modifier.aspectRatio(1f))
                    } else {
                        val hasPostStatus = remember(date, posts) {
                            val items = posts.filter { p ->
                                val ms = p.scheduledFor ?: p.createdAt
                                val c = Calendar.getInstance().apply { timeInMillis = ms }
                                c.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                                        c.get(Calendar.DAY_OF_MONTH) == date.get(Calendar.DAY_OF_MONTH) &&
                                        c.get(Calendar.MONTH) == date.get(Calendar.MONTH)
                             }
                            if (items.isEmpty()) null
                            else items.first().status
                        }

                        val isCurrentDay = remember(date) {
                            val now = Calendar.getInstance()
                            now.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                                    now.get(Calendar.DAY_OF_MONTH) == date.get(Calendar.DAY_OF_MONTH) &&
                                    now.get(Calendar.MONTH) == date.get(Calendar.MONTH)
                        }

                        val isSelectedDay = selectedDate.get(Calendar.DAY_OF_MONTH) == date.get(Calendar.DAY_OF_MONTH)

                        val cellModifier = if (isSelectedDay) {
                            Modifier.aspectRatio(1f)
                        } else {
                            Modifier
                                .aspectRatio(1f)
                                .border(androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)), RoundedCornerShape(10.dp))
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelectedDay) Color(0xFF6750A4) else Color.White,
                            modifier = cellModifier
                                .clickable { selectedDate = date }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = date.get(Calendar.DAY_OF_MONTH).toString(),
                                        color = if (isSelectedDay) Color.White else if (isCurrentDay) Color(0xFF6750A4) else Color(0xFF1C1B1F),
                                        fontWeight = if (isCurrentDay) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 14.sp
                                    )

                                    if (hasPostStatus != null) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when (hasPostStatus.lowercase()) {
                                                        "posted" -> Color(0xFF10B981)
                                                        "scheduled" -> Color(0xFF6750A4)
                                                        "draft" -> Color(0xFF3B82F6)
                                                        else -> Color(0xFF94A3B8)
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Posts for Selected Date title
            Text(
                text = "Posts publishing on " + SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(selectedDate.time),
                fontSize = 15.sp,
                color = Color(0xFF1C1B1F),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (selectedPostsForDay.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No posts scheduled or created for this date.", color = Color(0xFF64748B), fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(selectedPostsForDay, key = { it.id }) { post ->
                        PostCardRow(post = post, onClick = { onEditPost(post) })
                    }
                }
            }
        }
    }
}


// --- REUSABLE SUB-COMPONENTS ---

@Composable
fun FilterChipLite(
    text: String,
    isSelected: Boolean,
    onSelected: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF6750A4) else Color(0xFFF1F5F9),
        modifier = Modifier
            .clickable { onSelected() }
            .testTag(tag)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun PostCardRow(
    post: ContentPost,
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
            // Platform Icon mockup
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (post.platform.lowercase()) {
                    "linkedin" -> Color(0xFFEFF6FF)
                    "x" -> Color(0xFFF8FAFC)
                    "instagram" -> Color(0xFFFDF2F8)
                    else -> Color(0xFFF1F5F9)
                },
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val vectorIcon = when (post.platform.lowercase()) {
                        "linkedin" -> Icons.Default.ConnectWithoutContact
                        "x" -> Icons.Default.Launch
                        "instagram" -> Icons.Default.CameraAlt
                        else -> Icons.Default.Tag
                    }
                    Icon(
                        imageVector = vectorIcon,
                        contentDescription = post.platform,
                        tint = when (post.platform.lowercase()) {
                            "linkedin" -> Color(0xFF2563EB)
                            "x" -> Color(0xFF1E293B)
                            "instagram" -> Color(0xFFDB2777)
                            else -> Color(0xFF475569)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.title.ifBlank { "Untitled Post Topic" },
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = post.body.ifBlank { "No body drafted yet" },
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status chip tag
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when (post.status.lowercase()) {
                    "posted" -> Color(0xFFD1FAE5)
                    "scheduled" -> Color(0xFFE0E7FF)
                    "draft" -> Color(0xFFFEE2E2)
                    else -> Color(0xFFF1F5F9)
                },
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    post.status.uppercase(),
                    color = when (post.status.lowercase()) {
                        "posted" -> Color(0xFF065F46)
                        "scheduled" -> Color(0xFF3730A3)
                        "draft" -> Color(0xFF991B1B)
                        else -> Color(0xFF475569)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}
