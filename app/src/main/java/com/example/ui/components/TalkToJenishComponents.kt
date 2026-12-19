package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneMissed
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.JenishCallEntry
import com.example.data.JenishCallLanguage
import com.example.data.JenishCallStatus
import com.example.data.JenishChatTurn
import com.example.ui.theme.StatusColors

@Composable
fun TalkToJenishLauncherCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("talk_to_jenish_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.RecordVoiceOver,
          contentDescription = "JENISH AI",
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.padding(11.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "TALK TO JENISH",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Text(
              text = "JENISH AI",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "Add name, number & message — prepare AI calls, speak script & save every reply",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
        )
      }
      Icon(
        imageVector = Icons.Filled.Call,
        contentDescription = "Open TALK TO JENISH",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JenishActiveCallCard(
  call: JenishCallEntry,
  chatTurns: List<JenishChatTurn>,
  replyInput: String,
  onReplyInputChange: (String) -> Unit,
  isBusy: Boolean,
  isSpeaking: Boolean,
  autoQueueActive: Boolean,
  onCallNow: () -> Unit,
  onSpeakScript: () -> Unit,
  onStopSpeaking: () -> Unit,
  onRegenerateScript: () -> Unit,
  onStartMicForReply: () -> Unit,
  onTalkTurn: () -> Unit,
  onSaveReply: () -> Unit,
  onMarkNoAnswer: () -> Unit,
  onStopQueue: () -> Unit,
) {
  val lang = JenishCallLanguage.fromWireValue(call.language)
  Card(
    modifier = Modifier.fillMaxWidth().testTag("jenish_active_call_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (autoQueueActive) "ACTIVE QUEUE CALL" else "SELECTED CONTACT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = call.contactName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${call.phoneNumber} • ${lang.displayLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (autoQueueActive) {
          OutlinedButton(onClick = onStopQueue) { Text("Stop Queue") }
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "JENISH AI Spoken Script",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            text = call.aiScript.ifBlank { call.topic },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onCallNow,
          modifier = Modifier.testTag("jenish_call_now_button"),
        ) {
          Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Call Now")
        }
        FilledTonalButton(
          onClick = if (isSpeaking) onStopSpeaking else onSpeakScript,
          modifier = Modifier.testTag("jenish_speak_script_button"),
        ) {
          Icon(
            if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isSpeaking) "Stop Voice" else "Speak Script")
        }
        OutlinedButton(
          onClick = onRegenerateScript,
          enabled = !isBusy,
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Refresh")
        }
      }

      if (chatTurns.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Conversation Log",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          chatTurns.takeLast(6).forEach { turn ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (turn.isFromJenish) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = if (turn.isFromJenish) "JENISH AI" else call.contactName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (turn.isFromJenish) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = turn.text, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = replyInput,
        onValueChange = onReplyInputChange,
        label = { Text("${call.contactName}'s Answer / Reply") },
        placeholder = { Text("Speak with Mic or type what they replied...") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("jenish_reply_input"),
        trailingIcon = {
          IconButton(
            onClick = onStartMicForReply,
            modifier = Modifier.testTag("jenish_mic_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Mic,
              contentDescription = "Speak answer using microphone",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onSaveReply,
          enabled = !isBusy && replyInput.isNotBlank(),
          modifier = Modifier.testTag("jenish_save_reply_button"),
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (autoQueueActive) "Save Answer & Next" else "Save Answer")
        }
        FilledTonalButton(
          onClick = onTalkTurn,
          enabled = !isBusy && replyInput.isNotBlank(),
          modifier = Modifier.testTag("jenish_talk_turn_button"),
        ) {
          Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Reply as AI")
        }
        OutlinedButton(
          onClick = onMarkNoAnswer,
          enabled = !isBusy,
        ) {
          Icon(Icons.Filled.PhoneMissed, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("No Answer")
        }
      }
    }
  }
}

@Composable
fun JenishCallHistoryCard(
  call: JenishCallEntry,
  isSelected: Boolean,
  onSelect: () -> Unit,
  onCall: () -> Unit,
  onDelete: () -> Unit,
) {
  val status = JenishCallStatus.fromWireValue(call.status)
  val (statusBg, statusFg, statusIcon) =
    when (status) {
      JenishCallStatus.COMPLETED -> Triple(StatusColors.SuccessBg, StatusColors.Success, Icons.Filled.CheckCircle)
      JenishCallStatus.DIALING ->
        Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Icons.Filled.Call)
      JenishCallStatus.NO_ANSWER -> Triple(StatusColors.DangerBg, StatusColors.Danger, Icons.Filled.PhoneMissed)
      JenishCallStatus.QUEUED ->
        Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.Schedule)
    }

  Card(
    onClick = onSelect,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = call.contactName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${call.phoneNumber} • ${JenishCallLanguage.fromWireValue(call.language).displayLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(shape = RoundedCornerShape(50), color = statusBg) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(statusIcon, contentDescription = null, tint = statusFg, modifier = Modifier.size(14.dp))
            Text(
              text = status.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = statusFg,
            )
          }
        }
      }

      Text(
        text = "Topic: ${call.topic}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (call.replyText.isNotBlank() || call.aiSummary.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = StatusColors.SuccessBg.copy(alpha = 0.6f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${call.contactName}'s Answer",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = StatusColors.Success,
              )
              if (call.sentiment != "Pending" && call.sentiment.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surface,
                ) {
                  Text(
                    text = call.sentiment,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }
            if (call.replyText.isNotBlank()) {
              Text(text = call.replyText, style = MaterialTheme.typography.bodySmall)
            }
            if (call.aiSummary.isNotBlank()) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Summary: ${call.aiSummary}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onCall) {
          Icon(
            imageVector = Icons.Filled.Call,
            contentDescription = "Call ${call.contactName}",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete ${call.contactName}",
            tint = StatusColors.Danger,
          )
        }
      }
    }
  }
}
