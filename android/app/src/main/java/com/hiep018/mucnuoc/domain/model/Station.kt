package com.hiep018.mucnuoc.domain.model

data class StationInfo(
    val kind: String, // "ok", "warn", "alarm"
    val dir: String?, // "high", "low", null
    val txt: String
)

data class Station(
    val id: Int,
    val code: String,
    val name: String,
    val place: String,
    val history: List<Int>,
    val lo: Int = 100,
    val hi: Int = 300,
    val maxMm: Int = 400, // Chiều cao tối đa / dải đo của bể (mm)
    val bat: Int = 86,
    val sig: Int = -72,
    val isOffline: Boolean = false,
    val isAcked: Boolean = false,
    val alerted: String? = null
) {
    val currentMm: Int
        get() = history.lastOrNull() ?: 0

    val effectiveMaxMm: Int
        get() = maxOf(maxMm, hi + 20, currentMm + 20, 100)

    val info: StationInfo
        get() {
            val n = history.size
            val l3 = if (n >= 3) history.takeLast(3) else emptyList()
            val isHiAlarm = l3.size == 3 && l3.all { it > hi }
            val isLoAlarm = l3.size == 3 && l3.all { it < lo }
            if (isHiAlarm) return StationInfo("alarm", "high", "Báo động: nước cao hơn ngưỡng")
            if (isLoAlarm) return StationInfo("alarm", "low", "Báo động: nước thấp hơn ngưỡng")

            var cHi = 0
            for (i in (n - 1) downTo 0) {
                if (history[i] > hi) cHi++ else break
            }
            if (cHi > 0) return StationInfo("warn", "high", "Đang theo dõi: vượt ngưỡng cao $cHi/3 lần đọc")

            var cLo = 0
            for (i in (n - 1) downTo 0) {
                if (history[i] < lo) cLo++ else break
            }
            if (cLo > 0) return StationInfo("warn", "low", "Đang theo dõi: dưới ngưỡng thấp $cLo/3 lần đọc")

            return StationInfo("ok", null, "Bình thường")
        }
}

data class WebLogItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timeMinutes: Int,
    val stationName: String,
    val message: String,
    val kind: String // "alarm", "ok", "info"
) {
    val formattedTime: String
        get() {
            val m = ((timeMinutes % 1440) + 1440) % 1440
            val hh = (m / 60).toString().padStart(2, '0')
            val mm = (m % 60).toString().padStart(2, '0')
            return "$hh:$mm"
        }
}
