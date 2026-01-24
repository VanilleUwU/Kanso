@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.vanilletee.kanso.ui.components

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vanilletee.kanso.utils.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Cache for album art bitmaps and extracted colors
 */
private object AlbumArtCache {
    private val bitmapCache = LruCache<String, Bitmap>(5) // Cache up to 5 album arts
    private val colorsCache = LruCache<String, AlbumColors>(10) // Cache up to 10 color schemes

    fun getCachedBitmap(key: String): Bitmap? = bitmapCache.get(key)
    fun cacheBitmap(key: String, bitmap: Bitmap) = bitmapCache.put(key, bitmap)

    fun getCachedColors(key: String): AlbumColors? = colorsCache.get(key)
    fun cacheColors(key: String, colors: AlbumColors) = colorsCache.put(key, colors)

    fun generateKey(title: String, artist: String, isDarkTheme: Boolean): String = "$title-$artist-${if (isDarkTheme) "dark" else "light"}"
}

/**
 * Downscale bitmap for faster processing and less memory usage
 */
private fun Bitmap.downscale(maxSize: Int = 200): Bitmap {
    val ratio = minOf(maxSize.toFloat() / width, maxSize.toFloat() / height)
    if (ratio >= 1f) return this

    val newWidth = (width * ratio).toInt().coerceAtLeast(1)
    val newHeight = (height * ratio).toInt().coerceAtLeast(1)

    return Bitmap.createScaledBitmap(this, newWidth, newHeight, true)
}

/**
 * Color scheme extracted from album art
 */
data class AlbumColors(
    val backgroundColor: Color,
    val primaryColor: Color,
    val tertiaryColor: Color,
    val onBackgroundColor: Color
)

/**
 * Calculate relative luminance of a color (0 = darkest, 1 = lightest)
 */
private fun Color.luminance(): Float {
    val r = red
    val g = green
    val b = blue
    return 0.299f * r + 0.587f * g + 0.114f * b
}

/**
 * Check if a color is considered dark
 */
private fun Color.isDark(): Boolean = luminance() < 0.5f

/**
 * Extract seed color from album art and generate Material You tonal colors
 */
suspend fun extractColorsFromBitmapAsync(
    bitmap: Bitmap?,
    cacheKey: String,
    fallbackBackground: Color,
    fallbackPrimary: Color,
    fallbackTertiary: Color,
    fallbackOnBackground: Color,
    isDarkTheme: Boolean
): AlbumColors = withContext(Dispatchers.Default) {
    if (bitmap == null) {
        return@withContext AlbumColors(fallbackBackground, fallbackPrimary, fallbackTertiary, fallbackOnBackground)
    }

    // Check cache first
    AlbumArtCache.getCachedColors(cacheKey)?.let { return@withContext it }

    // Downscale for faster palette extraction
    val scaledBitmap = bitmap.downscale(100)

    val palette = Palette.from(scaledBitmap).generate()

    // Get the dominant/vibrant color as seed
    val seedColor = palette.vibrantSwatch?.rgb
        ?: palette.dominantSwatch?.rgb
        ?: palette.mutedSwatch?.rgb
        ?: fallbackPrimary.toArgb()

    // Generate Material You tonal palette from seed color
    // Using CAM16/HCT-like tonal mapping for proper Material You colors
    val seedHue = android.graphics.Color.valueOf(seedColor).run {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV((red() * 255).toInt(), (green() * 255).toInt(), (blue() * 255).toInt(), hsv)
        hsv[0]
    }

    // Generate tonal colors based on seed hue with proper Material You tone mappings
    val backgroundColor: Color
    val primaryColor: Color
    val tertiaryColor: Color
    val onBackgroundColor: Color

    // Shift hue by 60 degrees for tertiary color (analogous/triadic relationship)
    val tertiaryHue = (seedHue + 60) % 360f

    if (isDarkTheme) {
        // Dark theme tones: surface ~12% tone, primary ~80% tone
        backgroundColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.15f, 0.15f)))
        primaryColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.48f, 0.90f)))
        tertiaryColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(tertiaryHue, 0.40f, 0.90f)))
        onBackgroundColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.05f, 0.95f)))
    } else {
        // Light theme tones: surface ~94% tone, primary ~40% tone
        backgroundColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.08f, 0.96f)))
        primaryColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.70f, 0.55f)))
        tertiaryColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(tertiaryHue, 0.50f, 0.65f)))
        onBackgroundColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(seedHue, 0.10f, 0.15f)))
    }

    val colors = AlbumColors(backgroundColor, primaryColor, tertiaryColor, onBackgroundColor)
    AlbumArtCache.cacheColors(cacheKey, colors)
    return@withContext colors
}

/**
 * Synchronous version for remember block (uses cache)
 */
fun extractColorsFromBitmap(
    bitmap: Bitmap?,
    cacheKey: String,
    fallbackBackground: Color,
    fallbackPrimary: Color,
    fallbackTertiary: Color,
    fallbackOnBackground: Color
): AlbumColors {
    if (bitmap == null) {
        return AlbumColors(fallbackBackground, fallbackPrimary, fallbackTertiary, fallbackOnBackground)
    }

    // Return cached if available
    AlbumArtCache.getCachedColors(cacheKey)?.let { return it }

    // Fallback - will be updated async
    return AlbumColors(fallbackBackground, fallbackPrimary, fallbackTertiary, fallbackOnBackground)
}

/**
 * Music data class to hold current playback info
 */
data class MusicState(
    val title: String = "",
    val artist: String = "",
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val duration: Long = 0L,
    val position: Long = 0L,
    val hasActiveSession: Boolean = false,
    val packageName: String? = null
)

/**
 * Music widget that displays currently playing music
 * Shows album art, title, artist, play/pause, skip, and progress
 * Shows permission prompt if notification access is not granted
 */
@Composable
fun MusicWidget(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var musicState by remember { mutableStateOf(MusicState()) }
    var mediaController by remember { mutableStateOf<MediaController?>(null) }
    var processedAlbumArt by remember { mutableStateOf<Bitmap?>(null) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    var hasNotificationPermission by remember {
        mutableStateOf(PermissionHelper.isNotificationListenerEnabled(context))
    }
    var showPermissionDialog by remember { mutableStateOf(false) }

    // Re-check permission when app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = PermissionHelper.isNotificationListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Process album art asynchronously when it changes
    LaunchedEffect(musicState.albumArt, musicState.title, musicState.artist) {
        val originalArt = musicState.albumArt
        if (originalArt == null) {
            processedAlbumArt = null
            return@LaunchedEffect
        }

        val cacheKey = AlbumArtCache.generateKey(musicState.title, musicState.artist, false) // Theme doesn't matter for bitmap cache

        // Check cache first
        val cached = AlbumArtCache.getCachedBitmap(cacheKey)
        if (cached != null) {
            processedAlbumArt = cached
            return@LaunchedEffect
        }

        // Process on background thread
        withContext(Dispatchers.Default) {
            val scaled = originalArt.downscale(300)
            AlbumArtCache.cacheBitmap(cacheKey, scaled)
            processedAlbumArt = scaled
        }
    }

    // Update position more frequently (every 100ms)
    LaunchedEffect(musicState.isPlaying, musicState.hasActiveSession) {
        if (musicState.isPlaying && musicState.hasActiveSession) {
            while (true) {
                delay(100)
                mediaController?.let { controller ->
                    val currentPosition = controller.playbackState?.position ?: 0L
                    if (currentPosition != musicState.position) {
                        musicState = musicState.copy(position = currentPosition)
                    }
                }
            }
        }
    }

    // Callback for playback state changes - needs to be remembered so we can unregister
    var currentCallback by remember { mutableStateOf<MediaController.Callback?>(null) }

    // Listen for media session changes only if permission is granted
    DisposableEffect(context, hasNotificationPermission) {
        if (!hasNotificationPermission) {
            musicState = MusicState()
            return@DisposableEffect onDispose { }
        }

        val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager

        // Create callback that will be registered to the current controller
        val callback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) {
                updateMusicState(mediaController) { musicState = it }
            }

            override fun onMetadataChanged(metadata: MediaMetadata?) {
                updateMusicState(mediaController) { musicState = it }
            }
        }
        currentCallback = callback

        val sessionListener = object : MediaSessionManager.OnActiveSessionsChangedListener {
            override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
                // Unregister callback from old controller
                try {
                    mediaController?.unregisterCallback(callback)
                } catch (e: Exception) {
                    // Ignore
                }

                val controller = controllers?.firstOrNull()
                mediaController = controller
                updateMusicState(controller) { musicState = it }

                // Register callback to new controller
                controller?.registerCallback(callback)
            }
        }

        // Try to get active sessions (requires notification listener permission)
        try {
            val componentName = ComponentName(context, MusicNotificationListenerService::class.java)
            val controllers = mediaSessionManager?.getActiveSessions(componentName)
            val controller = controllers?.firstOrNull()
            mediaController = controller
            updateMusicState(controller) { musicState = it }

            // Register callback to initial controller
            controller?.registerCallback(callback)

            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionListener, componentName)
        } catch (e: SecurityException) {
            // Notification listener permission not granted
            hasNotificationPermission = false
            musicState = MusicState()
        }

        onDispose {
            try {
                mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionListener)
                mediaController?.unregisterCallback(callback)
            } catch (e: Exception) {
                // Ignore cleanup errors
            }
        }
    }

    // Retry loading album art if it's missing but we have a title
    // Some music apps update metadata asynchronously
    LaunchedEffect(musicState.title, musicState.artist, musicState.albumArt) {
        if (musicState.albumArt == null && musicState.title.isNotEmpty() && mediaController != null) {
            // Wait a bit for the music app to provide album art
            delay(300)
            updateMusicState(mediaController) { newState ->
                // Only update if we got album art and it's still the same song
                if (newState.albumArt != null &&
                    newState.title == musicState.title &&
                    newState.artist == musicState.artist) {
                    musicState = newState
                }
            }
            // Try again after a longer delay if still no art
            if (musicState.albumArt == null) {
                delay(700)
                updateMusicState(mediaController) { newState ->
                    if (newState.albumArt != null &&
                        newState.title == musicState.title &&
                        newState.artist == musicState.artist) {
                        musicState = newState
                    }
                }
            }
        }
    }

    // Show permission dialog
    if (showPermissionDialog) {
        PermissionDialog(
            permissionType = PermissionType.NOTIFICATION_LISTENER,
            onGrantClick = {
                showPermissionDialog = false
                PermissionHelper.openNotificationListenerSettings(context)
            },
            onDismiss = {
                showPermissionDialog = false
            }
        )
    }

    // Show permission prompt if not granted
    if (!hasNotificationPermission) {
        MusicWidgetPermissionPrompt(
            onClick = { showPermissionDialog = true },
            modifier = modifier
        )
    } else if (musicState.hasActiveSession) {
        // Show widget if there's an active music session
        MusicWidgetContent(
            musicState = musicState,
            onPlayPauseClick = {
                mediaController?.let { controller ->
                    if (musicState.isPlaying) {
                        controller.transportControls.pause()
                        // Optimistic UI update - immediately show paused state
                        musicState = musicState.copy(isPlaying = false)
                    } else {
                        controller.transportControls.play()
                        // Optimistic UI update - immediately show playing state
                        musicState = musicState.copy(isPlaying = true)
                    }
                }
            },
            onSkipNextClick = {
                mediaController?.transportControls?.skipToNext()
            },
            onWidgetClick = {
                // Open the music app
                musicState.packageName?.let { packageName ->
                    try {
                        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                        intent?.let {
                            it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(it)
                        }
                    } catch (e: Exception) {
                        // Ignore if app can't be launched
                    }
                }
            },
            modifier = modifier
        )
    }
    // If permission is granted but no music playing, show nothing
}

/**
 * Prompt shown when notification access permission is not granted
 */
@Composable
private fun MusicWidgetPermissionPrompt(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
        color = backgroundColor,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Notification icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Text
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Enable Music Widget",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap to grant notification access",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Arrow indicator
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Main music widget content with album art, controls, and progress
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicWidgetContent(
    musicState: MusicState,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onWidgetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = androidx.compose.foundation.isSystemInDarkTheme()

    val fallbackBackground = MaterialTheme.colorScheme.surfaceContainerHigh
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val fallbackTertiary = MaterialTheme.colorScheme.tertiary
    val fallbackOnBackground = MaterialTheme.colorScheme.onSurface

    val cacheKey = remember(musicState.title, musicState.artist, isDarkTheme) {
        AlbumArtCache.generateKey(musicState.title, musicState.artist, isDarkTheme)
    }

    var albumColors by remember { mutableStateOf(AlbumColors(fallbackBackground, fallbackPrimary, fallbackTertiary, fallbackOnBackground)) }

    // Extract Material You colors from album art seed
    LaunchedEffect(musicState.albumArt, cacheKey, isDarkTheme) {
        albumColors = extractColorsFromBitmapAsync(
            musicState.albumArt,
            cacheKey,
            fallbackBackground,
            fallbackPrimary,
            fallbackTertiary,
            fallbackOnBackground,
            isDarkTheme
        )
    }

    val backgroundColor = albumColors.backgroundColor
    val primaryColor = albumColors.primaryColor
    val tertiaryColor = albumColors.tertiaryColor
    val onBackgroundColor = albumColors.onBackgroundColor

    val outerCornerRadius = 32.dp
    val innerCornerRadius = 8.dp
    val gap = 4.dp

    // Progress bar height for calculations
    val progressBarHeight = 30.dp

    // Track if we've initialized the animation (to skip animation on first load)
    var hasInitializedAnimation by remember { mutableStateOf(false) }
    var previousIsPlaying by remember { mutableStateOf<Boolean?>(null) }

    // Progress bar offset - slides down when playing, up behind music info when paused
    val progressBarOffsetAnimatable = remember { Animatable(0f) }

    // Music info offset - moves up slightly when playing, down when paused
    val musicInfoOffsetAnimatable = remember { Animatable(0f) }

    // Handle animation - only animate after user interaction, not on initial load
    LaunchedEffect(musicState.isPlaying) {
        val targetProgressOffset = if (musicState.isPlaying) 0f else -progressBarHeight.value
        val targetMusicInfoOffset = if (musicState.isPlaying) -12f else 0f

        if (!hasInitializedAnimation || previousIsPlaying == null) {
            // First time: snap to position without animation
            progressBarOffsetAnimatable.snapTo(targetProgressOffset)
            musicInfoOffsetAnimatable.snapTo(targetMusicInfoOffset)
            hasInitializedAnimation = true
        } else if (previousIsPlaying != musicState.isPlaying) {
            // User toggled play/pause: animate
            launch {
                progressBarOffsetAnimatable.animateTo(
                    targetValue = targetProgressOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                musicInfoOffsetAnimatable.animateTo(
                    targetValue = targetMusicInfoOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
        previousIsPlaying = musicState.isPlaying
    }

    val progressBarOffset = progressBarOffsetAnimatable.value.dp
    val musicInfoOffset = musicInfoOffsetAnimatable.value.dp

    // Use Box to layer progress bar behind music info
    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        // Progress bar layer (behind music info) - uses offset animation for actual movement
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(0f) // Behind music info
                .padding(top = 88.dp) // Position below music info
                .offset(y = progressBarOffset)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(
                    topStart = innerCornerRadius,
                    topEnd = innerCornerRadius,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = backgroundColor,
                tonalElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LinearWavyProgressIndicator(
                        progress = {
                            if (musicState.duration > 0) {
                                (musicState.position.toFloat() / musicState.duration.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = tertiaryColor,
                        trackColor = onBackgroundColor.copy(alpha = 0.2f),
                        amplitude = { if (musicState.isPlaying) 1f else 0f },
                        wavelength = 32.dp,
                        waveSpeed = 15.dp
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f) // In front of progress bar
                .offset(y = musicInfoOffset)
                .clickable(onClick = onWidgetClick),
            shape = RoundedCornerShape(outerCornerRadius),
            color = backgroundColor,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular album art with crossfade animation
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Crossfade(
                        targetState = musicState.albumArt,
                        animationSpec = tween(durationMillis = 300),
                        modifier = Modifier.fillMaxSize(),
                        label = "albumArtCrossfade"
                    ) { albumArt ->
                        if (albumArt != null) {
                            Image(
                                bitmap = albumArt.asImageBitmap(),
                                contentDescription = "Album art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title and artist
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = musicState.title.ifEmpty { "Not playing" },
                        style = MaterialTheme.typography.titleSmall,
                        color = onBackgroundColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = musicState.artist.ifEmpty { "Unknown artist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = onBackgroundColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Button group with play/pause (primary) and skip (secondary)
                // Animation states for button press
                var playPausePressed by remember { mutableStateOf(false) }
                var skipPressed by remember { mutableStateOf(false) }

                val playPauseOuterCorner by animateDpAsState(
                    targetValue = if (playPausePressed) 22.dp else 20.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "playPauseOuter"
                )
                val playPauseInnerCorner by animateDpAsState(
                    targetValue = if (playPausePressed) 22.dp else 6.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "playPauseInner"
                )

                val skipOuterCorner by animateDpAsState(
                    targetValue = if (skipPressed) 22.dp else 20.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "skipOuter"
                )
                val skipInnerCorner by animateDpAsState(
                    targetValue = if (skipPressed) 22.dp else 6.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "skipInner"
                )

                // Reset animation after press
                LaunchedEffect(playPausePressed) {
                    if (playPausePressed) {
                        delay(100)
                        playPausePressed = false
                    }
                }
                LaunchedEffect(skipPressed) {
                    if (skipPressed) {
                        delay(100)
                        skipPressed = false
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Play/Pause button (primary)
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = playPauseOuterCorner,
                            topEnd = playPauseInnerCorner,
                            bottomStart = playPauseOuterCorner,
                            bottomEnd = playPauseInnerCorner
                        ),
                        color = primaryColor,
                        onClick = {
                            playPausePressed = true
                            onPlayPauseClick()
                        }
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (musicState.isPlaying) "Pause" else "Play",
                                tint = backgroundColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(3.dp))

                    // Skip next button (secondary)
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = skipInnerCorner,
                            topEnd = skipOuterCorner,
                            bottomStart = skipInnerCorner,
                            bottomEnd = skipOuterCorner
                        ),
                        color = primaryColor.copy(alpha = 0.3f),
                        onClick = {
                            skipPressed = true
                            onSkipNextClick()
                        }
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Skip next",
                                tint = primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Update music state from media controller
 */
private fun updateMusicState(
    controller: MediaController?,
    onUpdate: (MusicState) -> Unit
) {
    if (controller == null) {
        onUpdate(MusicState())
        return
    }

    val metadata = controller.metadata
    val playbackState = controller.playbackState

    val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
    val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
    // Get album art - try multiple metadata keys
    val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    val position = playbackState?.position ?: 0L
    val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING
    val packageName = controller.packageName

    onUpdate(
        MusicState(
            title = title,
            artist = artist,
            albumArt = albumArt,
            isPlaying = isPlaying,
            duration = duration,
            position = position,
            hasActiveSession = title.isNotEmpty() || artist.isNotEmpty(),
            packageName = packageName
        )
    )
}
