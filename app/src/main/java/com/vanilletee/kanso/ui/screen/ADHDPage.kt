package com.vanilletee.kanso.ui.screen

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Data class representing a haptic pattern
 */
data class HapticPattern(
    val name: String,
    val description: String,
    val category: String,
    val effect: (Vibrator, Float) -> Unit
)

/**
 * ADHD Focus Page with various vibration, rumble, and haptic patterns.
 * Hidden feature unlocked by tapping version number 10 times in settings.
 * Supports Android vibration APIs including newer haptic effects.
 */
@Composable
fun ADHDPage(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    var currentlyPlaying by remember { mutableStateOf<String?>(null) }
    var intensity by remember { mutableFloatStateOf(0.7f) }

    // Cancel vibration when leaving the page
    DisposableEffect(Unit) {
        onDispose {
            vibrator.cancel()
        }
    }

    val patterns = remember { createHapticPatterns() }
    val groupedPatterns = remember(patterns) { patterns.groupBy { it.category } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🧠",
                    style = MaterialTheme.typography.displayMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Focus Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Haptic patterns to help you focus",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Intensity slider
            IntensityControl(
                intensity = intensity,
                onIntensityChange = { intensity = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Pattern list
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedPatterns.forEach { (category, categoryPatterns) ->
                    item(key = "header_$category") {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }

                    items(
                        items = categoryPatterns,
                        key = { it.name }
                    ) { pattern ->
                        HapticPatternCard(
                            pattern = pattern,
                            isPlaying = currentlyPlaying == pattern.name,
                            intensity = intensity,
                            onPlay = {
                                if (currentlyPlaying == pattern.name) {
                                    vibrator.cancel()
                                    currentlyPlaying = null
                                } else {
                                    vibrator.cancel()
                                    currentlyPlaying = pattern.name
                                    pattern.effect(vibrator, intensity)
                                }
                            },
                            onStop = {
                                vibrator.cancel()
                                currentlyPlaying = null
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
private fun IntensityControl(
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Intensity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${(intensity * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0.1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                )
            )
        }
    }
}

@Composable
private fun HapticPatternCard(
    pattern: HapticPattern,
    isPlaying: Boolean,
    intensity: Float,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.02f else 1f,
        animationSpec = tween(200),
        label = "scale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable { onPlay() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play/Stop button
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = if (isPlaying)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { if (isPlaying) onStop() else onPlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Play",
                        tint = if (isPlaying)
                            MaterialTheme.colorScheme.onError
                        else
                            MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Pattern info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = pattern.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPlaying)
                        MaterialTheme.colorScheme.onSecondaryContainer
                    else
                        MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pattern.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaying)
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Playing indicator
            if (isPlaying) {
                PlayingIndicator()
            }
        }
    }
}

@Composable
private fun PlayingIndicator() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val animatedHeight by animateFloatAsState(
                targetValue = if (index % 2 == 0) 16f else 24f,
                animationSpec = tween(
                    durationMillis = 300,
                    delayMillis = index * 100
                ),
                label = "bar_$index"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(animatedHeight.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/**
 * Create all available haptic patterns
 */
private fun createHapticPatterns(): List<HapticPattern> {
    return listOf(
        // Rhythmic Patterns
        HapticPattern(
            name = "Heartbeat",
            description = "Calming double-pulse rhythm",
            category = "Rhythmic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 100, 100, 100, 600)
                    val amplitudes = intArrayOf(0, amp, 0, (amp * 0.7).toInt(), 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 100, 100, 100, 600), 0)
                }
            }
        ),
        HapticPattern(
            name = "Breathing",
            description = "Slow inhale-exhale pattern",
            category = "Rhythmic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // 4 seconds inhale, 4 seconds exhale
                    val pattern = longArrayOf(0, 200, 100, 200, 100, 200, 100, 200, 100, 200, 100, 200, 100, 200, 100, 200, 3000)
                    val amplitudes = intArrayOf(
                        0,
                        (amp * 0.2).toInt(), 0,
                        (amp * 0.35).toInt(), 0,
                        (amp * 0.5).toInt(), 0,
                        (amp * 0.65).toInt(), 0,
                        (amp * 0.8).toInt(), 0,
                        (amp * 0.65).toInt(), 0,
                        (amp * 0.4).toInt(), 0,
                        (amp * 0.2).toInt(),
                        0
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 2000, 1000, 2000, 1000), 0)
                }
            }
        ),
        HapticPattern(
            name = "Metronome",
            description = "Steady beat for focus",
            category = "Rhythmic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 50, 950)
                    val amplitudes = intArrayOf(0, amp, 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 50, 950), 0)
                }
            }
        ),
        HapticPattern(
            name = "Fast Pulse",
            description = "Quick rhythmic pulses",
            category = "Rhythmic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 30, 70)
                    val amplitudes = intArrayOf(0, amp, 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 30, 70), 0)
                }
            }
        ),

        // Rumble Patterns
        HapticPattern(
            name = "Deep Rumble",
            description = "Low continuous vibration",
            category = "Rumble",
            effect = { vibrator, intensity ->
                val amp = (intensity * 200).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(10000, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(10000)
                }
            }
        ),
        HapticPattern(
            name = "Ocean Waves",
            description = "Rising and falling intensity",
            category = "Rumble",
            effect = { vibrator, intensity ->
                val maxAmp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 500, 0, 500, 0, 500, 0, 500, 0, 500, 0, 500, 0, 1000)
                    val amplitudes = intArrayOf(
                        0,
                        (maxAmp * 0.3).toInt(),
                        (maxAmp * 0.5).toInt(),
                        (maxAmp * 0.7).toInt(),
                        (maxAmp * 0.9).toInt(),
                        maxAmp,
                        (maxAmp * 0.9).toInt(),
                        (maxAmp * 0.7).toInt(),
                        (maxAmp * 0.5).toInt(),
                        (maxAmp * 0.3).toInt(),
                        (maxAmp * 0.1).toInt(),
                        0,
                        0,
                        0
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 1000, 200, 1000, 200, 1000, 200), 0)
                }
            }
        ),
        HapticPattern(
            name = "Thunder",
            description = "Powerful rumbling bursts",
            category = "Rumble",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 300, 100, 500, 200, 200, 50, 100, 800)
                    val amplitudes = intArrayOf(0, amp, 0, amp, 0, (amp * 0.8).toInt(), 0, (amp * 0.6).toInt(), 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 300, 100, 500, 200, 200, 50, 100), 0)
                }
            }
        ),

        // Haptic Effects (Android O+)
        HapticPattern(
            name = "Click Train",
            description = "Series of sharp clicks",
            category = "Haptic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 10, 90, 10, 90, 10, 90, 10, 90, 10, 590)
                    val amplitudes = intArrayOf(0, amp, 0, amp, 0, amp, 0, amp, 0, amp, 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 10, 90, 10, 90, 10, 90, 10, 90, 10, 590), 0)
                }
            }
        ),
        HapticPattern(
            name = "Tick Tock",
            description = "Alternating taps",
            category = "Haptic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 20, 480, 40, 460)
                    val amplitudes = intArrayOf(0, amp, 0, (amp * 0.6).toInt(), 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 20, 480, 40, 460), 0)
                }
            }
        ),
        HapticPattern(
            name = "Morse SOS",
            description = "Classic SOS pattern",
            category = "Haptic",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // S: ... O: --- S: ...
                    val pattern = longArrayOf(
                        0, 100, 100, 100, 100, 100, 300, // S
                        300, 100, 300, 100, 300, 300,    // O
                        100, 100, 100, 100, 100, 700     // S + pause
                    )
                    val amplitudes = intArrayOf(
                        0, amp, 0, amp, 0, amp, 0,
                        amp, 0, amp, 0, amp, 0,
                        amp, 0, amp, 0, amp, 0
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(
                        0, 100, 100, 100, 100, 100, 300,
                        300, 100, 300, 100, 300, 300,
                        100, 100, 100, 100, 100, 700
                    ), 0)
                }
            }
        ),

        // Focus Patterns
        HapticPattern(
            name = "Pomodoro Timer",
            description = "25min work reminder pulses",
            category = "Focus",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // Gentle reminder every 5 seconds
                    val pattern = longArrayOf(0, 30, 4970)
                    val amplitudes = intArrayOf(0, (amp * 0.5).toInt(), 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 30, 4970), 0)
                }
            }
        ),
        HapticPattern(
            name = "Attention Anchor",
            description = "Periodic grounding pulses",
            category = "Focus",
            effect = { vibrator, intensity ->
                val amp = (intensity * 255).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 150, 150, 50, 2650)
                    val amplitudes = intArrayOf(0, amp, 0, (amp * 0.5).toInt(), 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 150, 150, 50, 2650), 0)
                }
            }
        ),
        HapticPattern(
            name = "Study Pulse",
            description = "Subtle background rhythm",
            category = "Focus",
            effect = { vibrator, intensity ->
                val amp = (intensity * 150).toInt() // Lower max for subtle effect
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 20, 1980)
                    val amplitudes = intArrayOf(0, amp, 0)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 20, 1980), 0)
                }
            }
        ),

        // Calming Patterns
        HapticPattern(
            name = "Gentle Waves",
            description = "Soft, soothing pulses",
            category = "Calming",
            effect = { vibrator, intensity ->
                val amp = (intensity * 180).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 300, 200, 400, 300, 500, 400, 600, 1300)
                    val amplitudes = intArrayOf(
                        0,
                        (amp * 0.3).toInt(), 0,
                        (amp * 0.5).toInt(), 0,
                        (amp * 0.4).toInt(), 0,
                        (amp * 0.2).toInt(),
                        0
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 300, 200, 400, 300, 500, 400, 600, 1300), 0)
                }
            }
        ),
        HapticPattern(
            name = "Rain Drops",
            description = "Random gentle taps",
            category = "Calming",
            effect = { vibrator, intensity ->
                val amp = (intensity * 200).toInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 15, 200, 10, 350, 20, 150, 10, 400, 15, 250, 10, 600)
                    val amplitudes = intArrayOf(
                        0, (amp * 0.5).toInt(), 0, (amp * 0.3).toInt(), 0,
                        (amp * 0.7).toInt(), 0, (amp * 0.4).toInt(), 0,
                        (amp * 0.6).toInt(), 0, (amp * 0.35).toInt(), 0
                    )
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 15, 200, 10, 350, 20, 150, 10, 400, 15, 250, 10, 600), 0)
                }
            }
        ),
        HapticPattern(
            name = "Purr",
            description = "Continuous gentle vibration",
            category = "Calming",
            effect = { vibrator, intensity ->
                val amp = (intensity * 120).toInt() // Very gentle
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(15000, amp))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(15000)
                }
            }
        )
    )
}
