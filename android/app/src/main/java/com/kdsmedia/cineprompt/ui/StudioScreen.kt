package com.kdsmedia.cineprompt.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import coil.compose.AsyncImage
import com.kdsmedia.cineprompt.data.model.CastPhoto
import com.kdsmedia.cineprompt.data.model.StudioForm
import com.kdsmedia.cineprompt.domain.BlueprintCalculator
import com.kdsmedia.cineprompt.domain.Catalogs
import com.kdsmedia.cineprompt.domain.StyleCatalog
import com.kdsmedia.cineprompt.ui.components.ChipLabel
import com.kdsmedia.cineprompt.ui.components.DropdownField
import com.kdsmedia.cineprompt.ui.components.SectionCard
import com.kdsmedia.cineprompt.ui.components.fieldColors
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Emerald400
import com.kdsmedia.cineprompt.ui.theme.Rose500
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc700
import com.kdsmedia.cineprompt.ui.theme.Zinc800
import com.kdsmedia.cineprompt.ui.theme.Zinc900
import com.kdsmedia.cineprompt.ui.theme.Zinc950

@Composable
fun StudioScreen(state: UiState, viewModel: CinePromptViewModel) {
    val form = state.form
    val style = StyleCatalog.get(form.characterStyle)
    val blueprint = BlueprintCalculator.forDuration(form.durationMinutes)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris -> uris.forEach(viewModel::addCastPhoto) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Zinc950),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Zinc100
                )
                Text(
                    text = "Ubah satu ide cerita menjadi naskah lengkap, scene 10 detik, " +
                        "gambar sinematik, dan video AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipLabel(
                        if (state.online) "ONLINE" else "OFFLINE",
                        color = if (state.online) Emerald400 else Rose500
                    )
                    ChipLabel("WAJIB ONLINE")
                    ChipLabel("BYO API KEY", color = Zinc400)
                }
            }
        }

        item {
            SectionCard(
                title = "Ide cerita",
                subtitle = "Tulis premis, konflik, dan suasana yang Anda inginkan."
            ) {
                OutlinedTextField(
                    value = form.story,
                    onValueChange = { value ->
                        viewModel.updateForm { it.copy(story = value) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = {
                        Text(
                            "Contoh: Seorang pembuat roti di Yogyakarta menemukan surat lama " +
                                "yang mengubah cara pandangnya terhadap keluarganya.",
                            color = Zinc400
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = fieldColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    )
                )
                Text(
                    text = "${form.story.length} karakter",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }

        item {
            SectionCard(title = "Format produksi") {
                DropdownField(
                    label = "Durasi total",
                    selected = Catalogs.durations.firstOrNull { it.minutes == form.durationMinutes }
                        ?: Catalogs.durations[2],
                    options = Catalogs.durations,
                    optionLabel = { it.label },
                    onSelect = { option ->
                        viewModel.updateForm { it.copy(durationMinutes = option.minutes) }
                    }
                )
                Text(
                    text = "Rasio layar",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Catalogs.aspectRatios.forEach { ratio ->
                        FilterChip(
                            selected = form.aspectRatio == ratio,
                            onClick = { viewModel.updateForm { it.copy(aspectRatio = ratio) } },
                            label = { Text(ratio) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = Zinc950,
                                containerColor = Zinc800,
                                labelColor = Zinc100
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = form.aspectRatio == ratio,
                                borderColor = Zinc700,
                                selectedBorderColor = Amber500
                            )
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Dunia cerita") {
                DropdownField(
                    label = "Negara & budaya latar",
                    selected = form.country,
                    options = Catalogs.countries,
                    optionLabel = { it },
                    onSelect = { value -> viewModel.updateForm { it.copy(country = value) } }
                )
                DropdownField(
                    label = "Bahasa dialog",
                    selected = form.dialogueLanguage,
                    options = Catalogs.dialogueLanguages + StudioForm.CUSTOM_LANGUAGE,
                    optionLabel = { if (it == StudioForm.CUSTOM_LANGUAGE) "Lainnya..." else it },
                    onSelect = { value ->
                        viewModel.updateForm { it.copy(dialogueLanguage = value) }
                    }
                )
                if (form.dialogueLanguage == StudioForm.CUSTOM_LANGUAGE) {
                    OutlinedTextField(
                        value = form.customLanguage,
                        onValueChange = { value ->
                            viewModel.updateForm { it.copy(customLanguage = value) }
                        },
                        label = { Text("Bahasa kustom") },
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                DropdownField(
                    label = "Genre",
                    selected = form.genre,
                    options = Catalogs.genres,
                    optionLabel = { it },
                    onSelect = { value -> viewModel.updateForm { it.copy(genre = value) } }
                )
            }
        }

        item {
            SectionCard(
                title = "Gaya visual",
                subtitle = style.description
            ) {
                DropdownField(
                    label = "Style karakter & visual",
                    selected = style,
                    options = StyleCatalog.styles,
                    optionLabel = { it.name },
                    onSelect = { viewModel.selectStyle(it.name) }
                )
                val cinematographyOptions = style.cinematography
                DropdownField(
                    label = "Sinematografi",
                    selected = form.visualStyle.ifBlank { cinematographyOptions.firstOrNull().orEmpty() },
                    options = cinematographyOptions,
                    optionLabel = { it },
                    onSelect = { value -> viewModel.updateForm { it.copy(visualStyle = value) } }
                )
            }
        }

        item {
            SectionCard(
                title = "Foto pemeran (opsional)",
                subtitle = "Membantu AI menjaga wajah dan kostum tetap sama di setiap scene."
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah foto pemeran (maks. 6)")
                }
                if (state.castPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(state.castPhotos) { index, photo ->
                            CastPhotoCard(
                                photo = photo,
                                onRename = { viewModel.renameCastPhoto(index, it) },
                                onRemove = { viewModel.removeCastPhoto(index) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Ringkasan produksi") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChipLabel("${blueprint.totalScenes} SCENE")
                    ChipLabel("${blueprint.episodesCount} EPISODE", color = Zinc400)
                    ChipLabel("10 DETIK/SCENE", color = Zinc400)
                }
                Text(
                    text = "${blueprint.episodesCount} episode × ${blueprint.episodeDurationMinutes} menit, " +
                        "${blueprint.scenesPerEpisode} scene per episode. " +
                        "Total durasi ${blueprint.totalMinutes} menit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
                if (!state.settings.canGenerateText) {
                    Text(
                        text = "API key belum diisi. Buka Pengaturan untuk memasukkan API key Gemini atau Grok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Rose500
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = viewModel::generate,
                    enabled = !state.generation.running && state.online,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Amber500,
                        contentColor = Zinc950,
                        disabledContainerColor = Zinc800,
                        disabledContentColor = Zinc400
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.generation.running) "Memproses..." else "Buat Naskah & Scene",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!state.online) {
                    Text(
                        text = "Anda sedang offline. Sambungkan internet untuk membuat naskah, gambar, atau video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Rose500
                    )
                }
                if (!state.settings.canGenerateText) {
                    TextButton(
                        onClick = { viewModel.openScreen(Screen.SETTINGS) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Buka Pengaturan API Key", color = Amber500)
                    }
                }
                Text(
                    text = "Setiap generasi memanggil API AI berbayar sesuai kuota akun Anda. " +
                        "Gambar dan video dibuat terpisah agar Anda bisa mengontrol biaya.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun CastPhotoCard(
    photo: CastPhoto,
    onRename: (String) -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier.width(140.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box {
            AsyncImage(
                model = photo.previewUri,
                contentDescription = photo.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Zinc700, RoundedCornerShape(14.dp))
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Hapus foto",
                    tint = Zinc100,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        OutlinedTextField(
            value = photo.name,
            onValueChange = onRename,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
