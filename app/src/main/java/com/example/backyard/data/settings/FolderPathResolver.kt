package com.example.backyard.data.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FolderPathResolver @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val appContext = context.applicationContext

    fun resolve(uri: Uri): String? {
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: return null
        val separator = treeId.indexOf(':')
        if (separator < 0) return null
        val volume = treeId.substring(0, separator)
        val relativePath = treeId.substring(separator + 1).trim('/')
        val basePath = if (volume.equals(PRIMARY_VOLUME, ignoreCase = true)) {
            Environment.getExternalStorageDirectory().absolutePath
        } else {
            resolveVolumePath(volume) ?: return null
        }
        return if (relativePath.isEmpty()) basePath else "$basePath/$relativePath"
    }

    fun takeReadPermission(uri: Uri) {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
        }
    }

    private fun resolveVolumePath(volumeId: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val storageManager = appContext.getSystemService(StorageManager::class.java) ?: return null
        return storageManager.storageVolumes
            .firstOrNull { volume -> volume.uuid.equals(volumeId, ignoreCase = true) }
            ?.directory
            ?.absolutePath
    }

    private companion object {
        const val PRIMARY_VOLUME = "primary"
    }
}
