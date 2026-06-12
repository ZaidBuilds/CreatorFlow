package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CreatorFlowViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(
                darkTheme = false, // Force gorgeous Clean Minimalism light theme by default
                dynamicColor = false // Avoid unstyled dynamic overrides
            ) {
                CreatorFlowApp()
            }
        }
    }
}

@Composable
fun CreatorFlowApp() {
    val viewModel: CreatorFlowViewModel = viewModel()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()

    val navBarColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Color(0xFF6750A4),
        unselectedIconColor = Color(0xFF64748B),
        selectedTextColor = Color(0xFF6750A4),
        unselectedTextColor = Color(0xFF64748B),
        indicatorColor = Color(0xFFE8DEF8)
    )

    // Auth screen routing: "splash", "welcome", "login", "signup"
    var authRoute by remember { mutableStateOf("splash") }

    // Main App tab routing: "dashboard", "content", "leads", "analytics", "settings"
    var activeTab by remember { mutableStateOf("dashboard") }

    // State routing parameter to let Dashboard screen jump directly to active sub-sheets
    var triggerDirectEditorQuick by remember { mutableStateOf(false) }

    if (!isUserLoggedIn) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFDFCFB))) {
            AnimatedContent(
                targetState = authRoute,
                transitionSpec = {
                    val order = mapOf("splash" to 0, "welcome" to 1, "login" to 2, "signup" to 2)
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
                label = "AuthRouting"
            ) { route ->
                when (route) {
                    "splash" -> SplashScreen(
                        onNavigateNext = { loggedIn ->
                            if (loggedIn) {
                                // Already authenticated, proceeds directly to home
                            } else {
                                authRoute = "welcome"
                            }
                        },
                        viewModel = viewModel
                    )
                    "welcome" -> WelcomeScreen(
                        onNavigateToLogin = { authRoute = "login" },
                        onNavigateToSignup = { authRoute = "signup" }
                    )
                    "login" -> LoginScreen(
                        onLoginSuccess = {
                            // Automatically triggers main screen switch via isUserLoggedIn state
                        },
                        onNavigateBack = { authRoute = "welcome" },
                        viewModel = viewModel
                    )
                    "signup" -> SignupScreen(
                        onSignupSuccess = {
                            // Automatically triggers main screen switch via isUserLoggedIn state
                        },
                        onNavigateBack = { authRoute = "welcome" },
                        viewModel = viewModel
                    )
                }
            }
        }
    } else {
        // Logged-in full operational OS Experience
        Scaffold(
            containerColor = Color(0xFFFDFCFB),
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                // Modern, floating style bottom tab bar with gesture safe padding
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F2FA)),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding() // Ensures floating bar respects system gesture pills
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        modifier = Modifier.height(68.dp)
                    ) {
                        // Tab 1: Dashboard
                        NavigationBarItem(
                            selected = activeTab == "dashboard",
                            onClick = { activeTab = "dashboard" },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                            label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = navBarColors,
                            modifier = Modifier.testTag("nav_dashboard")
                        )

                        // Tab 2: Content
                        NavigationBarItem(
                            selected = activeTab == "content",
                            onClick = { activeTab = "content" },
                            icon = { Icon(Icons.Default.EditCalendar, contentDescription = "Content") },
                            label = { Text("Content", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = navBarColors,
                            modifier = Modifier.testTag("nav_content")
                        )

                        // Tab 3: CRM Leads
                        NavigationBarItem(
                            selected = activeTab == "leads",
                            onClick = { activeTab = "leads" },
                            icon = { Icon(Icons.Default.People, contentDescription = "Leads") },
                            label = { Text("Leads", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = navBarColors,
                            modifier = Modifier.testTag("nav_leads")
                        )

                        // Tab 4: Analytics
                        NavigationBarItem(
                            selected = activeTab == "analytics",
                            onClick = { activeTab = "analytics" },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = "Analytics") },
                            label = { Text("Analytics", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = navBarColors,
                            modifier = Modifier.testTag("nav_analytics")
                        )

                        // Tab 5: Settings
                        NavigationBarItem(
                            selected = activeTab == "settings",
                            onClick = { activeTab = "settings" },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text("Settings", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = navBarColors,
                            modifier = Modifier.testTag("nav_settings")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFDFCFB))
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val tabOrder = mapOf("dashboard" to 0, "content" to 1, "leads" to 2, "analytics" to 3, "settings" to 4)
                        val initialStateOrder = tabOrder[initialState] ?: 0
                        val targetStateOrder = tabOrder[targetState] ?: 0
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
                    label = "TabRouting"
                ) { tab ->
                    when (tab) {
                        "dashboard" -> DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToContent = { activeTab = "content" },
                            onNavigateToLeads = { activeTab = "leads" },
                            onGoToLeadDetail = { leadId ->
                                viewModel.selectLead(leadId)
                                activeTab = "leads"
                            },
                            onCreatePostQuick = {
                                activeTab = "content"
                            },
                            onCreateLeadQuick = {
                                activeTab = "leads"
                            }
                        )
                        "content" -> ContentScreens(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "leads" -> LeadScreens(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "analytics" -> AnalyticsScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                        "settings" -> SettingsScreen(
                            viewModel = viewModel,
                            onLogout = {
                                authRoute = "welcome"
                                activeTab = "dashboard"
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
