package com.salahview.tv.data

import android.content.Context
import com.salahview.core.content.ContentPack

/** Bundled, offline Islamic content (verified sources, see tools/build_content_pack.py). */
class ContentRepository(private val context: Context) {
    val pack: ContentPack by lazy {
        try {
            context.assets.open("content/content_pack.json").bufferedReader(Charsets.UTF_8).use { ContentPack.parse(it.readText()) }
        } catch (_: Exception) {
            ContentPack()
        }
    }
}
