package com.miamo.core5.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.WorkoutLevel
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onFinished: (name: String, age: Int, weight: Float, height: Float, level: WorkoutLevel) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()
    
    // Form State
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("25") }
    var weight by remember { mutableStateOf("70") }
    var height by remember { mutableStateOf("175") }
    var selectedLevel by remember { mutableStateOf(WorkoutLevel.BEGINNER) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorResource(id = R.color.surface_light)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = false
            ) { page ->
                when (page) {
                    0 -> WelcomeStep()
                    1 -> ProfileStep(
                        name = name, onNameChange = { name = it },
                        age = age, onAgeChange = { age = it }
                    )
                    2 -> PhysicalStep(
                        weight = weight, onWeightChange = { weight = it },
                        height = height, onHeightChange = { height = it }
                    )
                    3 -> LevelStep(
                        selectedLevel = selectedLevel,
                        onLevelSelected = { selectedLevel = it }
                    )
                    4 -> FinishStep()
                }
            }

            // Bottom Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page Indicator
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(5) { index ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pagerState.currentPage == index) 
                                        colorResource(id = R.color.workout_primary)
                                    else 
                                        colorResource(id = R.color.surface_medium)
                                )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < 4) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onFinished(
                                name, 
                                age.toIntOrNull() ?: 25, 
                                weight.toFloatOrNull() ?: 70f, 
                                height.toFloatOrNull() ?: 175f, 
                                selectedLevel
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary)),
                    modifier = Modifier.height(56.dp).widthIn(min = 120.dp),
                    enabled = when(pagerState.currentPage) {
                        1 -> name.isNotBlank()
                        else -> true
                    }
                ) {
                    Text(
                        text = if (pagerState.currentPage == 4) stringResource(R.string.onboarding_start) else stringResource(R.string.onboarding_next),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun WelcomeStep() {
    OnboardingContent(
        title = stringResource(R.string.onboarding_welcome_title),
        description = stringResource(R.string.onboarding_welcome_desc),
        icon = Icons.Default.FitnessCenter
    )
}

@Composable
fun ProfileStep(name: String, onNameChange: (String) -> Unit, age: String, onAgeChange: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.onboarding_profile_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.field_name)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = age,
            onValueChange = onAgeChange,
            label = { Text(stringResource(R.string.field_age)) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
        )
    }
}

@Composable
fun PhysicalStep(weight: String, onWeightChange: (String) -> Unit, height: String, onHeightChange: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.onboarding_measurements_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        OutlinedTextField(
            value = weight,
            onValueChange = onWeightChange,
            label = { Text(stringResource(R.string.field_weight_kg)) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = height,
            onValueChange = onHeightChange,
            label = { Text(stringResource(R.string.field_height_cm)) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
        )
    }
}

@Composable
fun LevelStep(selectedLevel: WorkoutLevel, onLevelSelected: (WorkoutLevel) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.onboarding_level_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        
        WorkoutLevel.entries.forEach { level ->
            FilterChip(
                selected = selectedLevel == level,
                onClick = { onLevelSelected(level) },
                label = { Text(level.displayName) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorResource(id = R.color.workout_primary),
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
fun FinishStep() {
    OnboardingContent(
        title = stringResource(R.string.onboarding_finish_title),
        description = stringResource(R.string.onboarding_finish_desc),
        icon = Icons.Default.CheckCircle
    )
}

@Composable
fun OnboardingContent(title: String, description: String, icon: ImageVector) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = colorResource(id = R.color.workout_primary)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = colorResource(id = R.color.text_secondary),
            lineHeight = 24.sp
        )
    }
}
