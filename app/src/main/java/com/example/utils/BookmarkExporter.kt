package com.example.utils

import com.example.database.BookmarkEntity
import org.json.JSONArray
import org.json.JSONObject

object BookmarkExporter {
    fun toJson(bookmarks: List<BookmarkEntity>): String {
        val array = JSONArray()
        bookmarks.forEach { b ->
            val obj = JSONObject()
                .put("title", b.title)
                .put("url", b.url)
                .put("folder", b.folder)
                .put("createdAt", b.createdAt)
            array.put(obj)
        }
        return JSONObject().put("bookmarks", array).toString(2)
    }

    fun fromJson(json: String): List<BookmarkEntity> {
        return try {
            val root = JSONObject(json)
            val arr = root.optJSONArray("bookmarks") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (url.isNotEmpty()) {
                        add(
                            BookmarkEntity(
                                title = obj.optString("title", url),
                                url = url,
                                folder = obj.optString("folder", "Imported"),
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
