package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JenishAiTaskState
import com.example.data.JenishCallEntry
import com.example.data.JenishCallLanguage
import com.example.data.JenishCallStatus
import com.example.data.StudentEntity
import com.example.ui.JenishAiViewModel
import com.example.ui.components.JenishActiveCallCard
import com.example.ui.components.JenishCallHistoryCard
import com.example.ui.theme.StatusColors
import java.util.Locale

private enum class CallFilter(val label: String) {
  ALL("All"),
  QUEUED("Queued"),
  ANSWERED("Answered"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TalkToJenishScreen(
  viewModel: JenishAiViewModel,
  allStudents: List<StudentEntity>,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  val allCalls by viewModel.allCalls.collectAsStateWithLifecycle()
  val taskState by viewModel.taskState.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val chatTurns by viewModel.chatTurns.collectAsStateWithLifecycle()
  val activeCallDocId by viewModel.activeCallDocId.collectAsStateWithLifecycle()
  val autoQueueActive by viewModel.autoQueueActive.collectAsStateWithLifecycle()
  val lastSpokenText by viewModel.lastSpokenText.collectAsStateWithLifecycle()

  var contactName by rememberSaveable { mutableStateOf("") }
  var phoneNumber by rememberSaveable { mutableStateOf("") }
  var topic by rememberSaveable { mutableStateOf("") }
  var selectedLanguage by rememberSaveable { mutableStateOf(JenishCallLanguage.GUJARATI) }
  var replyInput by rememberSaveable { mutableStateOf("") }
  var activeFilter by rememberSaveable { mutableStateOf(CallFilter.ALL) }
  var isSpeaking by remember { mutableStateOf(false) }

  val activeCall = allCalls.firstOrNull { it.docId == activeCallDocId }

  // Android TextToSpeech for speaking JENISH AI scripts & replies out loud
  val ttsHolder = remember { mutableStateOf<TextToSpeech?>(null) }
  DisposableEffect(context) {
    var instance: TextToSpeech? = null
    instance =
      TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS) {
          instance?.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
              override fun onStart(utteranceId: String?) {
                isSpeaking = true
              }

              override fun onDone(utteranceId: String?) {
                isSpeaking = false
              }

              @Deprecated("Deprecated in Java")
              override fun onError(utteranceId: String?) {
                isSpeaking = false
              }
            }
          )
        }
      }
    ttsHolder.value = instance
    onDispose {
      instance.stop()
      instance.shutdown()
      ttsHolder.value = null
    }
  }

  fun speakText(text: String, language: JenishCallLanguage) {
    val engine = ttsHolder.value ?: return
    val locale = Locale.forLanguageTag(language.bcp47Tag)
    val avail = engine.isLanguageAvailable(locale)
    if (avail >= TextToSpeech.LANG_AVAILABLE) {
      engine.language = locale
    } else {
      engine.language = Locale.forLanguageTag("en-IN")
    }
    engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jenish_ai_${System.currentTimeMillis()}")
  }

  fun launchDialer(phone: String) {
    val cleaned = phone.replace(Regex("[^0-9+]"), "")
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
    runCatching { context.startActivity(intent) }
  }

  val speechLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val spoken =
          result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
          replyInput =
            if (replyInput.isBlank()) spoken else "${replyInput.trim()} $spoken"
        }
      }
    }

  fun launchSpeechCapture(language: JenishCallLanguage) {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47Tag)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak answer for JENISH AI")
      }
    runCatching { speechLauncher.launch(intent) }
  }

  LaunchedEffect(lastSpokenText, activeCall?.docId) {
    val speakNow = lastSpokenText
    val call = activeCall
    if (!speakNow.isNullOrBlank() && call != null) {
      speakText(speakNow, JenishCallLanguage.fromWireValue(call.language))
      viewModel.consumeSpokenText()
    }
  }

  LaunchedEffect(activeCall?.docId) {
    replyInput = activeCall?.replyText.orEmpty()
  }

  val filteredCalls =
    when (activeFilter) {
      CallFilter.ALL -> allCalls
      CallFilter.QUEUED ->
        allCalls.filter {
          it.status == JenishCallStatus.QUEUED.wireValue ||
            it.status == JenishCallStatus.DIALING.wireValue
        }
      CallFilter.ANSWERED ->
        allCalls.filter {
          it.status == JenishCallStatus.COMPLETED.wireValue ||
            it.status == JenishCallStatus.NO_ANSWER.wireValue
        }
    }

  val queuedCount = allCalls.count { it.status == JenishCallStatus.QUEUED.wireValue }
  val answeredCount = allCalls.count { it.status == JenishCallStatus.COMPLETED.wireValue }
  val isBusy = taskState is JenishAiTaskState.Working || taskState is JenishAiTaskState.Streaming

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              ttsHolder.value?.stop()
              onClose()
            },
            modifier = Modifier.testTag("talk_to_jenish_back"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.RecordVoiceOver,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(8.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "TALK TO JENISH",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "JENISH AI • Smart Calling & Reply Log",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (queuedCount > 0) {
            Button(
              onClick = viewModel::startAutoQueue,
              modifier = Modifier.testTag("jenish_start_queue_button"),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Start ($queuedCount)")
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text =
                  "Android opens the phone dialer for each call for security. Use Speak Script on speakerphone and tap Mic to save each person's reply under their name.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SummaryStatChip(
              label = "Total",
              value = allCalls.size.toString(),
              modifier = Modifier.weight(1f),
            )
            SummaryStatChip(
              label = "Queued",
              value = queuedCount.toString(),
              modifier = Modifier.weight(1f),
            )
            SummaryStatChip(
              label = "Answered",
              value = answeredCount.toString(),
              modifier = Modifier.weight(1f),
            )
          }
        }

        item {
          AnimatedVisibility(visible = statusMessage != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = StatusColors.SuccessBg,
              border = BorderStroke(1.dp, StatusColors.Success.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = statusMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = StatusColors.Success,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }

        item {
          when (val state = taskState) {
            is JenishAiTaskState.Working -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Text(text = state.label, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
            is JenishAiTaskState.Streaming -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "JENISH AI writing...",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(text = state.text, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
            is JenishAiTaskState.Error -> {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusColors.DangerBg,
                border = BorderStroke(1.dp, StatusColors.Danger.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("jenish_error_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = StatusColors.Danger,
                  )
                  Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusColors.Danger,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            JenishAiTaskState.Idle -> Unit
          }
        }

        if (activeCall != null) {
          item(key = "active_${activeCall.docId}") {
            JenishActiveCallCard(
              call = activeCall,
              chatTurns = chatTurns,
              replyInput = replyInput,
              onReplyInputChange = { replyInput = it },
              isBusy = isBusy,
              isSpeaking = isSpeaking,
              autoQueueActive = autoQueueActive,
              onCallNow = {
                viewModel.markDialing(activeCall)
                launchDialer(activeCall.phoneNumber)
              },
              onSpeakScript = {
                speakText(
                  activeCall.aiScript.ifBlank { activeCall.topic },
                  JenishCallLanguage.fromWireValue(activeCall.language),
                )
              },
              onStopSpeaking = {
                ttsHolder.value?.stop()
                isSpeaking = false
              },
              onRegenerateScript = { viewModel.regenerateScriptForCall(activeCall) },
              onStartMicForReply = {
                launchSpeechCapture(JenishCallLanguage.fromWireValue(activeCall.language))
              },
              onTalkTurn = {
                val msg = replyInput
                replyInput = ""
                viewModel.sendVoiceChatReply(activeCall, msg)
              },
              onSaveReply = { viewModel.saveReplyWithAiSummary(activeCall, replyInput) },
              onMarkNoAnswer = { viewModel.markNoAnswerAndAdvance(activeCall) },
              onStopQueue = viewModel::stopAutoQueue,
            )
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PersonAdd,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Add Contact for JENISH AI",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }

              if (allStudents.isNotEmpty()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  allStudents.take(8).forEach { student ->
                    val label =
                      if (student.parentName.isNotBlank()) student.parentName
                      else student.name
                    FilterChip(
                      selected = contactName.equals(label, ignoreCase = true),
                      onClick = { contactName = label },
                      label = { Text(label) },
                    )
                  }
                }
              }

              OutlinedTextField(
                value = contactName,
                onValueChange = { contactName = it },
                label = { Text("Person's Name") },
                placeholder = { Text("e.g. Rameshbhai Patel") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("jenish_name_input"),
              )

              OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Phone Number") },
                placeholder = { Text("e.g. 9876543210") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth().testTag("jenish_phone_input"),
              )

              OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("What should JENISH AI talk about?") },
                placeholder = { Text("e.g. Kaale savare 9 vage parent meeting che...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("jenish_topic_input"),
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                JenishCallLanguage.entries.forEach { lang ->
                  FilterChip(
                    selected = selectedLanguage == lang,
                    onClick = { selectedLanguage = lang },
                    label = { Text(lang.displayLabel) },
                  )
                }
              }

              Button(
                onClick = {
                  viewModel.clearMessages()
                  viewModel.addContactAndGenerateScript(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    topic = topic,
                    language = selectedLanguage,
                    onAdded = {
                      contactName = ""
                      phoneNumber = ""
                    },
                  )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("jenish_add_contact_button"),
              ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add & Prepare AI Call", fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        item {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Call Queue & Answers",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CallFilter.entries.forEach { filter ->
                FilterChip(
                  selected = activeFilter == filter,
                  onClick = { activeFilter = filter },
                  label = { Text(filter.label) },
                )
              }
            }
          }
        }

        if (filteredCalls.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
              Text(
                text = "No calls yet. Add a person's name, phone number, and message above for JENISH AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
              )
            }
          }
        } else {
          items(items = filteredCalls, key = { it.docId }) { call ->
            JenishCallHistoryCard(
              call = call,
              isSelected = call.docId == activeCallDocId,
              onSelect = { viewModel.setActiveCall(call) },
              onCall = {
                viewModel.markDialing(call)
                launchDialer(call.phoneNumber)
              },
              onDelete = { viewModel.deleteCall(call) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryStatChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
