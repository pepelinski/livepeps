package com.example.epeps_live.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.epeps_live.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** What a restore found. */
sealed interface RestoreCheck {
    data object Ok : RestoreCheck
    data class Rejected(val reason: String) : RestoreCheck
}

/**
 * Backup and restore of everything the app stores: the whole database is one file, so a backup is a copy of it that
 * the owner saves somewhere through the phone's file picker (no permission, no network). A restore replaces the
 * database with such a copy and restarts the app. Before replacing anything the current database is kept once as
 * `before-restore.db` in the app's private folder.
 */
object BackupManager {
    private val CURRENT_VERSION = AppDatabase.VERSION

    fun suggestedName(today: java.time.LocalDate): String = "epeps-live-backup-$today.db"

    private fun databaseFile(context: Context): File = context.getDatabasePath(AppDatabase.FILE_NAME)

    /** Writes a consistent copy of the database to [target]. */
    suspend fun export(context: Context, target: Uri) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        // Fold the write-ahead log into the main file so the copy is complete.
        AppDatabase.get(app).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val output = app.contentResolver.openOutputStream(target, "wt") ?: error("Cannot write to the chosen place")
        output.use { out -> databaseFile(app).inputStream().use { it.copyTo(out) } }
    }

    /** Copies the chosen file aside and checks that it is a database of this app and not newer than this build. */
    suspend fun check(context: Context, source: Uri): Pair<RestoreCheck, File?> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val temp = File(app.cacheDir, "restore-candidate.db")
        try {
            val input = app.contentResolver.openInputStream(source) ?: return@withContext RestoreCheck.Rejected("Cannot read that file") to null
            input.use { inp -> temp.outputStream().use { inp.copyTo(it) } }
            val header = temp.inputStream().use { s -> ByteArray(16).also { s.read(it) } }
            if (String(header, Charsets.US_ASCII).trimEnd('\u0000') != "SQLite format 3") {
                return@withContext RestoreCheck.Rejected("That is not a database file") to null
            }
            val problem = SQLiteDatabase.openDatabase(temp.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val hasHabits = db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'habits'", null).use { it.moveToFirst() }
                when {
                    !hasHabits -> "That file is not a backup of this app"
                    db.version > CURRENT_VERSION -> "That backup was made by a newer version of the app"
                    db.version < 1 -> "That backup is empty"
                    else -> null
                }
            }
            if (problem != null) {
                temp.delete()
                RestoreCheck.Rejected(problem) to null
            } else {
                RestoreCheck.Ok to temp
            }
        } catch (e: Exception) {
            temp.delete()
            RestoreCheck.Rejected("That file could not be read as a backup") to null
        }
    }

    /**
     * Replaces the database with the checked [candidate] and restarts the app (an older backup is upgraded by the
     * normal migrations when the app opens it).
     */
    suspend fun restore(context: Context, candidate: File) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val db = databaseFile(app)
        AppDatabase.close()
        if (db.exists()) db.copyTo(File(app.filesDir, "before-restore.db"), overwrite = true)
        File(db.path + "-wal").delete()
        File(db.path + "-shm").delete()
        candidate.copyTo(db, overwrite = true)
        candidate.delete()
        val launch = app.packageManager.getLaunchIntentForPackage(app.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        app.startActivity(launch)
        Runtime.getRuntime().exit(0)
    }
}

