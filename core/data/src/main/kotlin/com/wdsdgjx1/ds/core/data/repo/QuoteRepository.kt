package com.wdsdgjx1.ds.core.data.repo

import com.wdsdgjx1.ds.core.data.db.QuoteCacheDao
import com.wdsdgjx1.ds.core.data.db.QuoteCustomDao
import com.wdsdgjx1.ds.core.data.db.QuoteCustomEntity
import kotlinx.coroutines.flow.Flow

/** 本地 20 条兼底每日一言（离线可用，不依赖网络）。 */
object LocalQuotes {
    val list: List<String> = listOf(
        "行百里者半九十。",
        "不积跬步，无以至千里。",
        "知之为知之，不知为不知。",
        "少则得，多则惑。",
        "千里之行，始于足下。",
        "工欲善其事，必先利其器。",
        "学而不思则罔，思而不学则殆。",
        "已所不欲，勿施于人。",
        "天下难事，必作于易；天下大事，必作于细。",
        "合抱之木，生于毫末。",
        "锲而不舍，金石可镂。",
        "山重水复疑无路，柳暗花明又一村。",
        "纸上得来终觉浅，绝知此事要躬行。",
        "长风破浪会有时，直挂云帆济沧海。",
        "莫愁前路无知己，天下谁人不识君。",
        "海内存知己，天涯若比邻。",
        "欲穷千里目，更上一层楼。",
        "沉舟侧畔千帆过，病树前头万木春。",
        "路漫漫其修远兮，吾将上下而求索。",
        "天行健，君子以自强不息。",
    )
}

/** 每日一言：同日缓存（quote_cache）+ 自定义条目（quote_custom）+ 本地 20 条兼底。 */
class QuoteRepository(
    private val cacheDao: QuoteCacheDao,
    private val customDao: QuoteCustomDao,
    private val nowMillis: () -> Long,
) {
    val customQuotes: Flow<List<QuoteCustomEntity>> = customDao.observeAll()

    /** 当日已有缓存则直接返回，不重复请求。 */
    suspend fun todayQuote(dateKey: String): String {
        cacheDao.getByDate(dateKey)?.let { return it.content }
        val candidates = candidates()
        val pick = candidates[(dateKey.hashCode() and Int.MAX_VALUE) % candidates.size]
        cacheDao.upsert(com.wdsdgjx1.ds.core.data.db.QuoteCacheEntity(date = dateKey, content = pick, source = "local"))
        return pick
    }

    /** 手动「换一句」并更新当日缓存；候选不足时保持原句。 */
    suspend fun nextQuote(dateKey: String): String {
        val current = cacheDao.getByDate(dateKey)?.content
        val candidates = candidates()
        val others = candidates.filter { it != current }.ifEmpty { candidates }
        val pick = others[((nowMillis() and Long.MAX_VALUE) % others.size).toInt()]
        cacheDao.upsert(com.wdsdgjx1.ds.core.data.db.QuoteCacheEntity(date = dateKey, content = pick, source = "local"))
        return pick
    }

    suspend fun addCustom(content: String): Long {
        val text = content.trim()
        require(text.isNotEmpty()) { "quote blank" }
        return customDao.insert(QuoteCustomEntity(content = text, createdAt = nowMillis()))
    }

    suspend fun removeCustom(id: Long) = customDao.delete(id)

    private suspend fun candidates(): List<String> {
        val custom = customDao.all()
        val merged = buildList {
            addAll(custom.map { it.content })
            addAll(LocalQuotes.list)
        }
        return merged
    }
}
