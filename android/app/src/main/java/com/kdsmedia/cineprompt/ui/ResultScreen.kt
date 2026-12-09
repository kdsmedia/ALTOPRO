package com.kdsmedia.cineprompt.ui

import android.content.Intent
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.kdsmedia.cineprompt.domain.EpisodeSlot
import com.kdsmedia.cineprompt.data.model.MediaState
import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.Scene
import com.kdsmedia.cineprompt.domain.ScriptFormatter
import com.kdsmedia.cineprompt.ui.components.ChipLabel
import com.kdsmedia.cineprompt.ui.components.DropdownField
import com.kdsmedia.cineprompt.ui.components.SectionCard
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Emerald400
import com.kdsmedia.cineprompt.ui.theme.Rose500
import com.kdsmedia.cineprompt.ui.theme.Sky400
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc300
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc700
import com.kdsmedia.cineprompt.ui.theme.Zinc800
import com.kdsmedia.cineprompt.ui.theme.Zinc900
import com.kdsmedia.cineprompt.ui.theme.Zinc950
import java.io.File

@Composable
fun ResultScreen(state: UiState, viewModel: CinePromptViewModel) {
    val project = state.project
    if (project == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Belum ada proyek.", color = Zinc400)
        }
        return
    }

    var selectedEpisode by rememberSaveable(project.id) { mutableStateOf(1) }
    var showBible by rememberSaveable(project.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val currentEpisode = project.blueprint.episodes
        .firstOrNull { it.episodeNumber == selectedEpisode }
        ?: project.blueprint.episodes.first()
    val scenes = project.scenes.filter {
        it.sceneNumber in currentEpisode.startScene..currentEpisode.endScene
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Zinc950),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { viewModel.openScreen(Screen.STUDIO) }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null, tint = Amber500)
                    Spacer(Modifier.width(4.dp))
                    Text("Studio", color = Amber500)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = viewModel::saveProjectEdits) {
                    Text("Simpan", color = Zinc400)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Zinc100
                )
                Text(
                    text = project.synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc300
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChipLabel("${project.blueprint.totalMinutes} MENIT")
                    ChipLabel("${project.blueprint.episodesCount} EP", color = Zinc400)
                    ChipLabel("${project.scenes.size} SCENE", color = Zinc400)
                    ChipLabel(project.aspectRatio, color = Zinc400)
                }
                Text(
                    text = "${project.characterStyle} · ${project.dialogueLanguage} · ${project.genre}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber500
                )
            }
        }

        item {
            ThumbnailCard(
                project = project,
                state = state.thumbnail,
                onGenerate = viewModel::generateThumbnail,
                onExport = viewModel::exportThumbnail
            )
        }

        item {
            SectionCard(
                title = "Bible produksi",
                subtitle = "Kunci konsistensi wajah, busana, arsitektur, dan properti."
            ) {
                TextButton(onClick = { showBible = !showBible }) {
                    Text(if (showBible) "Sembunyikan detail" else "Tampilkan detail", color = Amber500)
                }
                if (showBible) {
                    project.characters.forEach { character ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Amber500
                            )
                            Text(
                                text = character.appearance,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Zinc300
                            )
                            Text(
                                text = "Busana terkunci: ${character.outfitLock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Zinc400
                            )
                        }
                    }
                    project.locations.forEach { location ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = location.locationName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Sky400
                            )
                            Text(
                                text = location.architectureAndPropsLock,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Zinc300
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Episode & scene") {
                DropdownField(
                    label = "Pilih episode",
                    selected = currentEpisode,
                    options = project.blueprint.episodes,
                    optionLabel = { episode: EpisodeSlot ->
                        "Episode ${episode.episodeNumber} · scene ${episode.startScene}–${episode.endScene}"
                    },
                    onSelect = { selectedEpisode = it.episodeNumber }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { viewModel.generateEpisodeImages(currentEpisode.episodeNumber) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gambar semua")
                    }
                    TextButton(onClick = viewModel::refreshMedia) {
                        Text("Muat ulang media", color = Zinc400)
                    }
                }
                Text(
                    text = "${scenes.count { state.images[it.sceneNumber] is MediaState.Ready }} dari " +
                        "${scenes.size} scene punya gambar. Pembuatan gambar memakai API berbayar.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
        }

        items(scenes, key = { it.sceneNumber }) { scene ->
            SceneCard(
                project = project,
                scene = scene,
                imageState = state.images[scene.sceneNumber] ?: MediaState.Idle,
                videoState = state.videos[scene.sceneNumber] ?: MediaState.Idle,
                videoProgress = state.videoProgress[scene.sceneNumber] ?: 0,
                onGenerateImage = { viewModel.generateSceneImage(scene.sceneNumber) },
                onExportImage = { viewModel.exportImage(scene.sceneNumber) },
                onGenerateVideo = { viewModel.generateSceneVideo(scene.sceneNumber) },
                onExportVideo = { viewModel.exportVideo(scene.sceneNumber) },
                onCopyScene = {
                    clipboard.setText(
                        AnnotatedString(ScriptFormatter.sceneText(scene, project.dialogueLanguage))
                    )
                }
            )
        }

        item {
            SectionCard(
                title = "Ekspor & bagikan",
                subtitle = "Naskah lengkap berisi semua episode dan prompt video."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = viewModel::exportScript,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber500,
                            contentColor = Zinc950
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan .TXT")
                    }
                    OutlinedButton(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, project.title)
                                putExtra(Intent.EXTRA_TEXT, viewModel.scriptText())
                            }
                            context.startActivity(Intent.createChooser(send, "Bagikan naskah"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(viewModel.scriptText()))
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin seluruh naskah", color = Zinc400)
                }
                Text(
                    text = "File disimpan ke Download/CinePrompt AI.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc700
                )
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun ThumbnailCard(
    project: Project,
    state: MediaState,
    onGenerate: () -> Unit,
    onExport: () -> Unit
) {
    SectionCard(
        title = "Thumbnail film",
        subtitle = "Poster utama. Foto pemeran yang dipilih di Studio dipakai sebagai referensi."
    ) {
        when (state) {
            is MediaState.Ready -> {
                AsyncImage(
                    model = File(state.path),
                    contentDescription = "Thumbnail ${project.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onExport) { Text("Unduh", color = Amber500) }
                    TextButton(onClick = onGenerate) { Text("Buat ulang", color = Zinc400) }
                }
            }
            is MediaState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Zinc800),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = Amber500)
                        Text("Membuat thumbnail...", color = Zinc400)
                    }
                }
            }
            is MediaState.Failed -> {
                Text(state.message, color = Rose500, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onGenerate) { Text("Coba lagi") }
            }
            MediaState.Idle -> {
                Button(
                    onClick = onGenerate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Zinc800,
                        contentColor = Zinc100
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buat Thumbnail")
                }
            }
        }
    }
}

@Composable
private fun SceneCard(
    project: Project,
    scene: Scene,
    imageState: MediaState,
    videoState: MediaState,
    videoProgress: Int,
    onGenerateImage: () -> Unit,
    onExportImage: () -> Unit,
    onGenerateVideo: () -> Unit,
    onExportVideo: () -> Unit,
    onCopyScene: () -> Unit
) {
    var expanded by rememberSaveable(scene.sceneNumber) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Zinc900),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Zinc800, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChipLabel("SCENE ${scene.sceneNumber.toString().padStart(3, '0')}")
                Spacer(Modifier.width(8.dp))
                ChipLabel("EP ${scene.episodeNumber}", color = Zinc400)
                Spacer(Modifier.weight(1f))
                Text(
                    text = scene.timeOfDay,
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
            Text(
                text = scene.locationName,
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Text(
                text = "${scene.cameraShot} · ${scene.shotCategory}",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc400
            )
            Text(
                text = scene.actionDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = Zinc300,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )

            SceneImageArea(
                sceneNumber = scene.sceneNumber,
                state = imageState,
                onGenerate = onGenerateImage,
                onExport = onExportImage
            )

            SceneVideoArea(
                state = videoState,
                progress = videoProgress,
                onGenerate = onGenerateVideo,
                onExport = onExportVideo
            )

            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    text = if (expanded) "Sembunyikan detail" else "Detail scene, dialog & prompt",
                    color = Amber500
                )
            }

            if (expanded) {
                DetailBlock("Kunci busana", scene.outfitState)
                DetailBlock("Kunci lokasi & properti", scene.locationPropsState)
                DetailBlock("Hook", scene.hook)
                DetailBlock("Transisi", scene.transition)
                DetailBlock("Figuran & lingkungan", scene.extras)
                DetailBlock("Kesinambungan", scene.continuityNote)
                DetailBlock(
                    "Dialog (${project.dialogueLanguage})",
                    "\"${scene.dialog}\"",
                    Amber500
                )
                DetailBlock("Prompt video AI", scene.videoPrompt, Zinc400, monospace = true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onCopyScene) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salin scene", color = Zinc400)
                    }
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(scene.videoPrompt))
                        }
                    ) {
                        Text("Salin prompt video", color = Zinc400)
                    }
                }
            }
        }
    }
}

@Composable
private fun SceneImageArea(
    sceneNumber: Int,
    state: MediaState,
    onGenerate: () -> Unit,
    onExport: () -> Unit
) {
    when (state) {
        is MediaState.Ready -> {
            AsyncImage(
                model = File(state.path),
                contentDescription = "Gambar scene $sceneNumber",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onExport) { Text("Unduh gambar", color = Amber500) }
                TextButton(onClick = onGenerate) { Text("Buat ulang", color = Zinc400) }
            }
        }
        is MediaState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Zinc800),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = Amber500)
                    Text("Membuat gambar...", color = Zinc400)
                }
            }
        }
        is MediaState.Failed -> {
            Text(state.message, color = Rose500, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onGenerate) { Text("Coba lagi") }
        }
        MediaState.Idle -> {
            OutlinedButton(
                onClick = onGenerate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat Gambar Scene")
            }
        }
    }
}

@Composable
private fun SceneVideoArea(
    state: MediaState,
    progress: Int,
    onGenerate: () -> Unit,
    onExport: () -> Unit
) {
    when (state) {
        is MediaState.Ready -> {
            AndroidView(
                factory = { context ->
                    VideoView(context).apply {
                        setMediaController(MediaController(context).also { controller ->
                            controller.setAnchorView(this)
                        })
                    }
                },
                update = { view ->
                    if (view.tag != state.path) {
                        view.tag = state.path
                        runCatching {
                            view.setVideoPath(state.path)
                            view.seekTo(1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Zinc950)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onExport) { Text("Unduh video", color = Amber500) }
                TextButton(onClick = onGenerate) { Text("Buat ulang", color = Zinc400) }
            }
        }
        is MediaState.Loading -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Amber500,
                    trackColor = Zinc800
                )
                Text(
                    text = "Membuat video di latar belakang... ${progress.coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
                Text(
                    text = "Anda boleh menutup aplikasi. Proses berlanjut lewat notifikasi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc700
                )
            }
        }
        is MediaState.Failed -> {
            Text(state.message, color = Rose500, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onGenerate) { Text("Coba lagi") }
        }
        MediaState.Idle -> {
            OutlinedButton(
                onClick = onGenerate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buat Video 10 Detik")
            }
        }
    }
}

@Composable
private fun DetailBlock(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = Zinc300,
    monospace: Boolean = false
) {
    if (value.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Zinc700
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
                fontWeight = if (monospace) FontWeight.Normal else FontWeight.Normal
            ),
            color = color
        )
    }
}
