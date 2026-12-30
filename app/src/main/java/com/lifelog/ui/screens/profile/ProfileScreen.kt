package com.lifelog.ui.screens.profile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lifelog.data.SettingsRepository
import com.lifelog.data.ThemePreference
import com.lifelog.model.Entry
import kotlinx.coroutines.launch
import com.google.gson.Gson
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import com.lifelog.worker.ReminderWorker
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    settingsRepository: SettingsRepository? = null,
    entries: List<Entry> = emptyList(),
    onSyncNow: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val themePreference by settingsRepository?.themePreferenceFlow?.collectAsState(initial = ThemePreference.SYSTEM) ?: remember { mutableStateOf(ThemePreference.SYSTEM) }
    val reminderEnabled by settingsRepository?.reminderEnabledFlow?.collectAsState(initial = false) ?: remember { mutableStateOf(false) }
    val username by settingsRepository?.usernameFlow?.collectAsState(initial = "LifeLog User") ?: remember { mutableStateOf("LifeLog User") }
    val profilePicUri by settingsRepository?.profilePicFlow?.collectAsState(initial = null) ?: remember { mutableStateOf<String?>(null) }
    
    var showEditDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                // Permission granted, schedule work
                scheduleDailyReminder(context)
                coroutineScope.launch {
                    settingsRepository?.setReminderEnabled(true)
                }
            } else {
                // Permission denied, toggle back off
                coroutineScope.launch {
                    settingsRepository?.setReminderEnabled(false)
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Header
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clickable { showEditDialog = true },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    if (profilePicUri != null) {
                        AsyncImage(
                            model = profilePicUri,
                            contentDescription = "Profile Photo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Person, 
                                contentDescription = "Profile Photo", 
                                modifier = Modifier.size(60.dp), 
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit Profile Photo",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = username, 
                    style = MaterialTheme.typography.headlineSmall, 
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Personal Journal", 
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
            
            // Stats
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStat(count = entries.size.toString(), label = "Entries")
                        Divider(
                            modifier = Modifier.height(40.dp).width(1.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        )
                        val memoriesCount = entries.count { it.hasImage || it.hasAudio }
                        ProfileStat(count = memoriesCount.toString(), label = "Memories")
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Appearance Options
            item {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp)
                )
                
                var expanded by remember { mutableStateOf(false) }
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { expanded = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("App Theme", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(themePreference.name.lowercase().replaceFirstChar { it.uppercase() })
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        ThemePreference.values().forEach { theme ->
                            DropdownMenuItem(
                                text = { Text(theme.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    coroutineScope.launch {
                                        settingsRepository?.setThemePreference(theme)
                                    }
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Notifications
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp)
                )
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Reminder", style = MaterialTheme.typography.titleMedium)
                            Text("Remind me to journal every day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { isEnabled ->
                                if (isEnabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        scheduleDailyReminder(context)
                                        coroutineScope.launch {
                                            settingsRepository?.setReminderEnabled(true)
                                        }
                                    }
                                } else {
                                    cancelDailyReminder(context)
                                    coroutineScope.launch {
                                        settingsRepository?.setReminderEnabled(false)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Data Options
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Data Management",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp)
                )
                
                ProfileOption(
                    icon = Icons.Filled.CloudSync,
                    title = "Sync with Cloud",
                    onClick = {
                        onSyncNow()
                    }
                )
                ProfileOption(
                    icon = Icons.Filled.Download, 
                    title = "Export My Data",
                    onClick = {
                        val json = Gson().toJson(entries)
                        val sendIntent: Intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, json)
                            putExtra(Intent.EXTRA_TITLE, "LifeLog Backup")
                            type = "application/json"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Export LifeLog Data")
                        context.startActivity(shareIntent)
                    }
                )
            }
            
            // Logout
            item {
                Spacer(modifier = Modifier.height(24.dp))
                ProfileOption(
                    icon = Icons.Filled.Logout,
                    title = "Logout",
                    isDestructive = true,
                    onClick = onLogout
                )
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            currentUsername = username,
            currentProfilePicUri = profilePicUri,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newPicUri ->
                coroutineScope.launch {
                    settingsRepository?.setUsername(newName)
                    settingsRepository?.setProfilePic(newPicUri)
                }
                showEditDialog = false
            }
        )
    }
}

@Composable
fun EditProfileDialog(
    currentUsername: String,
    currentProfilePicUri: String?,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(currentUsername) }
    var selectedImageUri by remember {
        mutableStateOf(currentProfilePicUri?.let { Uri.parse(it) })
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedImageUri = uri
            }
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected Profile Photo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = "Default Profile Photo",
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.CameraAlt,
                            contentDescription = "Pick Photo",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text("Change Photo")
                    }
                    if (selectedImageUri != null) {
                        TextButton(
                            onClick = { selectedImageUri = null },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Remove")
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isNotEmpty()) {
                        var finalPicUri: String? = selectedImageUri?.toString()
                        if (selectedImageUri != null && selectedImageUri.toString() != currentProfilePicUri) {
                            try {
                                val inputStream = context.contentResolver.openInputStream(selectedImageUri!!)
                                if (inputStream != null) {
                                    val fileName = "profile_pic_${System.currentTimeMillis()}.jpg"
                                    val file = File(context.filesDir, fileName)
                                    val outputStream = FileOutputStream(file)
                                    inputStream.copyTo(outputStream)
                                    inputStream.close()
                                    outputStream.close()
                                    finalPicUri = Uri.fromFile(file).toString()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        onSave(trimmedName, finalPicUri)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun scheduleDailyReminder(context: android.content.Context) {
    val currentDate = Calendar.getInstance()
    val dueDate = Calendar.getInstance()
    // Set Execution around 8:00 PM
    dueDate.set(Calendar.HOUR_OF_DAY, 20)
    dueDate.set(Calendar.MINUTE, 0)
    dueDate.set(Calendar.SECOND, 0)
    if (dueDate.before(currentDate)) {
        dueDate.add(Calendar.HOUR_OF_DAY, 24)
    }
    val timeDiff = dueDate.timeInMillis - currentDate.timeInMillis
    
    val dailyWorkRequest = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
        .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
        .build()
        
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "daily_reminder",
        ExistingPeriodicWorkPolicy.UPDATE,
        dailyWorkRequest
    )
}

fun cancelDailyReminder(context: android.content.Context) {
    WorkManager.getInstance(context).cancelUniqueWork("daily_reminder")
}

@Composable
fun ProfileStat(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProfileOption(
    icon: ImageVector, 
    title: String, 
    isDestructive: Boolean = false,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, 
                contentDescription = null, 
                tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title, 
                style = MaterialTheme.typography.titleMedium,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (!isDestructive) {
                Icon(
                    Icons.Filled.ChevronRight, 
                    contentDescription = "Navigate", 
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
