package com.example.downloads

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.widget.Toast
import com.example.database.BrowserRepository
import com.example.database.DownloadEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Real Android DownloadManager wrapper supporting enqueue, progress sync,
 * cancel, open, share, and file deletion.
 */
class DownloadServiceManager(
    private val context: Context,
    private val repository: BrowserRepository
) {
    private val systemManager: DownloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    suspend fun enqueueDownload(
        url: String,
        contentDisposition: String = "",
        mimeType: String = "application/octet-stream",
        userAgent: String = ""
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                .ifBlank { "download_${System.currentTimeMillis()}" }
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(guessedName)
                setDescription("Downloading via Shubham Browser")
                if (mimeType.isNotBlank()) setMimeType(mimeType)
                if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "ShubhamBrowser/$guessedName"
                )
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            val dmId = systemManager.enqueue(request)
            repository.insertDownload(
                DownloadEntity(
                    downloadManagerId = dmId,
                    url = url,
                    filename = guessedName,
                    mimeType = mimeType.ifBlank { "application/octet-stream" },
                    status = "PENDING"
                )
            )
            dmId
        }
    }

    suspend fun syncActiveDownloads() = withContext(Dispatchers.IO) {
        val active = repository.getActiveDownloads()
        for (item in active) {
            if (item.downloadManagerId <= 0L) continue
            try {
                val query = DownloadManager.Query().setFilterById(item.downloadManagerId)
                systemManager.query(query)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                        val rawStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                        val status = when (rawStatus) {
                            DownloadManager.STATUS_PENDING -> "PENDING"
                            DownloadManager.STATUS_RUNNING -> "RUNNING"
                            DownloadManager.STATUS_PAUSED -> "PAUSED"
                            DownloadManager.STATUS_SUCCESSFUL -> "SUCCESS"
                            DownloadManager.STATUS_FAILED -> "FAILED"
                            else -> item.status
                        }
                        val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx) else item.downloadedBytes
                        val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else item.totalBytes
                        val localUri = if (uriIdx >= 0) cursor.getString(uriIdx) else item.localUri
                        repository.updateDownload(
                            item.copy(
                                status = status,
                                downloadedBytes = downloaded.coerceAtLeast(0L),
                                totalBytes = total,
                                localUri = localUri
                            )
                        )
                    } else {
                        repository.updateDownload(item.copy(status = "CANCELLED"))
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun cancelDownload(item: DownloadEntity) = withContext(Dispatchers.IO) {
        if (item.downloadManagerId > 0L) {
            try {
                systemManager.remove(item.downloadManagerId)
            } catch (_: Exception) {
            }
        }
        repository.updateDownload(item.copy(status = "CANCELLED"))
    }

    suspend fun deleteDownload(item: DownloadEntity) = withContext(Dispatchers.IO) {
        if (item.downloadManagerId > 0L) {
            try {
                systemManager.remove(item.downloadManagerId)
            } catch (_: Exception) {
            }
        }
        repository.deleteDownload(item.id)
    }

    fun openDownload(item: DownloadEntity) {
        val uriStr = item.localUri
        if (uriStr.isNullOrBlank()) {
            Toast.makeText(context, "File is not available yet", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val dmUri = if (item.downloadManagerId > 0L) {
                systemManager.getUriForDownloadedFile(item.downloadManagerId)
            } else null
            val targetUri = dmUri ?: Uri.parse(uriStr)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareDownload(item: DownloadEntity) {
        try {
            val dmUri = if (item.downloadManagerId > 0L) {
                systemManager.getUriForDownloadedFile(item.downloadManagerId)
            } else null
            val intent = Intent(Intent.ACTION_SEND).apply {
                if (dmUri != null) {
                    type = item.mimeType.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, dmUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, item.url)
                }
            }
            val chooser = Intent.createChooser(intent, "Share ${item.filename}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share file", Toast.LENGTH_SHORT).show()
        }
    }
}
