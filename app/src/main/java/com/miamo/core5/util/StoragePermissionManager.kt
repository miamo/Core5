package com.miamo.core5.util

import android.content.Context
import java.io.File

/**
 * Play-Store-compliant Scoped Storage helper.
 *
 * Core5 uses app-specific storage, MediaStore (Downloads), Storage Access Framework (SAF),
 * and the Android Photo Picker — none of which require legacy storage permissions.
 */
object StoragePermissionManager {

    /**
     * Returns the app-specific directory for local backups (no permissions required).
     */
    fun getAppBackupDirectory(context: Context): File {
        val externalDir = context.getExternalFilesDir("backups")
        return externalDir ?: File(context.filesDir, "Core5Backups")
    }
}
