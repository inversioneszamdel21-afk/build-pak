package com.sleek.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import coil.compose.AsyncImage

private val Bg = Color(0xFF0E0F14)
private val Card = Color(0xFF181A22)
private val Accent = Color(0xFFB69CFF)
private val Muted = Color(0xFF8D90A0)

@Composable
fun SleekTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Card),
        content = content
    )
}

@Composable
fun SleekApp(vm: PlayerViewModel) {
    val ctx = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) vm.loadSongs()
    }
    LaunchedEffect(Unit) {
        if (granted) vm.loadSongs() else launcher.launch(perm)
    }

    var showPlayer by remember { mutableStateOf(false) }
    BackHandler(showPlayer) { showPlayer = false }

    Box(Modifier.fillMaxSize().background(Bg)) {
        if (!granted) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Necesito acceso a tu música", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Para mostrar las canciones guardadas en tu teléfono.",
                    color = Muted, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Accent)
                        .clickable { launcher.launch(perm) }
                        .padding(horizontal = 28.dp, vertical = 12.dp)
                ) { Text("Dar permiso", color = Bg, fontWeight = FontWeight.Bold) }
            }
        } else {
            Library(vm)
        }

        if (vm.current != null && !showPlayer) {
            MiniPlayer(vm, Modifier.align(Alignment.BottomCenter)) { showPlayer = true }
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            NowPlaying(vm) { showPlayer = false }
        }
    }
}

@Composable
private fun Library(vm: PlayerViewModel) {
    var query by remember { mutableStateOf("") }
    val list = remember(vm.songs, query) {
        if (query.isBlank()) vm.songs
        else vm.songs.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Tu música",
            color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp)
        )
        Text("${vm.songs.size} canciones", color = Muted, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Buscar canciones, artistas…", color = Muted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Muted) },
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Card, unfocusedContainerColor = Card,
                focusedBorderColor = Accent, unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                cursorColor = Accent
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)) {
            items(list, key = { it.id }) { song ->
                SongRow(song, song.id == vm.current?.id) { vm.play(song, list) }
            }
        }
    }
}

@Composable
private fun Art(song: Song?, modifier: Modifier, corner: Int = 12) {
    Box(
        modifier.clip(RoundedCornerShape(corner.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3A2F66), Color(0xFF1C1F2E)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = Accent.copy(alpha = 0.6f), modifier = Modifier.fillMaxSize(0.4f))
        if (song != null) {
            AsyncImage(
                model = song.artUri, contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SongRow(song: Song, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Art(song, Modifier.size(52.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = if (active) Accent else Color.White,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(song.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(fmt(song.durationMs), color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun MiniPlayer(vm: PlayerViewModel, modifier: Modifier, onOpen: () -> Unit) {
    val song = vm.current ?: return
    val progress = if (vm.duration > 0) vm.position.toFloat() / vm.duration else 0f
    Column(
        modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)).background(Card).clickable(onClick = onOpen)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(song, Modifier.size(46.dp), 10)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { vm.togglePlay() }) {
                Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = { vm.next() }) {
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White)
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF2A2D3A))) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).background(Accent))
        }
    }
}

@Composable
private fun NowPlaying(vm: PlayerViewModel, onClose: () -> Unit) {
    val song = vm.current
    var showLyrics by remember { mutableStateOf(false) }
    var seeking by remember { mutableStateOf<Float?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2B2250), Bg, Bg)))
            .statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showLyrics = !showLyrics }) {
                Icon(Icons.Rounded.Lyrics, null, tint = if (showLyrics) Accent else Color.White)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (showLyrics) {
                LyricsView(vm, Modifier.fillMaxSize())
            } else {
                Art(song, Modifier.fillMaxWidth().aspectRatio(1f), 28)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(song?.title ?: "", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song?.artist ?: "", color = Muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

        val dur = vm.duration.coerceAtLeast(1L).toFloat()
        Slider(
            value = (seeking ?: vm.position.toFloat()).coerceIn(0f, dur),
            onValueChange = { seeking = it },
            onValueChangeFinished = {
                seeking?.let { vm.seekTo(it.toLong()) }
                seeking = null
            },
            valueRange = 0f..dur,
            colors = SliderDefaults.colors(
                thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Color(0xFF2A2D3A)
            )
        )
        Row(Modifier.fillMaxWidth()) {
            Text(fmt((seeking ?: vm.position.toFloat()).toLong()), color = Muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(fmt(vm.duration), color = Muted, fontSize = 12.sp)
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.toggleShuffle() }) {
                Icon(Icons.Rounded.Shuffle, null, tint = if (vm.shuffle) Accent else Muted)
            }
            IconButton(onClick = { vm.previous() }) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Accent).clickable { vm.togglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    null, tint = Bg, modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = { vm.next() }) {
                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = { vm.cycleRepeat() }) {
                Icon(
                    if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    null,
                    tint = if (vm.repeatMode == Player.REPEAT_MODE_OFF) Muted else Accent
                )
            }
        }
    }
}

@Composable
private fun LyricsView(vm: PlayerViewModel, modifier: Modifier) {
    val l = vm.lyrics
    when {
        vm.lyricsLoading -> Box(modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Accent)
        }
        l == null -> Box(modifier, contentAlignment = Alignment.Center) {
            Text("No encontré la letra de esta canción", color = Muted, textAlign = TextAlign.Center)
        }
        l.synced.isNotEmpty() -> {
            val state = rememberLazyListState()
            val idx = l.synced.indexOfLast { it.timeMs <= vm.position }
            LaunchedEffect(idx) {
                if (idx >= 0) state.animateScrollToItem(maxOf(0, idx - 2))
            }
            LazyColumn(modifier, state, contentPadding = PaddingValues(vertical = 24.dp)) {
                itemsIndexed(l.synced) { i, line ->
                    Text(
                        line.text.ifBlank { "♪" },
                        color = if (i == idx) Color.White else Muted,
                        fontSize = if (i == idx) 26.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            .clickable { vm.seekTo(line.timeMs) }
                    )
                }
            }
        }
        else -> LazyColumn(modifier, contentPadding = PaddingValues(vertical = 16.dp)) {
            item { Text(l.plain ?: "", color = Color.White, fontSize = 18.sp, lineHeight = 28.sp) }
        }
    }
}

private fun fmt(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
