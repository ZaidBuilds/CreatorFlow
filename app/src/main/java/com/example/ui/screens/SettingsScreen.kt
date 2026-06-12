package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CreatorFlowViewModel

@Composable
fun SettingsScreen(
    viewModel: CreatorFlowViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userProfile by viewModel.userProfile.collectAsState()

    var name by remember(userProfile) { mutableStateOf(userProfile?.name ?: "") }
    var niche by remember(userProfile) { mutableStateOf(userProfile?.niche ?: "Agency") }
    var targetAudience by remember(userProfile) { mutableStateOf(userProfile?.targetAudience ?: "") }
    var platforms by remember(userProfile) { mutableStateOf(userProfile?.platforms ?: "") }

    var isDarkMode by remember { mutableStateOf(false) }
    var activeAiModel by remember { mutableStateOf("gemini-3.5-flash (Default)") }

    var showSavedMessage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFCFB))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .padding(bottom = 70.dp)
    ) {
        // Upper Title
        Text("System Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F))
        Text("Customize your niche profile and AI co-pilot model selections", fontSize = 13.sp, color = Color(0xFF64748B))

        Spacer(modifier = Modifier.height(24.dp))

        // Saving feedback toast indicator
        if (showSavedMessage) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD1FAE5)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF065F46))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Profile Context saved successfully!", color = Color(0xFF065F46), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section 1: User Profile Settings
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Niche Profile settings", fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 15.sp)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("settings_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF1C1B1F),
                        unfocusedTextColor = Color(0xFF1C1B1F),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                OutlinedTextField(
                    value = niche,
                    onValueChange = { niche = it },
                    label = { Text("Niche (Agency, Freelancer, Coach, Creator)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("settings_niche_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF1C1B1F),
                        unfocusedTextColor = Color(0xFF1C1B1F),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                OutlinedTextField(
                    value = targetAudience,
                    onValueChange = { targetAudience = it },
                    label = { Text("Target Audience detailed definition") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("settings_audience_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF1C1B1F),
                        unfocusedTextColor = Color(0xFF1C1B1F),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                OutlinedTextField(
                    value = platforms,
                    onValueChange = { platforms = it },
                    label = { Text("Active Platforms (comma-separated)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("settings_platforms_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF1C1B1F),
                        unfocusedTextColor = Color(0xFF1C1B1F),
                        focusedBorderColor = Color(0xFF6750A4),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                Button(
                    onClick = {
                        viewModel.updateProfile(name, niche, targetAudience, platforms)
                        showSavedMessage = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("save_settings_profile_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                ) {
                    Text("Update AI & CRM Context", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section 2: Look & Feel & AI Preferences
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("System configuration", fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 15.sp)
                Spacer(modifier = Modifier.height(16.dp))

                // Theme selection row
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isDarkMode = !isDarkMode }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = Color(0xFF6750A4))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Theme Preference", color = Color(0xFF1C1B1F), fontSize = 14.sp)
                    }
                    Text(if (isDarkMode) "Dark Slate Theme" else "Clean Minimalism", color = Color(0xFF64748B), fontSize = 13.sp)
                }

                Divider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                // Reduce Motion Option
                val reduceMotion by viewModel.reduceMotion.collectAsState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setReduceMotion(!reduceMotion) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FlashOff, contentDescription = null, tint = Color(0xFF5B5BD6))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Reduce Motion Mode", color = Color(0xFF1C1B1F), fontSize = 14.sp)
                    }
                    Switch(
                        checked = reduceMotion,
                        onCheckedChange = { viewModel.setReduceMotion(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF5B5BD6)
                        )
                    )
                }

                Divider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                // Model Selection row
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = Color(0xFF10B981))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Active LLM Assistant Model", color = Color(0xFF1C1B1F), fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("gemini-3.5-flash", "gemini-3.1-pro-preview").forEach { m ->
                            val isSelected = activeAiModel.contains(m)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) Color(0xFF10B981) else Color(0xFFF1F5F9),
                                modifier = Modifier.clickable { activeAiModel = m }
                            ) {
                                Text(m, fontSize = 11.sp, color = if (isSelected) Color.White else Color(0xFF64748B), modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }

        // Logout CTA Button
        Button(
            onClick = {
                viewModel.handleLogout()
                onLogout()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_logout_btn")
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = "Log out", tint = Color(0xFF991B1B))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout of Session", color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
        }
    }
}
