package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.service.AuthService
import com.example.service.GeminiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CreatorFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val contentPostDao = db.contentPostDao()
    private val leadDao = db.leadDao()
    private val leadMessageDao = db.leadMessageDao()
    private val outreachStepDao = db.outreachStepDao()

    init {
        AuthService.init(application.applicationContext)
    }

    // ======================== MULTI-WORKSPACE & APP-GRADE OPERATIONAL STATE ========================

    private val _currentWorkspace = MutableStateFlow("Personal Solo")
    val currentWorkspace: StateFlow<String> = _currentWorkspace.asStateFlow()

    val workspaces = listOf("Personal Solo", "Apex SaaS Agency", "Content Client Alpha")

    fun selectWorkspace(ws: String) {
        _currentWorkspace.value = ws
    }

    val reduceMotion = MutableStateFlow(false)
    fun setReduceMotion(enabled: Boolean) {
        reduceMotion.value = enabled
    }

    val dailyStreakCount = MutableStateFlow(5)
    val completedTodayCount = MutableStateFlow(2)

    fun incrementCompletedToday() {
        completedTodayCount.value += 1
    }

    fun incrementStreak() {
        dailyStreakCount.value += 1
    }

    val winLibrary = MutableStateFlow<List<WinTemplate>>(listOf(
        WinTemplate(1, "Value Drop: Hey {Name}! I built a visual workflow solving custom pipeline delays for creators. Mind if I drop a 60s screen recording highlighting it?", "Kevin O.", "LinkedIn", "Call Booked"),
        WinTemplate(2, "Direct Audit: Hey {Name} - audited your recent newsletter issues. Crafted 3 quick social hooks for your next topic ideas. Happy to send them over if you want!", "Riana K.", "Email", "Call Booked")
    ))

    fun addWinTemplate(text: String, leadName: String, platform: String) {
        val current = winLibrary.value
        val nextId = (current.maxByOrNull { it.id }?.id ?: 0) + 1
        winLibrary.value = current + WinTemplate(nextId, text, leadName, platform)
    }

    // ======================== AUTHENTICATION STATE ========================

    private val _isUserLoggedIn = MutableStateFlow(AuthService.isLoggedIn())
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    private val _userProfile = MutableStateFlow(AuthService.getUserProfile())
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    fun handleLogin(email: String, name: String) {
        viewModelScope.launch {
            val profile = AuthService.login(email, name)
            db.userProfileDao().insertOrUpdateProfile(profile)
            _userProfile.value = profile
            _isUserLoggedIn.value = true
            insertSampleDataIfNeeded()
        }
    }

    fun handleSignup(email: String, name: String, niche: String, audience: String, platforms: List<String>) {
        viewModelScope.launch {
            val profile = AuthService.signup(email, name, niche, audience, platforms)
            db.userProfileDao().insertOrUpdateProfile(profile)
            _userProfile.value = profile
            _isUserLoggedIn.value = true
            insertSampleDataIfNeeded()
        }
    }

    fun handleLogout() {
        AuthService.logout()
        _userProfile.value = null
        _isUserLoggedIn.value = false
        viewModelScope.launch {
            db.userProfileDao().clearProfile()
        }
    }

    fun updateProfile(name: String, niche: String, targetAudience: String, platforms: String) {
        viewModelScope.launch {
            val email = _userProfile.value?.email ?: "user@creatorflow.com"
            val updated = UserProfile(email, name, niche, targetAudience, platforms)
            AuthService.saveProfile(updated)
            db.userProfileDao().insertOrUpdateProfile(updated)
            _userProfile.value = updated
        }
    }


    // ======================== CONTENT PLANNER STATE & CRUDS ========================

    val allPosts: StateFlow<List<ContentPost>> = combine(
        contentPostDao.getAllPostsFlow(),
        currentWorkspace
    ) { posts, ws ->
        posts.filter { it.workspace == ws }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addPost(title: String, body: String, platform: String, status: String, scheduledFor: Long?, tags: String) {
        viewModelScope.launch {
            val post = ContentPost(
                title = title,
                body = body,
                platform = platform,
                status = status,
                scheduledFor = scheduledFor,
                tags = tags,
                workspace = _currentWorkspace.value
            )
            contentPostDao.insertPost(post)
        }
    }

    fun updatePost(post: ContentPost) {
        viewModelScope.launch {
            contentPostDao.updatePost(post)
        }
    }

    fun deletePost(post: ContentPost) {
        viewModelScope.launch {
            contentPostDao.deletePost(post)
        }
    }


    // ======================== LEADS STATE & CRUDS ========================

    val allLeads: StateFlow<List<Lead>> = combine(
        leadDao.getAllLeadsFlow(),
        currentWorkspace
    ) { leads, ws ->
        leads.filter { it.workspace == ws }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently selected lead for detail screen
    private val _selectedLeadId = MutableStateFlow<Long?>(null)
    val selectedLeadId: StateFlow<Long?> = _selectedLeadId.asStateFlow()

    val selectedLead: StateFlow<Lead?> = _selectedLeadId
        .flatMapLatest { id ->
            if (id == null) flowOf<Lead?>(null)
            else leadDao.getLeadFlowById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectLead(id: Long) {
        _selectedLeadId.value = id
    }

    fun addLead(name: String, platform: String, profileLink: String, status: String, source: String, notes: String) {
        viewModelScope.launch {
            val lead = Lead(
                name = name,
                platform = platform,
                profileLink = profileLink,
                status = status,
                source = source,
                notes = notes,
                workspace = _currentWorkspace.value
            )
            val id = leadDao.insertLead(lead)
            createDefaultSequenceForLead(id, platform)
        }
    }

    fun updateLeadStatus(id: Long, newStatus: String) {
        viewModelScope.launch {
            val lead = leadDao.getLeadById(id)
            if (lead != null) {
                leadDao.updateLead(lead.copy(status = newStatus))
            }
        }
    }

    fun updateLeadDetails(id: Long, name: String, platform: String, link: String, status: String, source: String, notes: String) {
        viewModelScope.launch {
            val lead = leadDao.getLeadById(id)
            if (lead != null) {
                leadDao.updateLead(lead.copy(name = name, platform = platform, profileLink = link, status = status, source = source, notes = notes))
            }
        }
    }

    fun deleteLead(lead: Lead) {
        viewModelScope.launch {
            leadDao.deleteLead(lead)
            if (_selectedLeadId.value == lead.id) {
                _selectedLeadId.value = null
            }
        }
    }


    // ======================== LEAD INBOX MESSAGES & TIMELINE ========================

    val activeLeadMessages: StateFlow<List<LeadMessage>> = _selectedLeadId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else leadMessageDao.getMessagesForLeadFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sendMessageOrNote(direction: String, channel: String, content: String) {
        val leadId = _selectedLeadId.value ?: return
        viewModelScope.launch {
            val message = LeadMessage(
                leadId = leadId,
                direction = direction,
                channel = channel,
                content = content
            )
            leadMessageDao.insertMessage(message)
            
            // Log interaction as contact update
            val lead = leadDao.getLeadById(leadId)
            if (lead != null) {
                leadDao.updateLead(lead.copy(lastContactedDate = System.currentTimeMillis()))
            }
        }
    }


    // ======================== OUTREACH SEQUENCES & STEPS ========================

    val activeLeadSteps: StateFlow<List<OutreachStep>> = _selectedLeadId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else outreachStepDao.getStepsForLeadFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueSteps: StateFlow<List<OutreachStep>> = outreachStepDao.getDueStepsFlow(System.currentTimeMillis() + 24 * 60 * 60 * 1000) // Steps due within the next day or past
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ======================== OPERATIONAL QUEUE (UNIFIED INBOX) ========================

    val unifiedTasks: StateFlow<List<UnifiedTask>> = combine(
        dueSteps,
        allLeads,
        allPosts
    ) { currentDueSteps, currentLeads, currentPosts ->
        val list = mutableListOf<UnifiedTask>()

        // 1. Add all Pending outreach steps for active workspace leads
        currentDueSteps.filter { it.status == "Pending" }.forEach { step ->
            val lead = currentLeads.find { it.id == step.leadId }
            if (lead != null) {
                list.add(UnifiedTask.Outreach(step, lead))
            }
        }

        // 2. Add Content posts in "Idea" or "Draft" state for active workspace
        currentPosts.filter { it.status == "Idea" || it.status == "Draft" }.forEach { post ->
            list.add(UnifiedTask.ContentDraft(post))
        }

        // 3. Sort prioritized by Lead Status (Call Booked > Warm > New > etc)
        list.sortedWith { a, b ->
            val scoreA = when (a) {
                is UnifiedTask.Outreach -> {
                    when (a.lead.status) {
                        "Call Booked" -> 100
                        "Warm" -> 90
                        "New" -> 70
                        "Contacted" -> 60
                        else -> 50
                    }
                }
                is UnifiedTask.ContentDraft -> {
                    when (a.post.status) {
                        "Draft" -> 45
                        else -> 35
                    }
                }
            }
            val scoreB = when (b) {
                is UnifiedTask.Outreach -> {
                    when (b.lead.status) {
                        "Call Booked" -> 100
                        "Warm" -> 90
                        "New" -> 70
                        "Contacted" -> 60
                        else -> 50
                    }
                }
                is UnifiedTask.ContentDraft -> {
                    when (b.post.status) {
                        "Draft" -> 45
                        else -> 35
                    }
                }
            }
            scoreB.compareTo(scoreA) // descending order
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    fun updateStepStatus(step: OutreachStep, newStatus: String) {
        viewModelScope.launch {
            val updated = step.copy(
                status = newStatus,
                completedAt = if (newStatus == "Done") System.currentTimeMillis() else null
            )
            outreachStepDao.updateStep(updated)
            
            if (newStatus == "Done") {
                val lead = leadDao.getLeadById(step.leadId)
                if (lead != null) {
                    val updatedStatus = if (step.stepOrder == 1 && lead.status == "New") "Contacted" else lead.status
                    leadDao.updateLead(lead.copy(status = updatedStatus, lastContactedDate = System.currentTimeMillis()))
                }
            }
        }
    }

    fun addCustomOutreachStep(stepType: String, template: String, delayDays: Int) {
        val leadId = _selectedLeadId.value ?: return
        viewModelScope.launch {
            val steps = activeLeadSteps.value
            val nextOrder = (steps.maxByOrNull { it.stepOrder }?.stepOrder ?: 0) + 1
            val delayMillis = delayDays * 24L * 60 * 60 * 1000
            val step = OutreachStep(
                leadId = leadId,
                stepOrder = nextOrder,
                stepType = stepType,
                templateText = template,
                delayDays = delayDays,
                status = "Pending",
                dueDate = System.currentTimeMillis() + delayMillis
            )
            outreachStepDao.insertStep(step)
        }
    }

    private suspend fun createDefaultSequenceForLead(leadId: Long, platform: String) {
        val delayInDays = listOf(1, 3, 5)
        val types = when (platform.lowercase()) {
            "email" -> listOf("Email", "Email", "Email")
            "whatsapp" -> listOf("WhatsApp", "WhatsApp", "WhatsApp")
            else -> listOf("DM", "Comment Reply", "DM")
        }
        val templates = listOf(
            "Hey {Name}, saw your profile and loved your target audience focus. Let's connect!",
            "Hi {Name}, following up on my previous message. Offered a free 10-min niche analysis. Let me know!",
            "Hey {Name}, final nudge to see if you wanted to collaborate on client automation. Thanks!"
        )

        for (i in 0..2) {
            val delayMillis = delayInDays[i] * 24L * 60 * 60 * 1000
            val step = OutreachStep(
                leadId = leadId,
                stepOrder = i + 1,
                stepType = types[i],
                templateText = templates[i],
                delayDays = delayInDays[i],
                status = "Pending",
                dueDate = System.currentTimeMillis() + delayMillis
            )
            outreachStepDao.insertStep(step)
        }
    }

    fun generateAiOutreachSequence(nicheAudience: String) {
        val leadId = _selectedLeadId.value ?: return
        val currentLeadName = selectedLead.value?.name ?: "Prospect"
        viewModelScope.launch {
            _aiLoading.value = true
            val prompt = """
                Generate a highly customized 3-step outreach sequence for a cold Outreach target.
                Prospect Name: $currentLeadName
                Niche context of product/agency: $nicheAudience
                Keep the steps distinct, punchy and short suitable for DMs or emails.
                
                Respond in exactly this formatted layout:
                Step 1: [Step Type e.g. DM, Email] | [Template Message Body]
                Step 2: [Step Type e.g. Comment Reply, DM] | [Template Message Body]
                Step 3: [Step Type e.g. DM, WhatsApp] | [Template Message Body]
            """.trimIndent()

            val aiResponse = GeminiService.generate(prompt)
            
            // Delete current steps and populate AI generated ones
            outreachStepDao.deleteStepsForLead(leadId)

            val regex = "Step (\\d+):\\s*(.*?)\\s*\\|\\s*(.*)".toRegex()
            val lines = aiResponse.split("\n").filter { it.contains("Step") }
            
            var order = 1
            if (lines.isNotEmpty()) {
                for (line in lines) {
                    val matchResult = regex.find(line)
                    if (matchResult != null) {
                        val stepType = matchResult.groupValues[2]
                        val template = matchResult.groupValues[3]
                        val delay = order * 3
                        val delayMillis = delay * 24L * 60 * 60 * 1000
                        outreachStepDao.insertStep(
                            OutreachStep(
                                leadId = leadId,
                                stepOrder = order,
                                stepType = stepType,
                                templateText = template,
                                delayDays = delay,
                                status = "Pending",
                                dueDate = System.currentTimeMillis() + delayMillis
                            )
                        )
                        order++
                    }
                }
            }
            
            // If parsing failed or was empty, provide standard fallback steps
            if (order == 1) {
                createDefaultSequenceForLead(leadId, selectedLead.value?.platform ?: "LinkedIn")
            }
            _aiLoading.value = false
        }
    }


    // ======================== AI ASSISTANT TRIGGERS & LOADING ========================

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiResult = MutableStateFlow("")
    val aiResult: StateFlow<String> = _aiResult.asStateFlow()

    private val _aiReEngageResult = MutableStateFlow("")
    val aiReEngageResult: StateFlow<String> = _aiReEngageResult.asStateFlow()

    fun clearAiResult() {
        _aiResult.value = ""
    }

    fun clearReEngageResult() {
        _aiReEngageResult.value = ""
    }

    /**
     * Executes content generation to reconnect with cold leads.
     */
    fun generateReEngagementMessage(lead: Lead) {
        viewModelScope.launch {
            _aiLoading.value = true
            val systemInstruction = "You are an expert CRM relationship coach. Draft concise, engaging, and personal outreach notes."
            val prompt = """
                Generate a personalized re-engagement message to reconnect with the following cold lead:
                
                Lead Details:
                - Name: ${lead.name}
                - Platform: ${lead.platform}
                - Source: ${lead.source}
                - Details & Background Notes: ${lead.notes}
                
                The message should feel natural, completely friendly, and custom to their background details. Avoid generic templates, standard "just checking in" or sales-pitchy formulas.
                Make the copy brief (less than 100 words) so it is ready to copy-paste directly into a standard ${lead.platform} chat or DM bubble.
            """.trimIndent()
            val response = GeminiService.generate(prompt, systemInstruction)
            _aiReEngageResult.value = response
            _aiLoading.value = false
        }
    }

    fun generateHooks(topic: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            val systemInstruction = "You are CreatorFlow Content Planner AI assistant. Generate 4 creative hooks in a numbered list."
            val prompt = "Generate 4 high-converting hooks for a social media post about topic: '$topic'."
            val response = GeminiService.generate(prompt, systemInstruction)
            _aiResult.value = response
            _aiLoading.value = false
        }
    }

    fun rewriteContent(body: String, tone: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            val systemInstruction = "You are a copywriter. Rewrite user's post to match the requested tone."
            val prompt = "Rewrite this piece of content to make it sound $tone, punchy and highly engaging. Keep the format readable with proper spacing:\n\n$body"
            val response = GeminiService.generate(prompt, systemInstruction)
            _aiResult.value = response
            _aiLoading.value = false
        }
    }

    fun generateTwitterSnippets(body: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            val systemInstruction = "You are a social curator. Divide long context into 3 short twitter snippets."
            val prompt = "Deconstruct this article/post into 3 short, self-contained, high-impact social snippets or tweets:\n\n$body"
            val response = GeminiService.generate(prompt, systemInstruction)
            _aiResult.value = response
            _aiLoading.value = false
        }
    }

    fun analyzeDraft(body: String) {
        viewModelScope.launch {
            _aiLoading.value = true
            val systemInstruction = "You are an expert copy and style analyst. Analyze the readability, tone, and keywords."
            val prompt = """
                Analyze this draft content's readability grade, emotional sentiment/tone, and top keywords.
                Draft Body:
                $body
                
                Respond in exactly this line split format:
                Readability: [Short grade level assessment, e.g., Grade 7 (Punchy)]
                Sentiment: [Tone assessment, e.g., Empowering & Direct]
                Keywords: [Comma-separated top 3 keywords]
            """.trimIndent()
            val response = GeminiService.generate(prompt, systemInstruction)
            _aiResult.value = response
            _aiLoading.value = false
        }
    }

    fun generateAiLead(targetProfile: String, onLeadGenerated: (String, String, String, String) -> Unit) {
        viewModelScope.launch {
            _aiLoading.value = true
            val prompt = """
                You are CreatorFlow CRM AI Lead Sourcer. Generate 1 highly realistic potential lead based on the targeted search profile: "$targetProfile".
                Provide a Name, Platform (must be exactly one of: LinkedIn, X, Email, WhatsApp, or Other), profile Link (web link or email), and detailed Notes on their business context.
                
                Respond in exactly this format:
                Name: [Full Name]
                Platform: [LinkedIn/X/Email/WhatsApp/Other]
                Link: [Web link or Email address]
                Notes: [One paragraph on their background, a potential pain point, and why they fit]
            """.trimIndent()
            val response = GeminiService.generate(prompt)
            
            var name = "Liam Vance"
            var platform = "LinkedIn"
            var link = "https://linkedin.com/in/liamvance-automations"
            var notes = "High growth agency owner. Needs a pocket CRM to track lead status and automate active outreach loops."
            
            val lines = response.split("\n")
            for (line in lines) {
                if (line.startsWith("Name:", ignoreCase = true)) {
                    name = line.substringAfter(":").trim()
                } else if (line.startsWith("Platform:", ignoreCase = true)) {
                    val pTemp = line.substringAfter(":").trim()
                    // Match to valid platforms
                    platform = when {
                        pTemp.contains("linkedin", ignoreCase = true) -> "LinkedIn"
                        pTemp.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
                        pTemp.contains("email", ignoreCase = true) -> "Email"
                        pTemp.contains(" x ", ignoreCase = true) || pTemp.equals("x", ignoreCase = true) -> "X"
                        else -> "LinkedIn"
                    }
                } else if (line.startsWith("Link:", ignoreCase = true)) {
                    link = line.substringAfter(":").trim()
                } else if (line.startsWith("Notes:", ignoreCase = true)) {
                    notes = line.substringAfter(":").trim()
                }
            }
            onLeadGenerated(name, platform, link, notes)
            _aiLoading.value = false
        }
    }


    // ======================== DEMO / CONTEXT SEEDER ========================

    private fun insertSampleDataIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = db.leadDao().getAllLeadsFlow().firstOrNull()?.size ?: 0
            if (count == 0) {
                val demoPost1 = ContentPost(
                    title = "Building custom phone CRM in Kotlin",
                    body = "We are officially sick and tired of boring manual spreadsheets. I built a modern, ultra-fast Kotlin + Compose pocket CRM to run outbound campaigns and organize LinkedIn content drafts. Who wants the source code template?",
                    platform = "LinkedIn",
                    status = "Draft",
                    workspace = "Personal Solo",
                    createdAt = System.currentTimeMillis() - 4 * 24 * 60 * 60 * 1000 // 4 days ago
                )
                val demoPost2 = ContentPost(
                    title = "Systems beat motivation",
                    body = "Don't depend on raw motivation to send your daily DMs. Build a consistent pipeline where you track status, log interactions, and follow-up on calendar schedules. Results will surprise you.",
                    platform = "X",
                    status = "Posted",
                    workspace = "Personal Solo",
                    createdAt = System.currentTimeMillis() - 10 * 24 * 60 * 60 * 1000 // 10 days ago
                )
                val demoPost3 = ContentPost(
                    title = "Friction is the ultimate growth killer",
                    body = "The longer your leads sit uncontacted, the cooler they get. Let CreatorFlow handle the steps today so you close and grow faster.",
                    platform = "Instagram",
                    status = "Idea",
                    workspace = "Apex SaaS Agency",
                    createdAt = System.currentTimeMillis()
                )

                contentPostDao.insertPost(demoPost1)
                contentPostDao.insertPost(demoPost2)
                contentPostDao.insertPost(demoPost3)

                val leadsList = listOf(
                    Lead(name = "Zaid Naushad", platform = "LinkedIn", profileLink = "https://linkedin.com/in/zaid", status = "Call Booked", source = "Outbound DM", notes = "Interested in mobile platform templates.", workspace = "Personal Solo", createdAt = System.currentTimeMillis() - 5 * 24 * 60 * 60 * 1000),
                    Lead(name = "Sarah Miller", platform = "Email", profileLink = "mailto:sarah@growthagency.co", status = "Warm", source = "Referral", notes = "Wants to migrate custom CRM workflow.", workspace = "Personal Solo", createdAt = System.currentTimeMillis() - 12 * 24 * 60 * 60 * 1000),
                    Lead(name = "Alex Rivera", platform = "X", profileLink = "https://x.com/alexrivera", status = "New", source = "Inbound", notes = "Commented on systems post.", workspace = "Apex SaaS Agency", createdAt = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000),
                    Lead(name = "Robert Chen", platform = "WhatsApp", profileLink = "tel:+12345678", status = "Closed-Won", source = "Outbound DM", notes = "Onboarded June 1st. High value client.", workspace = "Apex SaaS Agency", createdAt = System.currentTimeMillis() - 18 * 24 * 60 * 60 * 1000)
                )

                for (lead in leadsList) {
                    val id = leadDao.insertLead(lead)
                    createDefaultSequenceForLead(id, lead.platform)
                    // Insert a couple of sample messages
                    leadMessageDao.insertMessage(LeadMessage(leadId = id, direction = "Inbound", channel = lead.platform, content = "Hey! Loved your post on CreatorFlow. Let's talk."))
                    leadMessageDao.insertMessage(LeadMessage(leadId = id, direction = "Outbound", channel = lead.platform, content = "Thanks for connecting! I'd love to share how our template streamlines operations."))
                }
            }
        }
    }
}
