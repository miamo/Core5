package com.miamo.core5.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R

@Composable
fun BarChart(
    data: Map<String, Int>,
    modifier: Modifier = Modifier,
    barColor: Color = colorResource(id = R.color.workout_primary)
) {
    if (data.isEmpty()) return
    
    val maxVal = data.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp), // Increased height to fit numbers above
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            data.forEach { (_, value) ->
                val barHeightFraction = value.toFloat() / maxVal
                
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Value above bar
                    Text(
                        text = value.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_primary),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    
                    // The Bar
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(barHeightFraction.coerceAtLeast(0.02f))
                            .fillMaxWidth()
                            .background(
                                barColor, 
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                            )
                    )
                }
            }
        }
        
        // Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            data.keys.forEach { label ->
                Text(
                    text = label.split("-")[0].split(" ")[0].take(5), // Better truncation
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorResource(id = R.color.text_secondary),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SimpleLineChart(
    dataPoints: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = colorResource(id = R.color.workout_accent)
) {
    if (dataPoints.isEmpty()) return
    
    val maxVal = dataPoints.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val spacing = width / (dataPoints.size - 1).coerceAtLeast(1)
        
        val path = Path().apply {
            dataPoints.forEachIndexed { index, value ->
                val x = index * spacing
                val y = height - (value / maxVal * height)
                
                if (index == 0) moveTo(x, y)
                else lineTo(x, y)
            }
        }
        
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx())
        )
        
        // Draw points
        dataPoints.forEachIndexed { index, value ->
            val x = index * spacing
            val y = height - (value / maxVal * height)
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
