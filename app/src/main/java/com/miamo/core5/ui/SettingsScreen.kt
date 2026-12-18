package com.miamo.core5.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.edit
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentProfile: UserProfile?,
    isDarkTheme: Boolean,
    currentLanguage: String,
    onDarkThemeChange: (Boolean) -> Unit,
    onHealthSyncToggle: (Boolean) -> Unit,
    onVoiceCommandsToggle: (Boolean) -> Unit,
    onWorkoutReminderToggle: (Boolean) -> Unit,
    onProfileChange: (UserProfile) -> Unit,
    onCalibrateSensors: () -> Unit,
    onCreateProfile: () -> Unit,
    onRefresh: () -> Unit,
    onEditProfile: () -> Unit,
    onDeleteProfile: () -> Unit,
    onManageProfiles: () -> Unit,
    onRestartApp: () -> Unit,
    onResetDatabase: () -> Unit,
    onExportData: () -> Unit,
    onClearData: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onRegenerateWorkouts: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (currentProfile == null) {
            item {
                NoProfileCard(
                    onCreateProfile = onCreateProfile,
                    onRefresh = onRefresh
                )
            }
        } else {
            item {
                ExpandableSettingsCard(
                    title = stringResource(R.string.settings_system),
                    icon = Icons.Default.Settings,
                    content = {
                        Button(
                            onClick = onCalibrateSensors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                        ) {
                            Text(stringResource(R.string.settings_calibrate_sensors), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = stringResource(R.string.settings_profile_management),
                    icon = Icons.Default.Person,
                    content = {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_profile_label, currentProfile.name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onManageProfiles,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                            ) {
                                Text(stringResource(R.string.settings_manage_profiles), fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = onEditProfile,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
                                ) {
                                    Text(stringResource(R.string.settings_edit_profile), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onDeleteProfile,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                                ) {
                                    Text(stringResource(R.string.settings_delete_profile), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = stringResource(R.string.settings_workout),
                    icon = Icons.Default.FitnessCenter,
                    content = {
                        Column {
                            SwitchSetting(
                                title = stringResource(R.string.settings_pocket_counting),
                                description = stringResource(R.string.settings_pocket_counting_desc),
                                checked = currentProfile.pocketCounting,
                                onCheckedChange = { onProfileChange(currentProfile.copy(pocketCounting = it)) }
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_voice_commands),
                                description = stringResource(R.string.settings_voice_commands_desc),
                                checked = currentProfile.voiceCommands,
                                onCheckedChange = onVoiceCommandsToggle
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_audio_coach),
                                description = stringResource(R.string.settings_audio_coach_desc),
                                checked = currentProfile.audioCoach,
                                onCheckedChange = { onProfileChange(currentProfile.copy(audioCoach = it)) }
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_progress_photos),
                                description = stringResource(R.string.settings_progress_photos_desc),
                                checked = currentProfile.progressPhotos,
                                onCheckedChange = { onProfileChange(currentProfile.copy(progressPhotos = it)) }
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_achievements),
                                description = stringResource(R.string.settings_achievements_desc),
                                checked = currentProfile.achievements,
                                onCheckedChange = { onProfileChange(currentProfile.copy(achievements = it)) }
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_health_sync),
                                description = stringResource(R.string.settings_health_sync_desc),
                                checked = currentProfile.healthSyncEnabled,
                                onCheckedChange = onHealthSyncToggle
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Configurable default rest duration (30s to 240s)
                            val context = androidx.compose.ui.platform.LocalContext.current
                            val restPrefs = remember { context.getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE) }
                            var defaultRestSeconds by remember {
                                mutableIntStateOf(restPrefs.getInt("default_rest_seconds", 120))
                            }
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_rest_duration),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = stringResource(R.string.settings_rest_duration_desc, defaultRestSeconds),
                                    color = colorResource(id = R.color.text_secondary),
                                    fontSize = 13.sp
                                )
                                Slider(
                                    value = defaultRestSeconds.toFloat(),
                                    onValueChange = { value ->
                                        val snapped = ((value / 15f).toInt() * 15).coerceIn(30, 240)
                                        defaultRestSeconds = snapped
                                        restPrefs.edit { putInt("default_rest_seconds", snapped) }
                                    },
                                    valueRange = 30f..240f,
                                    steps = 13,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorResource(id = R.color.workout_primary),
                                        activeTrackColor = colorResource(id = R.color.workout_primary)
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = onRegenerateWorkouts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                            ) {
                                Text(stringResource(R.string.settings_generate_workouts), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = stringResource(R.string.settings_app),
                    icon = Icons.Default.SettingsApplications,
                    content = {
                        Column {
                            SwitchSetting(
                                title = stringResource(R.string.settings_dark_theme),
                                description = stringResource(R.string.settings_dark_theme_desc),
                                checked = isDarkTheme,
                                onCheckedChange = onDarkThemeChange
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_workout_reminder),
                                description = stringResource(R.string.settings_workout_reminder_desc),
                                checked = currentProfile.workoutReminderEnabled,
                                onCheckedChange = onWorkoutReminderToggle
                            )

                            AnimatedVisibility(visible = currentProfile.workoutReminderEnabled) {
                                val context = androidx.compose.ui.platform.LocalContext.current
                                val timeParts = remember(currentProfile.workoutReminderTime) {
                                    val parts = currentProfile.workoutReminderTime.split(":")
                                    val h = parts.getOrNull(0)?.toIntOrNull() ?: 20
                                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    Pair(h, m)
                                }

                                val timePickerDialog = remember(context, currentProfile.workoutReminderTime) {
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            val formattedTime = String.format(java.util.Locale.getDefault(), "%02d:%02d", hourOfDay, minute)
                                            onProfileChange(currentProfile.copy(workoutReminderTime = formattedTime))
                                        },
                                        timeParts.first,
                                        timeParts.second,
                                        true
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                        .clickable { timePickerDialog.show() },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.settings_reminder_time),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_reminder_time_desc),
                                            color = colorResource(id = R.color.text_secondary),
                                            fontSize = 13.sp
                                        )
                                    }
                                    Surface(
                                        onClick = { timePickerDialog.show() },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colorResource(id = R.color.workout_primary).copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = stringResource(R.string.settings_reminder_time),
                                                tint = colorResource(id = R.color.workout_primary),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.settings_reminder_time_format, currentProfile.workoutReminderTime),
                                                fontWeight = FontWeight.Bold,
                                                color = colorResource(id = R.color.workout_primary),
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(stringResource(R.string.settings_select_language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            val availableLanguages = remember {
                                listOf("de" to "Deutsch", "en" to "English")
                            }
                            var languageDropdownExpanded by remember { mutableStateOf(false) }
                            val selectedLanguageLabel = availableLanguages.find { it.first == currentLanguage }?.second ?: "English"

                            ExposedDropdownMenuBox(
                                expanded = languageDropdownExpanded,
                                onExpandedChange = { languageDropdownExpanded = !languageDropdownExpanded },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                OutlinedTextField(
                                    value = selectedLanguageLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageDropdownExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = languageDropdownExpanded,
                                    onDismissRequest = { languageDropdownExpanded = false }
                                ) {
                                    availableLanguages.forEach { (code, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                languageDropdownExpanded = false
                                                if (code != currentLanguage) {
                                                    onLanguageChange(code)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            
                            Button(
                                onClick = onRestartApp,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.settings_restart_app))
                            }
                            
                            Button(
                                onClick = onResetDatabase,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.settings_reset_database))
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = stringResource(R.string.settings_data_management),
                    icon = Icons.Default.DataUsage,
                    content = {
                        Column {
                            Button(
                                onClick = onExportData,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(stringResource(R.string.settings_export_data), fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onClearData,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .padding(top = 12.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.settings_clear_data), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }
        }

        // Privacy Policy & App Info (always accessible, even without a profile)
        item {
            val context = LocalContext.current
            val appVersion = remember(context) {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.5.0"
                } catch (_: Exception) {
                    "1.5.0"
                }
            }
            ExpandableSettingsCard(
                title = stringResource(R.string.settings_privacy_and_info),
                icon = Icons.Default.PrivacyTip,
                content = {
                    Column {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(context, HealthConnectRationaleActivity::class.java))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, colorResource(id = R.color.workout_primary))
                        ) {
                            Text(
                                text = stringResource(R.string.settings_privacy_policy),
                                color = colorResource(id = R.color.workout_primary),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.settings_app_version, appVersion),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorResource(id = R.color.text_secondary),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun ExpandableSettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val rotationState by animateFloatAsState(targetValue = if (expanded) 180f else 0f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorResource(id = R.color.workout_primary),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand",
                        modifier = Modifier.rotate(rotationState)
                    )
                }
            }
            
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 20.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SwitchSetting(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(text = description, color = colorResource(id = R.color.text_secondary), fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
fun NoProfileCard(onCreateProfile: () -> Unit, onRefresh: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(stringResource(R.string.no_profile_found), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.please_create_profile_first),
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Button(
                onClick = onCreateProfile,
                modifier = Modifier.fillMaxWidth().height(72.dp).padding(bottom = 12.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Text(stringResource(R.string.create_profile), fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth().height(72.dp),
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Text(stringResource(R.string.refresh), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
            }
        }
    }
}
