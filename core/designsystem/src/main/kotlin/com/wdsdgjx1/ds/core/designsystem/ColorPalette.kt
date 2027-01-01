package com.wdsdgjx1.ds.core.designsystem

/**
 * 色盘：8 列 × 8 行 = 64 个可选颜色（每行一个色相族，从左到右由浅到深；末行为黑白灰）。
 * 自定义主色与自定义背景色都从这里点选，不再输入颜色代码。
 */
object ColorPalette {

    const val COLUMNS = 8

    val colors: List<String> = listOf(
        // 红
        "#FFD9D9", "#FFB3B3", "#FF8080", "#FF4D4D", "#E03131", "#C92A2A", "#A61E1E", "#7A1414",
        // 橙
        "#FFE8CC", "#FFCB99", "#FFAD66", "#FF8C33", "#E8590C", "#C4470A", "#99360A", "#732908",
        // 黄
        "#FFF3BF", "#FFE680", "#FFD940", "#FFC300", "#F59F00", "#D98800", "#B36E00", "#8C5600",
        // 绿
        "#D8F5D8", "#A8E6A8", "#74D674", "#3FBF3F", "#2B8A3E", "#226E32", "#1A5627", "#123E1C",
        // 青
        "#CFF5F0", "#99EAE0", "#5CD9CC", "#22B8A8", "#12A594", "#0E8477", "#0A635A", "#074742",
        // 蓝
        "#D6E6FF", "#A8C8FF", "#7AA9FF", "#4D8AFF", "#3B6EF5", "#2F58C4", "#244593", "#19316B",
        // 紫
        "#E8DEFF", "#CBBBFF", "#AC97FF", "#8C73F0", "#6741D9", "#5234AD", "#3E2782", "#2A1A57",
        // 黑白灰
        "#FFFFFF", "#F1F3F5", "#DEE2E6", "#C6CCD2", "#ADB5BD", "#868E96", "#495057", "#212529",
    )
}
