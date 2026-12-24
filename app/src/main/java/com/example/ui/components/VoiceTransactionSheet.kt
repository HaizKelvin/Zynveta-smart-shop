package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.AiParseState
import com.example.domain.ParsedTransaction
import com.example.domain.PaymentStatus
import com.example.domain.TransactionIntent
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.DeniContainer
import com.example.ui.theme.DeniTerracotta
import com.example.ui.theme.OnBrassContainer
import com.example.ui.theme.OnDeniContainer
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VerifiedContainer
import com.example.ui.theme.VerifiedTeal
import com.example.util.Formatters

private val QUICK_MULTILINGUAL_PHRASES = listOf(
    "Nimeuzia Kamau mifuko mbili za cement kwa deni, amelipa half",
    "Sold 3 packets of Kibos sugar cash",
    "Achieng amelipa deni yake ya elfu moja M-Pesa",
    "Restocked 10 bags of Bamburi cement",
    "Nimelipa boda mia tano kuleta stock"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTransactionSheet(
    aiState: AiParseState,
    onDismiss: () -> Unit,
    onListeningChange: (Boolean) -> Unit,
    onParseRequested: (String) -> Unit,
    onConfirmSave: (ParsedTransaction) -> Unit,
    onResetAiState: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var transcript by remember { mutableStateOf("") }
    var micError by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val startListeningAction = {
        micError = null
        if (speechRecognizer == null) {
            micError = "On-device speech recognition isn't available here. Type or tap a sample phrase below."
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "sw-KE")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            }
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListeningChange(true)
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = onListeningChange(false)
                override fun onError(error: Int) {
                    onListeningChange(false)
                    micError = "Could not capture clear speech (code $error). Try again or edit the text."
                }
                override fun onResults(results: Bundle?) {
                    onListeningChange(false)
                    val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!best.isNullOrBlank()) {
                        transcript = best
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        transcript = partial
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            runCatching {
                speechRecognizer.startListening(intent)
                onListeningChange(true)
            }.onFailure {
                onListeningChange(false)
                micError = "Microphone could not start. You can type directly below."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListeningAction()
        } else {
            micError = "Microphone permission is optional — type or paste your sale in Swahili, Sheng, or English."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
            onListeningChange(false)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            runCatching { speechRecognizer?.stopListening() }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (aiState is AiParseState.Parsed) "Confirm Ledger Entry" else "Voice & AI Bookkeeper",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "English • Kiswahili • Sheng supported",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_voice_sheet_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close sheet")
                }
            }

            when (aiState) {
                is AiParseState.Parsed -> {
                    ParsedConfirmationForm(
                        initial = aiState.transaction,
                        onEditAgain = onResetAiState,
                        onConfirmSave = onConfirmSave
                    )
                }

                else -> {
                    val isListening = aiState is AiParseState.Listening
                    val isBusy = aiState is AiParseState.Analyzing || aiState is AiParseState.Streaming

                    // Push-to-talk Microphone Stage
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val infinite = rememberInfiniteTransition(label = "micPulse")
                            val pulseScale by infinite.animateFloat(
                                initialValue = 1f,
                                targetValue = if (isListening) 1.15f else 1f,
                                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                                label = "pulseScale"
                            )

                            Box(contentAlignment = Alignment.Center) {
                                if (isListening) {
                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .scale(pulseScale)
                                            .clip(CircleShape)
                                            .background(BrassBright.copy(alpha = 0.28f))
                                    )
                                }
                                Surface(
                                    onClick = {
                                        if (isListening) {
                                            runCatching { speechRecognizer?.stopListening() }
                                            onListeningChange(false)
                                        } else {
                                            val hasPerm = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPerm) {
                                                startListeningAction()
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (isListening) DeniTerracotta else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .testTag("voice_mic_toggle_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = if (isListening) "Stop listening" else "Start listening",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when {
                                    isListening -> "Listening… tap to finish speaking"
                                    isBusy -> "Parsing Swahili / Sheng with Gemini AI…"
                                    else -> "Tap mic to dictate or edit text below"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!micError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrassContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = OnBrassContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = micError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnBrassContainer
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = transcript,
                        onValueChange = { transcript = it },
                        label = { Text("Transaction transcript") },
                        placeholder = { Text("e.g. Nimeuzia Kamau mifuko mbili za cement kwa deni, amelipa half") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transcript_input")
                    )

                    // Quick Multilingual Samples
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Try a Kenyan retail example:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_MULTILINGUAL_PHRASES.forEach { sample ->
                                Surface(
                                    onClick = { transcript = sample },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Error surface
                    AnimatedVisibility(visible = aiState is AiParseState.Error) {
                        val message = (aiState as? AiParseState.Error)?.message.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeniContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = DeniTerracotta,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnDeniContainer
                                )
                            }
                        }
                    }

                    // Primary AI Parse Button
                    Button(
                        onClick = { onParseRequested(transcript) },
                        enabled = !isBusy && transcript.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("parse_transaction_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Analyzing with Gemini AI…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Parse Entry with AI")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParsedConfirmationForm(
    initial: ParsedTransaction,
    onEditAgain: () -> Unit,
    onConfirmSave: (ParsedTransaction) -> Unit
) {
    var intent by remember(initial) { mutableStateOf(initial.intent) }
    var paymentStatus by remember(initial) { mutableStateOf(initial.paymentStatus) }
    var customerName by remember(initial) { mutableStateOf(initial.customerName.orEmpty()) }
    var totalText by remember(initial) { mutableStateOf(initial.totalAmountKes.toString()) }
    var paidText by remember(initial) { mutableStateOf(initial.amountPaidKes.toString()) }
    var notesText by remember(initial) { mutableStateOf(initial.notes) }

    val parsedTotal = totalText.toLongOrNull() ?: initial.totalAmountKes
    val parsedPaid = paidText.toLongOrNull() ?: initial.amountPaidKes
    val computedBalance = (parsedTotal - parsedPaid).coerceAtLeast(0L)

    LaunchedEffect(paymentStatus, parsedTotal) {
        if (paymentStatus == PaymentStatus.PAID) {
            paidText = parsedTotal.toString()
        } else if (paymentStatus == PaymentStatus.CREDIT) {
            paidText = "0"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Source & transcript chip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = VerifiedContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VerifiedTeal, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parsed by ${initial.sourceLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VerifiedTeal
                    )
                    Text(
                        text = "\"${initial.rawTranscript}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (!initial.clarificationNeeded.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BrassContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = OnBrassContainer, modifier = Modifier.size(18.dp))
                    Text(
                        text = initial.clarificationNeeded,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnBrassContainer
                    )
                }
            }
        }

        // Intent chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransactionIntent.entries.forEach { option ->
                FilterChip(
                    selected = intent == option,
                    onClick = { intent = option },
                    label = { Text(option.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Payment Status chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaymentStatus.entries.forEach { status ->
                FilterChip(
                    selected = paymentStatus == status,
                    onClick = { paymentStatus = status },
                    label = { Text(status.label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Parsed line items summary
        if (initial.items.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Detected Line Items",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    initial.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${Formatters.formatQty(item.quantity)} ${item.unit} × ${item.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Formatters.formatKes(item.lineTotalKes),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = totalText,
                onValueChange = { totalText = it.filter(Char::isDigit) },
                label = { Text("Total (KES)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = paidText,
                onValueChange = { paidText = it.filter(Char::isDigit) },
                label = { Text("Paid Now") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        if (computedBalance > 0L) {
            Text(
                text = "Remaining Deni Balance: ${Formatters.formatKes(computedBalance)}",
                style = MaterialTheme.typography.labelLarge,
                color = DeniTerracotta
            )
        }

        OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text("Customer name (optional for cash sales)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = notesText,
            onValueChange = { notesText = it },
            label = { Text("Ledger description") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditAgain,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("Re-speak")
            }
            Button(
                onClick = {
                    onConfirmSave(
                        initial.copy(
                            intent = intent,
                            paymentStatus = paymentStatus,
                            totalAmountKes = parsedTotal,
                            amountPaidKes = parsedPaid.coerceAtMost(parsedTotal),
                            balanceDueKes = computedBalance,
                            customerName = customerName.trim().ifBlank { null },
                            notes = notesText.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1.6f)
                    .height(52.dp)
                    .testTag("confirm_save_ledger_button")
            ) {
                Text("Save & Hash to Ledger", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
