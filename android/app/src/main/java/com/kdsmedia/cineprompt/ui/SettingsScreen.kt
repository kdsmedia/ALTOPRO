package com.kdsmedia.cineprompt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kdsmedia.cineprompt.data.model.AiProvider
import com.kdsmedia.cineprompt.ui.components.ChipLabel
import com.kdsmedia.cineprompt.ui.components.DropdownField
import com.kdsmedia.cineprompt.ui.components.ApiKeyPurchaseSection
import com.kdsmedia.cineprompt.ui.components.SectionCard
import com.kdsmedia.cineprompt.ui.components.fieldColors
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Emerald400
import com.kdsmedia.cineprompt.ui.theme.Rose500
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc700
import com.kdsmedia.cineprompt.ui.theme.Zinc800
import com.kdsmedia.cineprompt.ui.theme.Zinc950

@Composable
fun SettingsScreen(state: UiState, viewModel: CinePromptViewModel) {
    var geminiKey by rememberSaveable(state.settings.geminiKey) {
        mutableStateOf(state.settings.geminiKey)
    }
    var grokKey by rememberSaveable(state.settings.grokKey) {
        mutableStateOf(state.settings.grokKey)
    }
    var provider by rememberSaveable(state.settings.provider) {
        mutableStateOf(state.settings.provider)
    }
    var grokModel by rememberSaveable(state.settings.grokModel) {
        mutableStateOf(state.settings.grokModel)
    }
    var videoModel by rememberSaveable(state.settings.videoModel) {
        mutableStateOf(state.settings.videoModel)
    }
    var showGemini by rememberSaveable { mutableStateOf(false) }
    var showGrok by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Zinc950),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Zinc100
                )
                Text(
                    text = "Masukkan API key Anda sendiri. Aplikasi ini wajib online untuk " +
                        "menghasilkan naskah, gambar, dan video.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
            }
        }

        item {
            SectionCard(
                title = "API Key",
                subtitle = "Key disimpan terenkripsi di perangkat, bukan di server kami."
            ) {
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API Key") },
                    singleLine = true,
                    colors = fieldColors(),
                    visualTransformation = if (showGemini) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showGemini = !showGemini }) {
                            Icon(
                                imageVector = if (showGemini) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = "Tampilkan key",
                                tint = Zinc400
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grokKey,
                    onValueChange = { grokKey = it },
                    label = { Text("Grok (xAI) API Key") },
                    singleLine = true,
                    colors = fieldColors(),
                    visualTransformation = if (showGrok) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showGrok = !showGrok }) {
                            Icon(
                                imageVector = if (showGrok) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = "Tampilkan key",
                                tint = Zinc400
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Dapatkan key Gemini di aistudio.google.com, dan key Grok di console.x.ai.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
        }

        item {
            SectionCard(
                title = "Daftar Harga Paket API Key",
                subtitle = "Pilih paket 7, 15, atau 30 hari. Transaksi dilakukan di luar aplikasi melalui WhatsApp ALTO."
            ) {
                ApiKeyPurchaseSection(showTitle = false)
            }
        }

        item {
            SectionCard(
                title = "Provider AI",
                subtitle = "Otomatis memakai Gemini bila key Gemini tersedia; jika tidak, Grok."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { option ->
                        val label = when (option) {
                            AiProvider.AUTO -> "Otomatis"
                            AiProvider.GEMINI -> "Gemini"
                            AiProvider.GROK -> "Grok"
                        }
                        FilterChip(
                            selected = provider == option,
                            onClick = { provider = option },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = Zinc950,
                                containerColor = Zinc800,
                                labelColor = Zinc100
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = provider == option,
                                borderColor = Zinc700,
                                selectedBorderColor = Amber500
                            )
                        )
                    }
                }
                DropdownField(
                    label = "Model teks Grok",
                    selected = grokModel,
                    options = GROK_MODELS,
                    optionLabel = { it },
                    onSelect = { grokModel = it }
                )
                DropdownField(
                    label = "Model video Gemini Omni",
                    selected = videoModel,
                    options = VIDEO_MODELS,
                    optionLabel = { it },
                    onSelect = { videoModel = it }
                )
            }
        }

        item {
            SectionCard(title = "Uji koneksi") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveSettings(
                                geminiKey = geminiKey,
                                grokKey = grokKey,
                                provider = provider,
                                grokModel = grokModel,
                                videoModel = videoModel
                            )
                        },
                        enabled = !state.settingsBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber500,
                            contentColor = Zinc950
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Simpan")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.saveAndTest(
                                geminiKey = geminiKey,
                                grokKey = grokKey,
                                provider = provider,
                                grokModel = grokModel,
                                videoModel = videoModel
                            )
                        },
                        enabled = !state.settingsBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (state.settingsBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Amber500
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Simpan & Tes")
                    }
                }
                state.testResult?.let { result ->
                    val success = result.lines().all { it.startsWith("Terhubung") }
                    Text(
                        text = result,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (success) Emerald400 else Rose500
                    )
                }
                Text(
                    text = "Tes koneksi memeriksa daftar model. Tidak memakai kuota generasi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
        }

        item {
            SectionCard(title = "Status aplikasi") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipLabel(if (state.settings.hasGemini) "GEMINI SIAP" else "GEMINI BELUM", color = if (state.settings.hasGemini) Emerald400 else Zinc400)
                    ChipLabel(if (state.settings.hasGrok) "GROK SIAP" else "GROK BELUM", color = if (state.settings.hasGrok) Emerald400 else Zinc400)
                    ChipLabel(if (state.settings.canGenerateVideo) "VIDEO SIAP" else "VIDEO BELUM", color = if (state.settings.canGenerateVideo) Emerald400 else Zinc400)
                }
                Text(
                    text = "Video 10 detik selalu memakai Gemini Omni, sehingga membutuhkan API key Gemini. " +
                        "Naskah dan gambar bisa memakai Gemini atau Grok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
                Text(
                    text = "Aplikasi wajib online. Naskah dan media disimpan lokal di perangkat; " +
                        "tidak ada sinkronisasi cloud pada versi ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
                Text(
                    text = "CinePrompt AI 0.1.0 · com.kdsmedia.cineprompt",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc700
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private val GROK_MODELS = listOf("grok-4-7", "grok-4-6", "grok-4-5", "grok-4-3")
private val VIDEO_MODELS = listOf("gemini-omni-1.1-flash", "gemini-omni-1.1-eap")
