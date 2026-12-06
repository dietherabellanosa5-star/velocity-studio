package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AiEngineService
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private data class VelocityChatMessage(val fromUser: Boolean, val text: String)

@Composable
fun VelocityAssistantPanel(workspace: String, modifier: Modifier = Modifier) {
    var question by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf(VelocityChatMessage(false, "Hey! I'm Velocity AI. Ask me about hooks, captions, clip selection, content ideas, or your workflow.")) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ai = remember { AiEngineService() }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier.fillMaxSize().imePadding().background(ObsidianBg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Filled.AutoAwesome, null, tint = ElectricLightBlue, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text("VELOCITY AI", color = CrispWhite, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("CREATOR ASSISTANT · $workspace", color = CoolMutedGray, style = MaterialTheme.typography.labelSmall)
            }
            Text("READY", color = IceBlue, style = MaterialTheme.typography.labelSmall)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            itemsIndexed(messages) { _, message ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                    Card(
                        modifier = Modifier.fillMaxWidth(if (message.fromUser) 0.86f else 0.96f),
                        colors = CardDefaults.cardColors(containerColor = if (message.fromUser) Color(0xFF103B55) else ElevatedSlate),
                        border = BorderStroke(1.dp, if (message.fromUser) ElectricLightBlue.copy(alpha = 0.42f) else CrispBorder),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(message.text, Modifier.padding(horizontal = 15.dp, vertical = 12.dp), color = if (message.fromUser) CrispWhite else IceBlue, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (loading) item {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = ElectricLightBlue, strokeWidth = 2.dp)
                    Text("Velocity AI is thinking…", color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(ObsidianBg).padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it.take(1800) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message Velocity AI…", color = CoolMutedGray) },
                minLines = 1,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricLightBlue, unfocusedBorderColor = CrispBorder,
                    focusedTextColor = CrispWhite, unfocusedTextColor = CrispWhite,
                    cursorColor = ElectricLightBlue, focusedContainerColor = ElevatedSlate,
                    unfocusedContainerColor = ElevatedSlate
                ),
                shape = RoundedCornerShape(22.dp)
            )
            Button(
                onClick = {
                    val prompt = question.trim()
                    if (prompt.isNotEmpty() && !loading) {
                        messages.add(VelocityChatMessage(true, prompt))
                        question = ""
                        loading = true
                        scope.launch {
                            val result = ai.askCreatorAssistant(prompt, workspace)
                            val reply = result.getOrElse { "I couldn't reach the AI service: ${it.localizedMessage ?: "Please try again."}" }
                            messages.add(VelocityChatMessage(false, reply))
                            loading = false
                        }
                    }
                },
                enabled = question.isNotBlank() && !loading,
                modifier = Modifier.height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLightBlue, contentColor = ObsidianBg),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = ObsidianBg, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Send, contentDescription = "Send message", modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
fun ProcessingQueuePanel(title: String, active: Boolean, detail: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ElevatedSlate), border = BorderStroke(1.dp, CrispBorder), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, null, tint = ElectricLightBlue)
                Text(title, color = CrispWhite, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(if (active) "IN PROGRESS" else "READY", color = if (active) IceBlue else CoolMutedGray, style = MaterialTheme.typography.labelSmall)
            }
            Text(if (active) detail.ifBlank { "Your task is being processed." } else "New tasks will appear here while they are processed.", color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
            if (active) LinearProgressIndicator(Modifier.fillMaxWidth(), color = ElectricLightBlue, trackColor = Color(0xFF29384B))
        }
    }
}
