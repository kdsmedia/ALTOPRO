package com.kdsmedia.cineprompt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kdsmedia.cineprompt.data.model.ProjectSummary
import com.kdsmedia.cineprompt.ui.components.ChipLabel
import com.kdsmedia.cineprompt.ui.components.EmptyState
import com.kdsmedia.cineprompt.ui.theme.Amber500
import com.kdsmedia.cineprompt.ui.theme.Zinc100
import com.kdsmedia.cineprompt.ui.theme.Zinc400
import com.kdsmedia.cineprompt.ui.theme.Zinc700
import com.kdsmedia.cineprompt.ui.theme.Zinc800
import com.kdsmedia.cineprompt.ui.theme.Zinc900
import com.kdsmedia.cineprompt.ui.theme.Zinc950
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(state: UiState, viewModel: CinePromptViewModel) {
    var pendingDelete by remember { mutableStateOf<ProjectSummary?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Zinc950),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Proyek",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Zinc100
                )
                Text(
                    text = "Semua naskah tersimpan di perangkat ini. " +
                        "Pembuatan gambar dan video tetap membutuhkan internet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zinc400
                )
            }
        }

        if (state.projects.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Belum ada proyek",
                    body = "Selesaikan satu generasi di Studio, lalu proyek akan muncul di sini."
                )
            }
        } else {
            item {
                Text(
                    text = "${state.projects.size} proyek tersimpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
            items(state.projects, key = { it.id }) { project ->
                ProjectRow(
                    project = project,
                    onOpen = { viewModel.loadProject(project.id) },
                    onDelete = { pendingDelete = project }
                )
            }
        }

        item { Spacer(Modifier.width(24.dp)) }
    }

    pendingDelete?.let { project ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus proyek?") },
            text = {
                Text(
                    "\"${project.title}\" beserta gambar dan videonya akan dihapus dari perangkat."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteProject(project.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ProjectRow(
    project: ProjectSummary,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val date = remember(project.updatedAt) {
        SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID"))
            .format(Date(project.updatedAt))
    }
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Zinc900),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Zinc800, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$date · ${project.dialogueLanguage}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Zinc400
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus proyek",
                        tint = Zinc400
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipLabel("${project.durationMinutes} MENIT")
                ChipLabel("${project.episodeCount} EP", color = Zinc400)
                ChipLabel("${project.sceneCount} SCENE", color = Zinc400)
            }
            Text(
                text = project.genre,
                style = MaterialTheme.typography.bodyMedium,
                color = Amber500
            )
            Text(
                text = "Ketuk untuk membuka naskah",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc700
            )
        }
    }
}
