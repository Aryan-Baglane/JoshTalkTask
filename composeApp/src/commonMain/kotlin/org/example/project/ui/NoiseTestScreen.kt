package org.example.project.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// --- CORRECTED IMPORTS FOR MOKO MVVM ---
import dev.icerock.moko.mvvm.compose.getViewModel
import dev.icerock.moko.mvvm.compose.viewModelFactory
import kotlinx.coroutines.delay
// ----------------------------------------

import org.example.project.platform.rememberPlatformSpecifics
import org.example.project.viewmodel.NoiseTestViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoiseTestScreen(
    onPass: () -> Unit,
    onBack: () -> Unit
) {
    val specifics = rememberPlatformSpecifics()
    val viewModel = getViewModel(
        NoiseTestViewModel::class,
        viewModelFactory { NoiseTestViewModel(specifics) }
    )
    val state by viewModel.state.collectAsState()

    var isTesting by remember { mutableStateOf(false) }
    var testProgress by remember { mutableStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }
    var canProceed by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sample Task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        content = { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Test Ambient Noise Level",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Before you can start the call we will have to check your ambient noise level.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Keep DB meter exactly like before
                DecibelMeterCircular(db = state.currentDb, size = 300.dp)

                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = testProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                var isTesting by remember { mutableStateOf(false) }

                Button(
                    onClick = {
                        isTesting = true
                        message = null
                        canProceed = false
                        testProgress = 0f
                        viewModel.startTest()
                    },
                    enabled = !isTesting
                ) {
                    Text(if (isTesting) "Testing..." else "Start Test")
                }

// Launch the 10-second test when `isTesting` becomes true
                if (isTesting) {
                    LaunchedEffect(isTesting) {
                        val steps = 100
                        var sumDb = 0
                        repeat(steps) { i ->
                            sumDb += state.currentDb
                            testProgress = (i + 1) / steps.toFloat()
                            delay(100L)
                        }
                        isTesting = false
                        val avgDb = sumDb / steps
                        if (avgDb < 30) {
                            message = "You are good to go!"
                            canProceed = true
                        } else {
                            message = "Please move to a quiet place and test again."
                            canProceed = false
                        }
                    }
                }


                Spacer(modifier = Modifier.height(16.dp))

                message?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canProceed) Color.Green else Color.Red
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onPass,
                    enabled = true,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth(0.7f)
                ) {
                    Text("Proceed to Task Selection")
                }
            }
        }
    )
}

@Composable
fun DecibelMeterCircular(db: Int, size: Dp = 200.dp) {
    val maxDb = 60
    // Smoothly animate the sweep angle
    val sweep by animateFloatAsState(
        targetValue = (db.toFloat() / maxDb * 270f).coerceIn(0f, 270f),
        animationSpec = tween(durationMillis = 300)
    )

    val gradientColors = listOf(Color(0xFF4CAF50), Color(0xFFFFEB3B), Color(0xFFF44336))
    val meterColor by animateColorAsState(
        targetValue = when {
            db < 30 -> gradientColors[0]
            db < 50 -> gradientColors[1]
            else -> gradientColors[2]
        },
        animationSpec = tween(500)
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = (size.value / 10).dp.toPx()
            val startAngle = 135f
            val sweepAngle = 270f

            // Background gradient arc
            drawArc(
                brush = androidx.compose.ui.graphics.Brush.sweepGradient(gradientColors),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Animated overlay arc
            drawArc(
                color = meterColor.copy(alpha = 0.5f),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            val markerStroke = (size.value / 75).dp.toPx()
            for (i in 0..6) {
                val angle = startAngle + i * 45f
                val rad = angle * (PI / 180f)
                val outer = size.value / 2
                val inner = outer - stroke
                val x1 = center.x + inner * cos(rad).toFloat()
                val y1 = center.y + inner * sin(rad).toFloat()
                val x2 = center.x + outer * cos(rad).toFloat()
                val y2 = center.y + outer * sin(rad).toFloat()
                drawLine(
                    color = Color.Gray,
                    start = androidx.compose.ui.geometry.Offset(x1, y1),
                    end = androidx.compose.ui.geometry.Offset(x2, y2),
                    strokeWidth = markerStroke
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$db dB",
                style = MaterialTheme.typography.headlineMedium,
                color = meterColor
            )
            Text(
                text = "0 — 60 dB",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray
            )
        }
    }
}