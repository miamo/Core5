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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile

@Composable
fun SettingsScreen(
    currentProfile: UserProfile?,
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
        contentPadding = PaddingValues(top = 48.dp, bottom = 20.dp),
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
                    title = "Systemeinstellungen",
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
                            Text("Sensoren kalibrieren", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = "Profilverwaltung",
                    icon = Icons.Default.Person,
                    content = {
                        Column {
                            Text(
                                text = "Profil: ${currentProfile.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                                Text("Profile verwalten", fontWeight = FontWeight.Bold)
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
                                    Text("Profil bearbeiten", color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onDeleteProfile,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                                ) {
                                    Text("Profil löschen", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = "Workout-Einstellungen",
                    icon = Icons.Default.FitnessCenter,
                    content = {
                        Column {
                            SwitchSetting(
                                title = "Pocket Counting",
                                description = "Zählt Wiederholungen in der Tasche",
                                checked = currentProfile.pocketCounting,
                                onCheckedChange = { onProfileChange(currentProfile.copy(pocketCounting = it)) }
                            )
                            SwitchSetting(
                                title = "Sprachbefehle",
                                description = "Steuerung per Stimme",
                                checked = currentProfile.voiceCommands,
                                onCheckedChange = { onProfileChange(currentProfile.copy(voiceCommands = it)) }
                            )
                            SwitchSetting(
                                title = "Audio-Coach",
                                description = "Sprachansagen während des Trainings",
                                checked = currentProfile.audioCoach,
                                onCheckedChange = { onProfileChange(currentProfile.copy(audioCoach = it)) }
                            )
                            SwitchSetting(
                                title = "Fortschrittsfotos",
                                description = "Fotos nach dem Workout",
                                checked = currentProfile.progressPhotos,
                                onCheckedChange = { onProfileChange(currentProfile.copy(progressPhotos = it)) }
                            )
                            SwitchSetting(
                                title = "Achievements",
                                description = "Erfolge freischalten",
                                checked = currentProfile.achievements,
                                onCheckedChange = { onProfileChange(currentProfile.copy(achievements = it)) }
                            )
                            SwitchSetting(
                                title = "Health Sync",
                                description = "Synchronisierung mit Health Connect",
                                checked = currentProfile.healthSyncEnabled,
                                onCheckedChange = { onProfileChange(currentProfile.copy(healthSyncEnabled = it)) }
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = onRegenerateWorkouts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                            ) {
                                Text("Workouts automatisch generieren", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = "App-Einstellungen",
                    icon = Icons.Default.SettingsApplications,
                    content = {
                        Column {
                            SwitchSetting(
                                title = "Dunkles Design",
                                description = "Aktiviert den Dunkelmodus",
                                checked = false, // Placeholder
                                onCheckedChange = { /* Handle dark theme */ }
                            )
                            SwitchSetting(
                                title = "Workout-Erinnerung",
                                description = "Erinnerungen an das Training",
                                checked = currentProfile.workoutReminderEnabled,
                                onCheckedChange = { onProfileChange(currentProfile.copy(workoutReminderEnabled = it)) }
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
                                            text = "Erinnerungszeit",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "Tägliche Uhrzeit für die Benachrichtigung",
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
                                                contentDescription = "Erinnerungszeit wählen",
                                                tint = colorResource(id = R.color.workout_primary),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${currentProfile.workoutReminderTime} Uhr",
                                                fontWeight = FontWeight.Bold,
                                                color = colorResource(id = R.color.workout_primary),
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text("Sprache auswählen", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            // Language Spinner Placeholder - In a real app this would be a DropdownMenu
                            Text("Aktuell: Deutsch", modifier = Modifier.padding(vertical = 8.dp))
                            
                            Button(
                                onClick = onRestartApp,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("App neu starten")
                            }
                            
                            Button(
                                onClick = onResetDatabase,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text("Datenbank zurücksetzen")
                            }
                        }
                    }
                )
            }

            item {
                ExpandableSettingsCard(
                    title = "Datenverwaltung",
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
                                Text("Daten exportieren", fontWeight = FontWeight.Bold)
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
                                Text("Daten löschen", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }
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
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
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
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Kein Profil gefunden", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Bitte erstelle zuerst ein Profil.",
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Button(
                onClick = onCreateProfile,
                modifier = Modifier.fillMaxWidth().height(72.dp).padding(bottom = 12.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Text("Profil erstellen", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth().height(72.dp),
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Text("Aktualisieren", color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
            }
        }
    }
}
