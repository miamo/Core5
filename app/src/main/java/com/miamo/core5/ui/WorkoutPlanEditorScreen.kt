package com.miamo.core5.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutPlanExercise

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlanEditorScreen(
    planName: String,
    exercises: List<WorkoutPlanExercise>,
    availableExercises: List<Exercise>,
    isEditMode: Boolean,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onAddExercise: (Exercise, Int, Int) -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onUpdateExercise: (Int, Int, Int) -> Unit,
    onReorderExercises: (Int, Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var exerciseToEditIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = if (isEditMode) stringResource(R.string.edit_workout_plan) else stringResource(R.string.new_workout_plan), 
                        fontWeight = FontWeight.Bold 
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onSaveClick) {
                        Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = colorResource(id = R.color.surface_light)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = planName,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.plan_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.exercises),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(exercises) { index, item ->
                    val exercise = availableExercises.find { it.id == item.exerciseId }
                    ExerciseListItem(
                        exerciseName = exercise?.name ?: stringResource(R.string.exercise),
                        sets = item.sets,
                        targetValue = item.targetValue,
                        unit = if (exercise?.type == "rep") stringResource(R.string.reps_label) else stringResource(R.string.secs_label),
                        onRemove = { onRemoveExercise(index) },
                        onClick = { exerciseToEditIndex = index }
                    )
                }

                item {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_exercise), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExercisePicker(
            availableExercises = availableExercises,
            onDismiss = { showAddDialog = false },
            onExerciseSelected = { exercise ->
                showAddDialog = false
                // Default values for new exercise
                val defaultSets = 3
                val defaultValue = if (exercise.type == "rep") 15 else 60
                onAddExercise(exercise, defaultSets, defaultValue)
            }
        )
    }

    exerciseToEditIndex?.let { index ->
        val item = exercises[index]
        val exercise = availableExercises.find { it.id == item.exerciseId }
        if (exercise != null) {
            EditExerciseDetailsDialog(
                exerciseName = exercise.name,
                initialSets = item.sets,
                initialValue = item.targetValue,
                unit = if (exercise.type == "rep") stringResource(R.string.reps_label) else stringResource(R.string.secs_label),
                onDismiss = { exerciseToEditIndex = null },
                onConfirm = { sets, value ->
                    onUpdateExercise(index, sets, value)
                    exerciseToEditIndex = null
                }
            )
        }
    }
}

@Composable
fun ExerciseListItem(
    exerciseName: String,
    sets: Int,
    targetValue: Int,
    unit: String,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.DragHandle,
                contentDescription = null,
                tint = colorResource(id = R.color.text_tertiary)
            )
            
            Spacer(Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.plan_exercise_details_format, sets, targetValue, unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(id = R.color.text_secondary)
                )
            }
            
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = colorResource(id = R.color.workout_error)
                )
            }
        }
    }
}

@Composable
fun AddExercisePicker(
    availableExercises: List<Exercise>,
    onDismiss: () -> Unit,
    onExerciseSelected: (Exercise) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_exercise), fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn {
                items(availableExercises) { exercise ->
                    ListItem(
                        headlineContent = { Text(exercise.name) },
                        modifier = Modifier.clickable { onExerciseSelected(exercise) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun EditExerciseDetailsDialog(
    exerciseName: String,
    initialSets: Int,
    initialValue: Int,
    unit: String,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var sets by remember { mutableStateOf(initialSets.toString()) }
    var value by remember { mutableStateOf(initialValue.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exerciseName, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = sets,
                    onValueChange = { if (it.all { char -> char.isDigit() }) sets = it },
                    label = { Text(stringResource(R.string.set_count_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { if (it.all { char -> char.isDigit() }) value = it },
                    label = { Text("${stringResource(R.string.target_value_label)} ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    val s = sets.toIntOrNull() ?: initialSets
                    val v = value.toIntOrNull() ?: initialValue
                    onConfirm(s, v)
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
