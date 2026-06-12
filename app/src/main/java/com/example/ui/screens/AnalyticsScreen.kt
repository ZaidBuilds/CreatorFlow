package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CreatorFlowViewModel

@Composable
fun AnalyticsScreen(
    viewModel: CreatorFlowViewModel,
    modifier: Modifier = Modifier
) {
    val posts by viewModel.allPosts.collectAsState()
    val leads by viewModel.allLeads.collectAsState()
    val steps by viewModel.dueSteps.collectAsState() // We can also aggregate completed steps

    // 1. Calculations: Posts & Leads created per week (mock 4 historical weeks with current live database inputs on week 4)
    val week1Posts = 2
    val week2Posts = 4
    val week3Posts = 5
    val week4Posts = posts.size // Current live data

    val week1Leads = 3
    val week2Leads = 5
    val week3Leads = 8
    val week4Leads = leads.size // Current live data

    // 2. Calculations: Pipeline funnel stats
    val totalLeadsCount = leads.size
    val newCount = leads.count { it.status.equals("New", ignoreCase = true) }
    val contactedCount = leads.count { it.status.equals("Contacted", ignoreCase = true) }
    val warmCount = leads.count { it.status.equals("Warm", ignoreCase = true) }
    val callBookedCount = leads.count { it.status.equals("Call Booked", ignoreCase = true) }
    val wonCount = leads.count { it.status.equals("Closed-Won", ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFCFB))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .padding(bottom = 70.dp) // Cushion nav bar height
    ) {
        // AppBar equivalent
        Text("Analytics OS", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F))
        Text("Your content output & outreach conversion metrics", fontSize = 13.sp, color = Color(0xFF64748B))

        Spacer(modifier = Modifier.height(24.dp))

        // Card 1: Posts Created per Week
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Color(0xFF10B981))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Posts Created per Week", fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(20.dp))
                BarChartCanvas(
                    labels = listOf("Wk 21", "Wk 22", "Wk 23", "Current"),
                    values = listOf(week1Posts.toFloat(), week2Posts.toFloat(), week3Posts.toFloat(), week4Posts.toFloat()),
                    barColor = Color(0xFF6750A4)
                )
            }
        }

        // Card 2: Leads Created per Week
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color(0xFF3B82F6))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leads Acquired per Week", fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(20.dp))
                BarChartCanvas(
                    labels = listOf("Wk 21", "Wk 22", "Wk 23", "Current"),
                    values = listOf(week1Leads.toFloat(), week2Leads.toFloat(), week3Leads.toFloat(), week4Leads.toFloat()),
                    barColor = Color(0xFF3B82F6)
                )
            }
        }

        // Card 3: CRM Pipeline Tunnel status Funnel
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Leads Pipeline Conversion Funnel", fontWeight = FontWeight.Bold, color = Color(0xFF1C1B1F), fontSize = 15.sp)
                Spacer(modifier = Modifier.height(16.dp))

                val maxCount = maxOf(newCount, contactedCount, warmCount, callBookedCount, wonCount, 1)

                PipelineStageRow(stage = "New Leads", count = newCount, maxCount = maxCount, color = Color(0xFF64748B))
                PipelineStageRow(stage = "Contacted", count = contactedCount, maxCount = maxCount, color = Color(0xFF3B82F6))
                PipelineStageRow(stage = "Warm Interest", count = warmCount, maxCount = maxCount, color = Color(0xFFF59E0B))
                PipelineStageRow(stage = "Call Booked", count = callBookedCount, maxCount = maxCount, color = Color(0xFF8B5CF6))
                PipelineStageRow(stage = "Closed Won", count = wonCount, maxCount = maxCount, color = Color(0xFF10B981))
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Outreach Success Ratio", fontSize = 12.sp, color = Color(0xFF64748B))
                    val ratio = if (totalLeadsCount > 0) (wonCount * 100) / totalLeadsCount else 0
                    Text("$ratio% Win Rate", fontSize = 12.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BarChartCanvas(
    labels: List<String>,
    values: List<Float>,
    barColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        val maxValue = values.maxOrNull() ?: 1f
        val cleanMax = if (maxValue == 0f) 1f else maxValue

        val barCount = values.size
        val parentWidth = size.width
        val parentHeight = size.height

        val barWidthRatio = 0.4f
        val gapRatio = 1f - barWidthRatio
        
        val itemWidth = parentWidth / barCount
        val barWidth = itemWidth * barWidthRatio
        val spacing = itemWidth * gapRatio

        // Draw horizontal grid divider lines
        val gridLines = 3
        for (i in 0..gridLines) {
            val yOffset = parentHeight * (i.toFloat() / gridLines)
            if (i < gridLines) {
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(0f, yOffset),
                    end = Offset(parentWidth, yOffset),
                    strokeWidth = 1f
                )
            }
        }

        // Draw bar blocks
        for (i in 0 until barCount) {
            val value = values[i]
            val pct = value / cleanMax
            val barHeight = parentHeight * pct * 0.8f // Leave 20% margin for padding at top

            // Coordinate calculations
            val x = (i * itemWidth) + (spacing / 2)
            val y = parentHeight - barHeight

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }

    // Horizontal labels representing weeks
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        labels.forEach { label ->
            Text(label, fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PipelineStageRow(
    stage: String,
    count: Int,
    maxCount: Int,
    color: Color
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stage, fontSize = 12.sp, color = Color(0xFF1C1B1F), fontWeight = FontWeight.SemiBold)
            Text("$count leads", fontSize = 12.sp, color = Color(0xFF64748B))
        }
        Spacer(modifier = Modifier.height(4.dp))
        
        // Progress stage bar width ratio
        val ratio = count.toFloat() / maxCount
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (ratio < 0.05f && count > 0) 0.05f else ratio)
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(4.dp))
            )
        }
    }
}
