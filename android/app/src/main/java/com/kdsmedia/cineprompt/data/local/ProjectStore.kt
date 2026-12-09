package com.kdsmedia.cineprompt.data.local

import android.content.Context
import com.kdsmedia.cineprompt.data.model.Project
import com.kdsmedia.cineprompt.data.model.ProjectSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class ProjectStore(context: Context) {

    private val directory = File(context.filesDir, "projects").apply { mkdirs() }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    suspend fun list(): List<ProjectSummary> = withContext(Dispatchers.IO) {
        directory.listFiles { file -> file.isFile && file.extension == "json" }
            ?.mapNotNull { file ->
                runCatching {
                    json.decodeFromString(Project.serializer(), file.readText()).summary()
                }.getOrNull()
            }
            ?.sortedByDescending { it.updatedAt }
            ?: emptyList()
    }

    suspend fun load(id: String): Project? = withContext(Dispatchers.IO) {
        if (!isValidId(id)) return@withContext null
        val file = fileFor(id)
        if (!file.exists()) return@withContext null
        runCatching { json.decodeFromString(Project.serializer(), file.readText()) }.getOrNull()
    }

    suspend fun save(project: Project) = withContext(Dispatchers.IO) {
        require(isValidId(project.id)) { "ID proyek tidak valid." }
        val target = fileFor(project.id)
        val temp = File(directory, "${project.id}.tmp")
        temp.writeText(json.encodeToString(Project.serializer(), project))
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        if (isValidId(id)) fileFor(id).delete()
    }

    fun newId(): String = "proj_" + System.currentTimeMillis()

    private fun fileFor(id: String) = File(directory, "$id.json")

    private fun isValidId(id: String): Boolean = id.matches(Regex("[A-Za-z0-9_-]{1,80}"))
}
