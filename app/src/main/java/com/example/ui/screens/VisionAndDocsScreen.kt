package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.NoteSourceType
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.ObsidianNight
import com.example.viewmodel.KaveriViewModel
import com.example.viewmodel.ToolResultState
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun VisionAndDocsScreen(
    viewModel: KaveriViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val docState by viewModel.documentState.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(initialTab) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var visionPrompt by remember { mutableStateOf("") }

    var docFileName by remember { mutableStateOf<String?>(null) }
    var docContent by remember { mutableStateOf("") }
    var docQuestion by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                selectedBitmap = bmp
            } catch (_: Exception) {
            }
        }
    }

    val cameraPreview = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) selectedBitmap = bmp
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).readText().take(25_000)
                }.orEmpty()
                docFileName = name
                docContent = text
            } catch (_: Exception) {
                docFileName = "Unreadable file"
                docContent = ""
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Vision & Document AI", style = MaterialTheme.typography.titleLarge)
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Camera Vision") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Document AI") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (tabIndex == 0) {
                item {
                    GlassCard {
                        Text("Zero-Permission Photo Picker & Camera", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Analyze screenshots, extract text (OCR), explain study diagrams, or identify objects with Gemini multimodal AI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick Photo")
                            }
                            OutlinedButton(
                                onClick = { cameraPreview.launch(null) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera")
                            }
                        }

                        if (selectedBitmap != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Image(
                                bitmap = selectedBitmap!!.asImageBitmap(),
                                contentDescription = "Selected image for analysis",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = visionPrompt,
                            onValueChange = { visionPrompt = it },
                            placeholder = { Text("Ask about this image or leave blank for OCR + description") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { selectedBitmap?.let { viewModel.analyzeImage(it, visionPrompt) } },
                            enabled = selectedBitmap != null && visionState !is ToolResultState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Analyze with Gemini Vision")
                        }
                    }
                }

                item {
                    ToolResultCard(
                        state = visionState,
                        onSaveNote = { text ->
                            viewModel.saveNote(title = "Vision Analysis", body = text, sourceType = NoteSourceType.DOCUMENT.name)
                        },
                        onShare = { text -> viewModel.shareText("Kaveri Vision Analysis", text) }
                    )
                }
            } else {
                item {
                    GlassCard {
                        Text("Local Document AI (SAF)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Open text-based files (.txt, .md, .csv, .json, .kt, .xml, .java, .py) safely using Android Storage Access Framework, or paste text below. Binary PDF/DOCX parsing requires an external parser library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { docPicker.launch(arrayOf("text/*", "application/json")) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(docFileName ?: "Select Text Document")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = docContent,
                            onValueChange = { docContent = it },
                            label = { Text("Document text") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = docQuestion,
                            onValueChange = { docQuestion = it },
                            placeholder = { Text("Summarize, extract action items, or ask a question") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.analyzeDocumentText(docFileName ?: "Pasted text", docContent, docQuestion) },
                            enabled = docContent.isNotBlank() && docState !is ToolResultState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Analyze Document")
                        }
                    }
                }

                item {
                    ToolResultCard(
                        state = docState,
                        onSaveNote = { text ->
                            viewModel.saveNote(title = "Summary: ${docFileName ?: "Document"}", body = text, sourceType = NoteSourceType.DOCUMENT.name)
                        },
                        onShare = { text -> viewModel.shareText("Kaveri Document Summary", text) }
                    )
                }
            }
        }
    }
}

@Composable
fun ToolResultCard(
    state: ToolResultState,
    onSaveNote: (String) -> Unit,
    onShare: (String) -> Unit
) {
    when (state) {
        ToolResultState.Idle -> Unit
        ToolResultState.Loading -> GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanPulse, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Processing with Gemini...", style = MaterialTheme.typography.bodyMedium)
            }
        }
        is ToolResultState.Streaming -> GlassCard {
            Text("Generating...", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.text, style = MaterialTheme.typography.bodyMedium)
        }
        is ToolResultState.Success -> GlassCard {
            Text("Result", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSaveNote(state.text) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Note")
                }
                OutlinedButton(onClick = { onShare(state.text) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
        is ToolResultState.Error -> GlassCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
            Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}
