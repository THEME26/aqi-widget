package io.github.theme26.aqibar.data

import io.github.theme26.aqibar.core.AqiStandard
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Open-Meteo 在没有数据的格点上返回裸 `NaN`，org.json 会整份拒收，
 * 一次刷新就被判成失败——用户看到的正是 "Forbidden numeric value: NaN"。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class OpenMeteoNanTest {

    private val payload = """
        {"latitude":39.9,"longitude":116.4,"timezone":"Asia/Shanghai",
        "current":{"time":"2026-11-30T16:00","interval":3600,
        "pm2_5":35.3,"pm10":46.9,"ozone":null,
        "nitrogen_dioxide":NaN,"sulphur_dioxide":NaN,"carbon_monoxide":615.0,
        "us_aqi":321,"us_aqi_pm2_5":99},
        "hourly":{"time":["2026-11-30T15:00","2026-11-30T16:00"],
        "pm2_5":[30.0,35.3],"pm10":[40.0,46.9],"ozone":[null,null],
        "nitrogen_dioxide":[null,NaN],"sulphur_dioxide":[12.0,12.6],
        "carbon_monoxide":[600.0,615.0]}}
    """.trimIndent()

    /** 对照：不清洗就是这条路，正是截图里的报错。 */
    @Test
    fun rawPayloadIsRejectedByOrgJson() {
        assertThrows(JSONException::class.java) { JSONObject(payload) }
    }

    @Test
    fun cleanedPayloadParses() {
        val j = JSONObject(JsonSanitizer.clean(payload))
        assertTrue(j.getJSONObject("current").isNull("nitrogen_dioxide"))
        assertEquals(35.3, j.getJSONObject("current").getDouble("pm2_5"), 0.001)
    }

    @Test
    fun nanDoesNotKillTheReading() {
        val s = OpenMeteoApi.parseBody(payload, AqiStandard.US)
        assertTrue("should still produce a value, got ${s.value}", s.value > 0)
        assertNotNull(s.level)
        assertTrue("dominant pollutant should be one that had data", s.dominantPollutant.isNotEmpty())
    }

    @Test
    fun nanIsOnlyReplacedInValuePosition() {
        val text = """{"name":"NaN town","v":NaN,"arr":[1,NaN,-Infinity]}"""
        val cleaned = JsonSanitizer.clean(text)
        assertTrue(cleaned.contains("\"NaN town\""))
        assertTrue(cleaned.contains("\"v\":null"))
        assertTrue(cleaned.contains("[1,null,null]"))
    }
}
