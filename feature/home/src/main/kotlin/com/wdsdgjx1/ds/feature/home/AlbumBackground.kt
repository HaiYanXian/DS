package com.wdsdgjx1.ds.feature.home

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 随机照片背景：
 * ① 用户在自定义页选了「自定义随机照片」时，从这份列表里随机抽一张（Photo Picker 授权的 URI，不需图片权限）；
 * ② 没自定义时，从 MediaStore 最近 [MAX_CANDIDATES] 张图片里随机抽一张（需图片权限）。
 * 都取不到返回 null，由调用方回退到已选背景图 / 纯色 / 主题背景。
 */
object AlbumBackground {

    const val MAX_CANDIDATES = 400
    const val MAX_CUSTOM_PHOTOS = 30

    /** 纯函数：从 [count] 项里挑下标，[seed] 为负也能落地到合法范围；count<=0 返回 -1。 */
    fun pickIndex(count: Int, seed: Int): Int {
        if (count <= 0) return -1
        return (seed and Int.MAX_VALUE) % count
    }

    /** 把自定义随机照片列表编码成偏好字符串（每行一个 URI）；空列表写成空串。 */
    fun joinPhotoUris(uris: List<String>): String =
        uris.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_CUSTOM_PHOTOS).joinToString("\n")

    /** 解析偏好字符串；空串 -> 空列表，自动去空行与重复。 */
    fun parsePhotoUris(text: String): List<String> =
        text.split('\n', '\r').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    /** 纯函数：从自定义列表里抽一张；列表为空返回 null。 */
    fun pickFromList(uris: List<String>, seed: Int): String? = uris.getOrNull(pickIndex(uris.size, seed))

    suspend fun pickRandom(
        context: Context,
        seed: Int,
        customUris: List<String> = emptyList(),
    ): String? {
        pickFromList(customUris, seed)?.let { return it }
        if (!imagePermissionGranted(context)) return null
        return withContext(Dispatchers.IO) {
            val ids = runCatching { queryRecentImageIds(context) }.getOrNull() ?: return@withContext null
            val index = pickIndex(ids.size, seed)
            if (index < 0) return@withContext null
            ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ids[index]).toString()
        }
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
