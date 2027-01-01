package com.lifelog.ui.screens.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifelog.model.Entry

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.media.MediaRecorder
import android.os.Build

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEntryScreen(
    existingEntry: Entry? = null,
    onNavigateBack: () -> Unit,
    onSaveEntry: (Entry) -> Unit = {}
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existingEntry?.title ?: "") }
    var description by remember { mutableStateOf(existingEntry?.description ?: "") }
    var selectedCategory by remember { mutableStateOf(existingEntry?.category ?: "Study") }
    var selectedMood by remember { mutableStateOf(existingEntry?.mood ?: "🙂 Good") }
    var selectedTimestamp by remember { mutableStateOf(existingEntry?.timestamp ?: System.currentTimeMillis()) }
    var selectedImageUri by remember { 
        mutableStateOf(existingEntry?.imageUri?.let { Uri.parse(it) }) 
    }
    
    var selectedAudioUri by remember { 
        mutableStateOf(existingEntry?.audioUri?.let { Uri.parse(it) }) 
    }
    var isRecording by remember { mutableStateOf(false) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                val file = File(context.cacheDir, "audio_${System.currentTimeMillis()}.m4a")
                val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setOutputFile(file.absolutePath)
                try {
                    recorder.prepare()
                    recorder.start()
                    mediaRecorder = recorder
                    isRecording = true
                    selectedAudioUri = Uri.fromFile(file)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    )
    
    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaRecorder?.stop()
            } catch (e: Exception) {}
            mediaRecorder?.release()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> selectedImageUri = uri }
    )

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                selectedImageUri = pendingCameraUri
            }
        }
    )

    val categories = listOf("Study", "Work", "Workout", "Event", "Travel", "Reflection", "Personal", "Other")
    val moods = listOf("😊 Great", "🙂 Good", "😐 Okay", "😔 Sad", "😞 Bad")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingEntry != null) "Edit Entry" else "Create New Entry", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("What happened today?", style = MaterialTheme.typography.titleLarge) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.titleLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                singleLine = true
            )
            
            Divider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Date and Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val formattedDateTime = remember(selectedTimestamp) {
                    java.text.SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", java.util.Locale.getDefault())
                        .format(java.util.Date(selectedTimestamp))
                }
                Text(
                    text = formattedDateTime,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable {
                            val cal = java.util.Calendar.getInstance().apply {
                                timeInMillis = selectedTimestamp
                            }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val updatedCal = java.util.Calendar.getInstance().apply {
                                        timeInMillis = selectedTimestamp
                                        set(java.util.Calendar.YEAR, year)
                                        set(java.util.Calendar.MONTH, month)
                                        set(java.util.Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            updatedCal.set(java.util.Calendar.HOUR_OF_DAY, hourOfDay)
                                            updatedCal.set(java.util.Calendar.MINUTE, minute)
                                            updatedCal.set(java.util.Calendar.SECOND, 0)
                                            selectedTimestamp = updatedCal.timeInMillis
                                        },
                                        updatedCal.get(java.util.Calendar.HOUR_OF_DAY),
                                        updatedCal.get(java.util.Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH),
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Category
            Column {
                Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
            }

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text("Write about your experience...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            )

            // Mood
            Column {
                Text("Mood", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moods.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) },
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
            }

            // Image Preview
            if (selectedImageUri != null) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Selected image preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            
            // Audio Preview
            if (selectedAudioUri != null && !isRecording) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Audio attached", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Audio Memo Attached", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedAudioUri = null }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete audio", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Media & Audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = { photoPickerLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Gallery")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Photo")
                }
                OutlinedButton(
                    onClick = {
                        val photoFile = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            photoFile
                        )
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Camera")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Camera")
                }
                OutlinedButton(
                    onClick = { 
                        if (isRecording) {
                            try {
                                mediaRecorder?.stop()
                            } catch (e: Exception) {}
                            mediaRecorder?.release()
                            mediaRecorder = null
                            isRecording = false
                        } else {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                val file = File(context.cacheDir, "audio_${System.currentTimeMillis()}.m4a")
                                val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    MediaRecorder(context)
                                } else {
                                    @Suppress("DEPRECATION")
                                    MediaRecorder()
                                }
                                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                recorder.setOutputFile(file.absolutePath)
                                try {
                                    recorder.prepare()
                                    recorder.start()
                                    mediaRecorder = recorder
                                    isRecording = true
                                    selectedAudioUri = Uri.fromFile(file)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    colors = if (isRecording) ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer) else ButtonDefaults.outlinedButtonColors()
                ) {
                    Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = "Audio")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRecording) "Stop" else "Audio")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Button
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        var permanentUri: String? = null
                        selectedImageUri?.let { uri ->
                            try {
                                val inputStream = context.contentResolver.openInputStream(uri)
                                if (inputStream != null) {
                                    val fileName = "lifelog_image_${System.currentTimeMillis()}.jpg"
                                    val file = File(context.filesDir, fileName)
                                    val outputStream = FileOutputStream(file)
                                    inputStream.copyTo(outputStream)
                                    inputStream.close()
                                    outputStream.close()
                                    permanentUri = Uri.fromFile(file).toString()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }

                        var permanentAudioUri: String? = null
                        selectedAudioUri?.let { uri ->
                            try {
                                if (uri.toString().startsWith("content://") || uri.toString().startsWith("file://")) {
                                    val inputStream = context.contentResolver.openInputStream(uri)
                                    if (inputStream != null) {
                                        val fileName = "lifelog_audio_${System.currentTimeMillis()}.m4a"
                                        val file = File(context.filesDir, fileName)
                                        val outputStream = FileOutputStream(file)
                                        inputStream.copyTo(outputStream)
                                        inputStream.close()
                                        outputStream.close()
                                        permanentAudioUri = Uri.fromFile(file).toString()
                                    }
                                } else {
                                    permanentAudioUri = uri.toString()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        
                        val newEntry = Entry(
                            id = existingEntry?.id ?: java.util.UUID.randomUUID().toString(),
                            timestamp = selectedTimestamp,
                            title = title.trim(),
                            description = description.trim(),
                            category = selectedCategory,
                            mood = selectedMood,
                            imageUri = permanentUri ?: selectedImageUri?.toString(),
                            hasImage = permanentUri != null || selectedImageUri != null,
                            audioUri = permanentAudioUri ?: selectedAudioUri?.toString(),
                            hasAudio = permanentAudioUri != null || selectedAudioUri != null
                        )
                        onSaveEntry(newEntry)
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Entry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
