package com.example.database

import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val db: ShubhamBrowserDatabase) {
    // Bookmarks
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()

    fun searchBookmarks(query: String): Flow<List<BookmarkEntity>> =
        if (query.isBlank()) bookmarks else db.bookmarkDao().search(query)

    suspend fun getBookmarksOnce(): List<BookmarkEntity> = db.bookmarkDao().getAllOnce()

    suspend fun isBookmarked(url: String): Boolean = db.bookmarkDao().findByUrl(url) != null

    suspend fun toggleBookmark(title: String, url: String, folder: String = "General"): Boolean {
        val existing = db.bookmarkDao().findByUrl(url)
        return if (existing != null) {
            db.bookmarkDao().delete(existing)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(title = title.ifBlank { url }, url = url, folder = folder)
            )
            true
        }
    }

    suspend fun addBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().insert(bookmark)
    suspend fun addBookmarks(list: List<BookmarkEntity>) = db.bookmarkDao().insertAll(list)
    suspend fun updateBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().update(bookmark)
    suspend fun deleteBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().delete(bookmark)

    suspend fun seedDefaultBookmarksIfEmpty() {
        if (db.bookmarkDao().count() == 0) {
            val defaults = listOf(
                BookmarkEntity(title = "Wikipedia", url = "https://www.wikipedia.org", folder = "Knowledge"),
                BookmarkEntity(title = "TED Talks", url = "https://www.ted.com/talks", folder = "Video"),
                BookmarkEntity(title = "BBC Learning English", url = "https://www.bbc.co.uk/learningenglish", folder = "Learning"),
                BookmarkEntity(title = "MDN Web Docs", url = "https://developer.mozilla.org", folder = "Developer"),
                BookmarkEntity(title = "GitHub", url = "https://github.com", folder = "Developer"),
                BookmarkEntity(title = "YouTube", url = "https://m.youtube.com", folder = "Video")
            )
            db.bookmarkDao().insertAll(defaults)
        }
    }

    // History
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val recentHistory: Flow<List<HistoryEntity>> = db.historyDao().observeRecent()

    fun searchHistory(query: String): Flow<List<HistoryEntity>> =
        if (query.isBlank()) history else db.historyDao().search(query)

    suspend fun recordHistory(title: String, url: String, domain: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { domain.ifBlank { url } },
                url = url,
                domain = domain
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)
    suspend fun clearHistory() = db.historyDao().clearAll()

    // Downloads
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val recentDownloads: Flow<List<DownloadEntity>> = db.downloadDao().observeRecent()
    suspend fun getActiveDownloads(): List<DownloadEntity> = db.downloadDao().getActiveDownloads()
    suspend fun insertDownload(download: DownloadEntity): Long = db.downloadDao().insert(download)
    suspend fun updateDownload(download: DownloadEntity) = db.downloadDao().update(download)
    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)
    suspend fun clearDownloads() = db.downloadDao().clearAll()

    // Tabs
    suspend fun loadSavedTabs(): List<TabEntity> = db.tabDao().getAllOnce()
    suspend fun persistTabs(tabs: List<TabEntity>) {
        db.tabDao().clearAll()
        if (tabs.isNotEmpty()) db.tabDao().upsertAll(tabs)
    }

    // Subtitle Logs
    val subtitleLogs: Flow<List<SubtitleLogEntity>> = db.subtitleLogDao().observeAll()
    suspend fun addSubtitleLog(log: SubtitleLogEntity) = db.subtitleLogDao().insert(log)
    suspend fun clearSubtitleLogs() = db.subtitleLogDao().clearAll()

    // Site Permissions
    val sitePermissions: Flow<List<SitePermissionEntity>> = db.sitePermissionDao().observeAll()
    suspend fun getSitePermission(origin: String): SitePermissionEntity? =
        db.sitePermissionDao().getForOrigin(origin)
    suspend fun upsertSitePermission(permission: SitePermissionEntity) =
        db.sitePermissionDao().upsert(permission)
    suspend fun deleteSitePermission(origin: String) = db.sitePermissionDao().delete(origin)
    suspend fun clearSitePermissions() = db.sitePermissionDao().clearAll()
}
