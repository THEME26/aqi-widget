package io.github.theme26.aqibar.data

/**
 * Open-Meteo 在模型没有数据的格点上把浓度写成 `NaN`——这是 JavaScript 字面量，
 * 不是合法 JSON，org.json 会以 "Forbidden numeric value: NaN" 整份拒收。
 *
 * 语义上它就是"这个格点没有值"，所以解析前替换成 `null`，交给下游按缺失处理，
 * 而不是让一个缺字段把整次刷新判成失败。
 */
object JsonSanitizer {

    /** 只匹配出现在值位置的裸字面量；字符串里的 "NaN" 前面是引号，不会命中。 */
    private val ILLEGAL = Regex("""(?<=[:\[,])\s*-?(?:NaN|[Ii]nfinity)\s*(?=[,\]}])""")

    fun clean(body: String): String {
        if (body.indexOf("NaN") < 0 && body.indexOf("nfinity") < 0) return body
        return ILLEGAL.replace(body, "null")
    }
}
