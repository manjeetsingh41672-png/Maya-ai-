package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.service.MayaScreenCaptureService
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.LocalMayaColors
import com.example.viewmodel.VisionUiState

@Composable
fun ScreenVisionScreen(
    isCaptureActive: Boolean,
    capturedBitmap: Bitmap?,
    captureError: String?,
    visionUiState: VisionUiState,
    isEmergencyStopped: Boolean,
    onAnalyzeBitmap: (Bitmap, String) -> Unit,
    onClearVision: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current
    var questionText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val activeBitmap = capturedBitmap ?: pickedBitmap

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            pickedBitmap = null
            MayaScreenCaptureService.startFrameCapture(context, result.resultCode, data)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
            if (decoded != null) {
                pickedBitmap = decoded
            }
        }
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Screen Vision",
                subtitle = "Transparent OCR & Gemini Understanding",
                onBack = onBack,
                isEmergencyStopped = isEmergencyStopped,
                onEmergencyStop = onEmergencyStop,
                onResume = onResumeFromStop
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Visible Capture Indicator & Privacy Notice
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isCaptureActive) mayaColors.emergencyRed else mayaColors.cyanGlow
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isCaptureActive) mayaColors.emergencyRed else mayaColors.tealSuccess)
                                )
                                Text(
                                    text = if (isCaptureActive) "SCREEN CAPTURE ACTIVE" else "USER-CONTROLLED SCREEN SHARING",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCaptureActive) mayaColors.emergencyRed else mayaColors.cyanGlow
                                )
                            }
                            Text(
                                text = "Maya never records or captures your screen secretly. Screen Vision captures a single frame only when you approve Android's MediaProjection prompt, or analyzes a screenshot you pick via Android Photo Picker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Capture & Photo Picker Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                projectionLauncher.launch(mgr.createScreenCaptureIntent())
                            },
                            enabled = !isEmergencyStopped,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("vision_capture_screen_button")
                        ) {
                            Icon(Icons.Default.ScreenShare, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Capture Screen")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("vision_pick_image_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Screenshot")
                        }
                    }

                    if (!captureError.isNullOrBlank()) {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = mayaColors.emergencyRed) {
                            Text(
                                text = captureError,
                                style = MaterialTheme.typography.bodySmall,
                                color = mayaColors.emergencyRed
                            )
                        }
                    }

                    // Active Frame Preview & Question Input
                    if (activeBitmap != null) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Image(
                                    bitmap = activeBitmap.asImageBitmap(),
                                    contentDescription = "Captured screen frame",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )

                                OutlinedTextField(
                                    value = questionText,
                                    onValueChange = { questionText = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Ask Maya about this screen (optional)...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onAnalyzeBitmap(activeBitmap, questionText) },
                                        enabled = visionUiState !is VisionUiState.Analyzing && !isEmergencyStopped,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("vision_analyze_button")
                                    ) {
                                        if (visionUiState is VisionUiState.Analyzing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Analyzing...")
                                        } else {
                                            Icon(Icons.Default.RemoveRedEye, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("OCR & AI Analyze")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pickedBitmap = null
                                            onClearVision()
                                        }
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Clear frame")
                                    }
                                }
                            }
                        }
                    }

                    // Analysis Results
                    when (visionUiState) {
                        is VisionUiState.Success -> {
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = mayaColors.tealSuccess) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "AI SCREEN SUMMARY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaColors.tealSuccess
                                    )
                                    Text(visionUiState.result.summary, style = MaterialTheme.typography.bodyMedium)

                                    Text(
                                        text = "EXTRACTED OCR TEXT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaColors.cyanGlow
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = visionUiState.result.extractedText,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }

                                    if (visionUiState.result.suggestedActions.isNotEmpty()) {
                                        Text(
                                            text = "SUGGESTED NEXT ACTIONS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaColors.blueGlow
                                        )
                                        visionUiState.result.suggestedActions.forEach { action ->
                                            Text("• $action", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                        is VisionUiState.Error -> {
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = mayaColors.emergencyRed) {
                                Text(
                                    text = visionUiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mayaColors.emergencyRed
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
