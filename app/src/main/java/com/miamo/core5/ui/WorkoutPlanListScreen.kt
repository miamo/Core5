package com.miamo.core5.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.WorkoutPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlanListScreen(
    plans: List<WorkoutPlan>,
    onBackClick: () -> Unit,
    onAddPlanClick: () -> Unit,
    onStartPlanClick: (WorkoutPlan) -> Unit,
    onEditPlanClick: (WorkoutPlan) -> Unit,
    onDeletePlanClick: (WorkoutPlan) -> Unit,
    onGenerateWorkouts: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.my_workout_plans), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorResource(id = R.color.text_primary)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddPlanClick,
                containerColor = colorResource(id = R.color.workout_primary),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Plan")
            }
        },
        containerColor = colorResource(id = R.color.surface_light)
    ) { paddingValues ->
        if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.no_workout_plans),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = colorResource(id = R.color.text_secondary),
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                    Button(
                        onClick = onGenerateWorkouts,
                        colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                    ) {
                        Text(stringResource(R.string.settings_generate_workouts), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(plans, key = { it.id }) { plan ->
                    WorkoutPlanItemCard(
                        plan = plan,
                        onStart = { onStartPlanClick(plan) },
                        onEdit = { onEditPlanClick(plan) },
                        onDelete = { onDeletePlanClick(plan) }
                    )
                }
            }
        }
    }
}

@Composable
fun WorkoutPlanItemCard(
    plan: WorkoutPlan,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val localizedNameRes = com.miamo.core5.util.LocalizationHelper.autoPlanNameRes(plan.name)
                val localizedDescRes = com.miamo.core5.util.LocalizationHelper.autoPlanDescriptionRes(plan.name, plan.description)
                val displayName = if (localizedNameRes != null) stringResource(localizedNameRes) else plan.name
                val displayDescription = if (localizedDescRes != null) stringResource(localizedDescRes) else plan.description

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_primary)
                    )
                    if (!displayDescription.isNullOrBlank()) {
                        Text(
                            text = displayDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorResource(id = R.color.text_secondary)
                        )
                    }
                    Text(
                        text = stringResource(R.string.plan_rest_format, plan.restSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorResource(id = R.color.workout_accent)
                    )
                }
                
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = colorResource(id = R.color.workout_error))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.edit), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.start), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
