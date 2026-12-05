package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AiEngineService
import com.example.ui.theme.CoolMutedGray
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.IceBlue
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.launch

@Composable
fun VelocityAssistantPanel(workspace: String, modifier: Modifier = Modifier) {
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Ask me about hooks, captions, clip selection, content ideas, or fixing your workflow.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ai = remember { AiEngineService() }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricLightBlue)
                Text("VELOCITY AI", color = CrispWhite, fontWeight = FontWeight.Bold)
                Text("CREATOR ASSISTANT", color = CoolMutedGray, style = MaterialTheme.typography.labelSmall)
            }
            Text(answer, color = IceBlue, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = question,
                onValueChange = { question = it.take(1800) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ask Velocity AI anything about creating…", color = CoolMutedGray) },
                minLines = 1,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricLightBlue,
                    unfocusedBorderColor = CrispBorder,
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite,
                    cursorColor = ElectricLightBlue
                ),
                shape = RoundedCornerShape(12.dp)
            )
            Button(
                onClick = {
                    val prompt = question.trim()
                    if (prompt.isNotEmpty() && !loading) {
                        loading = true
                        question = ""
                        answer = "Velocity AI is thinking…"
                        scope.launch {
                            val result = ai.askCreatorAssistant(prompt, workspace)
                            answer = result.getOrElse { "I couldn't reach the AI service: ${it.localizedMessage ?: "Please try again."}" }
                            loading = false
                        }
                    }
                },
                enabled = question.isNotBlank() && !loading,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLightBlue, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(17.dp), color = ObsidianBg, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(7.dp))
                Text(if (loading) "Thinking" else "Ask Velocity AI", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProcessingQueuePanel(title: String, active: Boolean, detail: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, CrispBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricLightBlue)
                Text(title, color = CrispWhite, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(if (active) "IN PROGRESS" else "READY", color = if (active) IceBlue else CoolMutedGray, style = MaterialTheme.typography.labelSmall)
            }
            Text(if (active) detail.ifBlank { "Your task is being processed." } else "New tasks will appear here while they are processed.", color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
            if (active) androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(), color = ElectricLightBlue,
                trackColor = Color(0xFF29384B)
            )
        }
    }
}
