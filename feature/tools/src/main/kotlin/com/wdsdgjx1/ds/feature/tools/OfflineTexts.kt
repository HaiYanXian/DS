package com.wdsdgjx1.ds.feature.tools

import java.util.Locale

/**
 * 离线兜底内容：常用短语表（翻译用）与常用词词表（字典用）。
 * 完全内置、不联网；在线接口不可用或额度用尽时至少能查到常见内容。
 */
object OfflineTexts {

    data class Phrase(val en: String, val zh: String)

    val phrases: List<Phrase> = listOf(
        Phrase("hello", "你好"),
        Phrase("good morning", "早上好"),
        Phrase("good night", "晚安"),
        Phrase("thank you", "谢谢"),
        Phrase("you are welcome", "不客气"),
        Phrase("how are you", "你好吗"),
        Phrase("i am fine", "我很好"),
        Phrase("what is your name", "你叫什么名字"),
        Phrase("my name is ds", "我叫 DS"),
        Phrase("nice to meet you", "很高兴认识你"),
        Phrase("see you tomorrow", "明天见"),
        Phrase("excuse me", "打扰一下"),
        Phrase("i am sorry", "对不起"),
        Phrase("where is the station", "车站在哪里"),
        Phrase("how much is it", "多少钱"),
        Phrase("i do not understand", "我不明白"),
        Phrase("please speak slowly", "请说慢一点"),
        Phrase("can you help me", "你能帮我吗"),
        Phrase("i want a cup of coffee", "我想要一杯咖啡"),
        Phrase("the weather is nice today", "今天天气很好"),
        Phrase("i like reading books", "我喜欢读书"),
        Phrase("i am a student", "我是学生"),
        Phrase("what time is it", "几点了"),
        Phrase("let us go", "我们走吧"),
        Phrase("happy birthday", "生日快乐"),
        Phrase("good luck", "祝你好运"),
        Phrase("take care", "保重"),
        Phrase("no problem", "没问题"),
        Phrase("of course", "当然"),
        Phrase("wait a moment", "等一下"),
        Phrase("i am hungry", "我饿了"),
        Phrase("i am tired", "我累了"),
        Phrase("i love you", "我爱你"),
        Phrase("welcome to china", "欢迎来到中国"),
        Phrase("my phone is broken", "我的手机坏了"),
        Phrase("please help me", "请帮助我"),
        Phrase("where is the toilet", "洗手间在哪里"),
        Phrase("i need a doctor", "我需要医生"),
        Phrase("how do you say this in english", "这个用英语怎么说"),
        Phrase("please write it down", "请写下来"),
    )

    /** 内置常用词（英→中）：word|释义。 */
    private val WORD_TABLE = """
        hello|int. 你好；喂
        hi|int. 嗨；你好
        goodbye|int. 再见
        thanks|n. 感谢
        please|adv. 请；vi. 使高兴
        sorry|adj. 抱歉的；遗憾的
        yes|adv. 是；是的
        no|adv. 不；不是
        water|n. 水
        food|n. 食物
        book|n. 书；vt. 预订
        pen|n. 笔；钢笔
        school|n. 学校
        teacher|n. 教师
        student|n. 学生
        friend|n. 朋友
        family|n. 家庭；家人
        father|n. 父亲
        mother|n. 母亲
        brother|n. 兄弟
        sister|n. 姐妹
        home|n. 家；adv. 在家
        house|n. 房屋
        room|n. 房间；空间
        door|n. 门
        window|n. 窗户
        table|n. 桌子；表格
        chair|n. 椅子
        bed|n. 床
        computer|n. 计算机；电脑
        phone|n. 电话；手机
        music|n. 音乐
        time|n. 时间；次数
        day|n. 天；白天
        night|n. 夜晚
        morning|n. 早晨
        afternoon|n. 下午
        evening|n. 傍晚
        today|n. 今天
        tomorrow|n. 明天
        yesterday|n. 昨天
        week|n. 星期；周
        month|n. 月份
        year|n. 年
        weather|n. 天气
        rain|n. 雨；vi. 下雨
        snow|n. 雪；vi. 下雪
        wind|n. 风
        sun|n. 太阳
        moon|n. 月亮
        star|n. 星；明星
        sky|n. 天空
        sea|n. 海
        mountain|n. 山
        river|n. 河流
        tree|n. 树
        flower|n. 花
        grass|n. 草
        animal|n. 动物
        dog|n. 狗
        cat|n. 猫
        bird|n. 鸟
        fish|n. 鱼；vi. 钓鱼
        horse|n. 马
        apple|n. 苹果
        banana|n. 香蕉
        orange|n. 橙子；adj. 橙色的
        rice|n. 米饭；水稻
        bread|n. 面包
        milk|n. 牛奶
        coffee|n. 咖啡
        tea|n. 茶
        egg|n. 蛋
        meat|n. 肉
        vegetable|n. 蔬菜
        fruit|n. 水果
        red|adj. 红色的
        blue|adj. 蓝色的
        green|adj. 绿色的
        yellow|adj. 黄色的
        black|adj. 黑色的
        white|adj. 白色的
        big|adj. 大的
        small|adj. 小的
        long|adj. 长的
        short|adj. 短的；矮的
        tall|adj. 高的
        fast|adj. 快的
        slow|adj. 慢的
        hot|adj. 热的
        cold|adj. 冷的
        new|adj. 新的
        old|adj. 旧的；年老的
        good|adj. 好的
        bad|adj. 坏的
        happy|adj. 快乐的
        sad|adj. 悲伤的
        angry|adj. 生气的
        tired|adj. 疲倦的
        hungry|adj. 饥饿的
        love|n./vt. 爱
        like|vt. 喜欢；prep. 像
        want|vt. 想要
        need|vt. 需要
        know|vt. 知道
        think|vt. 想；认为
        see|vt. 看见
        hear|vt. 听见
        speak|vi. 说话
        read|vt. 读
        write|vt. 写
        run|vi. 跑
        walk|vi. 走
        eat|vt. 吃
        drink|vt. 喝
        sleep|vi. 睡觉
        work|n./vi. 工作
        study|n./vt. 学习
        play|vi. 玩；vt. 演奏
        buy|vt. 买
        sell|vt. 卖
        give|vt. 给
        take|vt. 拿；取
        open|vt. 打开；adj. 开着的
        close|vt. 关闭；adj. 近的
        start|vi. 开始
        stop|vi. 停止
        help|n./vt. 帮助
        question|n. 问题
        answer|n. 回答
        problem|n. 难题
        idea|n. 想法
        world|n. 世界
        country|n. 国家
        city|n. 城市
        road|n. 路
        car|n. 汽车
        bus|n. 公交车
        train|n. 火车
        plane|n. 飞机；adj. 平的
        ticket|n. 票
        money|n. 钱
        price|n. 价格
        shop|n. 商店
        market|n. 市场
        hospital|n. 医院
        doctor|n. 医生
        medicine|n. 药
        name|n. 名字
        number|n. 数字；号码
        language|n. 语言
        word|n. 单词
        sentence|n. 句子
        english|n. 英语；adj. 英国的
        chinese|n. 中文；adj. 中国的
    """.trimIndent().lines()

    /** word → 释义列表（已预处理，便于快速查询）。 */
    private val WORDS: Map<String, List<String>> = WORD_TABLE.mapNotNull { line ->
        val idx = line.indexOf('|')
        if (idx <= 0) return@mapNotNull null
        val w = line.substring(0, idx).trim().lowercase(Locale.US)
        val meaning = line.substring(idx + 1).trim()
        if (w.isEmpty() || meaning.isEmpty()) null else w to listOf(meaning)
    }.toMap()

    val wordCount: Int get() = WORDS.size
    val phraseCount: Int get() = phrases.size

    private fun norm(s: String): String = s.trim().lowercase(Locale.US)
        .replace(Regex("[\\p{Punct}，。！？；：、]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** 本地词表查询：没有就返回 null。 */
    fun lookupWord(word: String): List<String>? = WORDS[norm(word)]

    /** 本地短语查询：整句匹配（不区分大小写/标点），根据目标语言决定返回哪一侧。 */
    fun lookupPhrase(text: String, to: String): String? {
        val q = norm(text)
        if (q.isEmpty()) return null
        for (p in phrases) {
            val en = norm(p.en)
            val zh = norm(p.zh)
            if (q == en) {
                if (to.startsWith("zh")) return p.zh
                if (to == "en") return p.en
                return null
            }
            if (q == zh) {
                if (to == "en") return p.en
                if (to.startsWith("zh")) return p.zh
                return null
            }
        }
        return null
    }
}
