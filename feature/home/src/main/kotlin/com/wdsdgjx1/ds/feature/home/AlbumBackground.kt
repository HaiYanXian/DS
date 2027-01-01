package com.wdsdgjx1.ds.feature.home

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 随机相册图：从 MediaStore 取本机最近 [MAX_CANDIDATES] 张图片，随机挑一张返回 content:// URI。
 * 需要图片权限（imagePermissionGranted）；无权限、查询失败或相册为空时返回 null，由调用方回退到普通背景。
 */
object AlbumBackground {

    const val MAX_CANDIDATES = 400

    /** 纯函数：从 [count] 张里挑下标，[seed] 为负也能落地到合法范围。 */
    fun pickIndex(count: Int, seed: Int): Int {
        if (count <= 0) return -1
        return (seed and Int.MAX_VALUE) % count
    }

    suspend fun pickRandom(context: Context, seed: Int): String? = withContext(Dispatchers.IO) {
        if (!imagePermissionGranted(context)) return@withContext null
        val ids = runCatching { queryRecentImageIds(context) }.getOrNull() ?: return@withContext null
        val index = pickIndex(ids.size, seed)
        if (index < 0) return@withContext null
        ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ids[index]).toString()
    }

    private fun queryRecentImageIds(context: Context): List<Long> {
        val ids = ArrayList<Long>()
        val projection = arrayOf(MediaStore.Images.Media._ID)
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            MediaStore.Images.Media.DATE_MODIFIED + " DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext() && ids.size < MAX_CANDIDATES) {
                ids.add(cursor.getLong(idCol))
            }
        }
        return ids
    }
}
