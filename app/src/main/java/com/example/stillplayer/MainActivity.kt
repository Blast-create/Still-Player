
package com.example.stillplayer

import android.app.PictureInPictureParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder

private val Dark = Color(0xFF101114)
private val Panel = Color(0xFF1B1D22)
private val Lime = Color(0xFFB7F36B)
private val Muted = Color(0xFF9A9DA7)

class MainActivity : ComponentActivity() {

    private var videos by mutableStateOf<List<Uri>>(emptyList())
    private var selected by mutableIntStateOf(0)

    private val picker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { result ->
        if (result.isNotEmpty()) {
            result.forEach { uri ->
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
            }
            videos = (videos + result).distinct()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            StillPlayerScreen(
                videos = videos,
                selected = selected,
                onAdd = { picker.launch(arrayOf("video/*")) },
                onSelect = { selected = it },
                onPip = { openPip() }
            )
        }
    }

    private fun openPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }
    }
}

@Composable
private fun StillPlayerScreen(
    videos: List<Uri>,
    selected: Int,
    onAdd: () -> Unit,
    onSelect: (Int) -> Unit,
    onPip: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val trackSelector = remember {
        DefaultTrackSelector(context)
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
    }

    var speed by remember { mutableFloatStateOf(1f) }
    var showSpeed by remember { mutableStateOf(false) }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    LaunchedEffect(videos, selected) {
        if (videos.isNotEmpty() && selected in videos.indices) {
            player.setMediaItems(
                videos.map { MediaItem.fromUri(it) },
                selected,
                0L
            )
            player.prepare()
            player.playWhenReady = true
        } else {
            player.clearMediaItems()
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Dark,
            surface = Panel,
            primary = Lime,
            onPrimary = Dark,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(containerColor = Dark) { padding ->

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {

                item {
                    Column(
                        Modifier.padding(
                            horizontal = 22.dp,
                            vertical = 22.dp
                        )
                    ) {
                        Text(
                            "STILL",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp
                        )
                        Text(
                            "VIDEO PLAYER",
                            color = Muted,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp
                        )
                    }
                }

                item {
                    Text(
                        "NOW PLAYING",
                        color = Muted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(
                            start = 22.dp,
                            bottom = 10.dp
                        )
                    )

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(
                                Color.Black,
                                RoundedCornerShape(18.dp)
                            )
                            .aspectRatio(16f / 9f)
                    ) {
                        if (videos.isNotEmpty()) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        this.player = player
                                        useController = true
                                        controllerShowTimeoutMs = 3500
                                        setShowBuffering(
                                            PlayerView.SHOW_BUFFERING_WHEN_PLAYING
                                        )
                                    }
                                },
                                update = {
                                    it.player = player
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.PlayCircleOutline,
                                    null,
                                    tint = Lime,
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    "Pilih video untuk mulai",
                                    color = Color.White
                                )
                                Text(
                                    "Video dari penyimpanan HP",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Tool(
                            "Speed",
                            "${speed}x",
                            Icons.Default.Speed,
                            Modifier.weight(1f)
                        ) {
                            showSpeed = true
                        }

                        Tool(
                            "Subtitle",
                            "Track",
                            Icons.Default.Subtitles,
                            Modifier.weight(1f)
                        ) {
                            TrackSelectionDialogBuilder(
                                context,
                                "Pilih subtitle",
                                player,
                                C.TRACK_TYPE_TEXT
                            ).build().show()
                        }

                        Tool(
                            "Audio",
                            "Track",
                            Icons.Default.GraphicEq,
                            Modifier.weight(1f)
                        ) {
                            TrackSelectionDialogBuilder(
                                context,
                                "Pilih audio",
                                player,
                                C.TRACK_TYPE_AUDIO
                            ).build().show()
                        }

                        Tool(
                            "Mini",
                            "PiP",
                            Icons.Default.PictureInPictureAlt,
                            Modifier.weight(1f),
                            onPip
                        )
                    }
                }

                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 22.dp,
                                end = 22.dp,
                                top = 10.dp,
                                bottom = 12.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Your library",
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${videos.size} video",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = onAdd,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Lime,
                                contentColor = Dark
                            )
                        ) {
                            Icon(Icons.Default.Add, null)
                            Text("Tambah video")
                        }
                    }
                }

                if (videos.isEmpty()) {
                    item {
                        Text(
                            "Library masih kosong",
                            color = Muted,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    itemsIndexed(videos) { index, uri ->

                        val name = remember(uri) {
                            var filename =
                                uri.lastPathSegment ?: "Video ${index + 1}"

                            context.contentResolver.query(
                                uri,
                                null,
                                null,
                                null,
                                null
                            )?.use { cursor ->
                                val column = cursor.getColumnIndex(
                                    OpenableColumns.DISPLAY_NAME
                                )
                                if (cursor.moveToFirst() && column >= 0) {
                                    filename =
                                        cursor.getString(column) ?: filename
                                }
                            }
                            filename
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 4.dp
                                )
                                .background(
                                    if (index == selected)
                                        Color(0xFF292E24)
                                    else Panel,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelect(index) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Movie,
                                null,
                                tint = Lime,
                                modifier = Modifier.size(28.dp)
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(Modifier.weight(1f)) {
                                Text(
                                    name,
                                    color = Color.White,
                                    maxLines = 1,
                                    fontSize = 13.sp
                                )
                                Text(
                                    if (index == selected)
                                        "Sedang diputar"
                                    else "Ketuk untuk putar",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                            }

                            Icon(
                                Icons.Default.PlayArrow,
                                null,
                                tint = Lime
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpeed) {
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            title = { Text("Kecepatan pemutaran") },
            text = {
                Column {
                    listOf(
                        0.5f, 0.75f, 1f, 1.25f,
                        1.5f, 1.75f, 2f
                    ).forEach { value ->

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    speed = value
                                    player.setPlaybackSpeed(value)
                                    showSpeed = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${value}x",
                                Modifier.weight(1f)
                            )

                            if (speed == value) {
                                Icon(
                                    Icons.Default.Check,
                                    null,
                                    tint = Lime
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSpeed = false }
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun Tool(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Panel,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            Modifier.padding(
                vertical = 10.dp,
                horizontal = 4.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = Lime)
            Text(title, color = Muted, fontSize = 9.sp)
            Text(
                value,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
