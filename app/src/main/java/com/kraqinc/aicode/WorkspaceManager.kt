package com.kraqinc.aicode

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

class WorkspaceStore(context: Context) {
    private val prefs = context.getSharedPreferences("workspace_store", Context.MODE_PRIVATE)

    fun getWorkspaceUri(): String? = prefs.getString(KEY_WORKSPACE, null)

    fun persistWorkspace(uri: Uri) {
        prefs.edit().putString(KEY_WORKSPACE, uri.toString()).apply()
    }

    companion object {
        private const val KEY_WORKSPACE = "workspace_uri"
    }
}

object WorkspaceWriter {
    fun writeProject(
        context: Context,
        workspaceUri: Uri,
        projectName: String,
        files: Map<String, String>
    ): DocumentFile {
        val root = DocumentFile.fromTreeUri(context, workspaceUri)
            ?: throw IllegalStateException("Workspace access lost. Re-select the folder.")

        val projectDir = root.findFile(projectName) ?: root.createDirectory(projectName)
        ?: throw IllegalStateException("Unable to create project folder")

        files.forEach { (path, content) ->
            writeTextFile(context, projectDir, path, content)
        }

        return projectDir
    }

    private fun writeTextFile(
        context: Context,
        parent: DocumentFile,
        relativePath: String,
        content: String
    ) {
        val segments = relativePath.split('/').filter { it.isNotBlank() }
        var current = parent

        segments.dropLast(1).forEach { segment ->
            current = current.findFile(segment) ?: current.createDirectory(segment)
            ?: throw IllegalStateException("Unable to create directory: $segment")
        }

        val fileName = segments.last()
        val mimeType = mimeTypeFor(fileName)
        val existing = current.findFile(fileName)
        if (existing != null && existing.canWrite()) {
            existing.delete()
        }

        val created = current.createFile(mimeType, fileName)
            ?: throw IllegalStateException("Unable to create file: $fileName")

        context.contentResolver.openOutputStream(created.uri, "wt").use { stream ->
            if (stream == null) {
                throw IllegalStateException("Unable to open output stream for $fileName")
            }
            stream.write(content.toByteArray())
            stream.flush()
        }
    }

    private fun mimeTypeFor(fileName: String): String = when {
        fileName.endsWith(".html") -> "text/html"
        fileName.endsWith(".css") -> "text/css"
        fileName.endsWith(".js") -> "application/javascript"
        fileName.endsWith(".json") -> "application/json"
        fileName.endsWith(".kt") -> "text/plain"
        fileName.endsWith(".md") -> "text/markdown"
        else -> "text/plain"
    }
}
