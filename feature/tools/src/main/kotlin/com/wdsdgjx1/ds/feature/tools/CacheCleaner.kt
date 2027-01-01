package com.wdsdgjx1.ds.feature.tools

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** 应用缓存数据清理项与实时大小。 */
data class CacheCategory(
    val id: String,
    val label: String,
    val sizeBytes: Long,
    val detail: String,
)

/**
 * 只清理应用内部缓存：崩溃记录、Coil 图片缓存目录、WebView cache、WebView storage（保护游戏存档）、应用专属临时下载。
 * 严禁触碰：系统 Download 用户文件、Room(databases)、DataStore(files/datastore)、shared_prefs、最高分/Token/自定义背景/游戏存档。
 */
object CacheCleaner {
    const val ID_CRASH = "crash"
    const val ID_IMAGE = "image"
    const val ID_WEB_STORAGE = "web_storage"
    const val ID_WEB_CACHE = "web_cache"
    const val ID_DOWNLOADS = "downloads"
    private const val PROTECT_MARKER = "ds_game_save"

    private fun crashDirs(ctx: Context) = listOf(File(ctx.filesDir, "crash"))

    private fun imageDirs(ctx: Context) = listOf(
        File(ctx.cacheDir, "image_cache"),
        File(ctx.cacheDir, "coil_cache"),
    )

    private fun webCacheDirs(ctx: Context) = listOf(
        File(ctx.cacheDir, "WebView"),
        File(ctx.dataDir, "app_webview/Cache"),
        File(ctx.dataDir, "app_webview/Default/Cache"),
        File(ctx.dataDir, "app_webview/Default/Code Cache"),
    )

    private fun webStorageDirs(ctx: Context) = listOf(
        File(ctx.dataDir, "app_webview/Default/Local Storage"),
        File(ctx.dataDir, "app_webview/Default/IndexedDB"),
        File(ctx.dataDir, "app_webview/Default/databases"),
        File(ctx.dataDir, "app_webview/Default/Service Worker"),
        File(ctx.dataDir, "app_webview/Default/Session Storage"),
    )

    private fun downloadDirs(ctx: Context) = listOf(
        File(ctx.cacheDir, "downloads"),
        File(ctx.cacheDir, "tmp_downloads"),
    )

    fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun computeSizes(ctx: Context): List<CacheCategory> = withContext(Dispatchers.IO) {
        fun total(dirs: List<File>) = dirs.sumOf { dirSize(it) }
        listOf(
            CacheCategory(ID_CRASH, "应用崩溃记录", total(crashDirs(ctx)), "应用内部崩溃日志目录"),
            CacheCategory(ID_IMAGE, "图片加载缓存（Coil）", total(imageDirs(ctx)), "图片磁盘缓存"),
            CacheCategory(ID_WEB_STORAGE, "网页存储数据", total(webStorageDirs(ctx)), "保留网页小游戏存档"),
            CacheCategory(ID_WEB_CACHE, "网页缓存信息", total(webCacheDirs(ctx)), "WebView 缓存"),
            CacheCategory(ID_DOWNLOADS, "已下载的文件", total(downloadDirs(ctx)), "仅应用专属临时下载"),
        )
    }

    /** 清理勾选项，返回实际释放字节数。 */
    suspend fun clear(ctx: Context, selectedIds: Set<String>): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        fun deleteTree(file: File, protect: Boolean = false) {
            if (!file.exists()) return
            if (protect && file.name.contains(PROTECT_MARKER, ignoreCase = true)) return
            if (file.isDirectory) {
                val children = file.listFiles() ?: return
                for (c in children) deleteTree(c, protect)
            } else {
                val len = file.length()
                if (file.delete()) freed += len
            }
        }
        fun clearDirs(dirs: List<File>, protect: Boolean = false) {
            for (d in dirs) {
                if (!d.exists()) continue
                val children = d.listFiles() ?: continue
                for (c in children) deleteTree(c, protect)
            }
        }
        if (ID_CRASH in selectedIds) clearDirs(crashDirs(ctx))
        if (ID_IMAGE in selectedIds) clearDirs(imageDirs(ctx))
        if (ID_WEB_STORAGE in selectedIds) clearDirs(webStorageDirs(ctx), protect = true)
        if (ID_WEB_CACHE in selectedIds) clearDirs(webCacheDirs(ctx))
        if (ID_DOWNLOADS in selectedIds) clearDirs(downloadDirs(ctx))
        freed
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
