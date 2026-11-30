package com.hiep018.mucnuoc.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiep018.mucnuoc.domain.model.Station
import com.hiep018.mucnuoc.domain.model.WebLogItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainViewModel : ViewModel() {

    private val t0 = 21 * 60 // 21:00
    private var tick = 8

    private val _stations = MutableStateFlow<List<Station>>(emptyList())
    val stations: StateFlow<List<Station>> = _stations.asStateFlow()

    private val _selectedStationIndex = MutableStateFlow(0)
    val selectedStationIndex: StateFlow<Int> = _selectedStationIndex.asStateFlow()

    private val _logs = MutableStateFlow<List<WebLogItem>>(emptyList())
    val logs: StateFlow<List<WebLogItem>> = _logs.asStateFlow()

    private val _cmdStatus = MutableStateFlow("")
    val cmdStatus: StateFlow<String> = _cmdStatus.asStateFlow()

    private val _syncStatus = MutableStateFlow("")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _currentTimeStr = MutableStateFlow("21:00")
    val currentTimeStr: StateFlow<String> = _currentTimeStr.asStateFlow()

    private val _isDemoMode = MutableStateFlow(true)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    // Cấu hình Broker MQTT
    private val _brokerHost = MutableStateFlow("broker.hivemq.com")
    val brokerHost: StateFlow<String> = _brokerHost.asStateFlow()

    private val _brokerPort = MutableStateFlow("1883")
    val brokerPort: StateFlow<String> = _brokerPort.asStateFlow()

    init {
        loadDefaultStations()
        updateClock()
    }

    private fun loadDefaultStations() {
        val s1 = Station(
            id = 1,
            code = "A3F9C2",
            name = "Bể chứa A",
            place = "Node 01 – trong nhà",
            history = listOf(180, 182, 181, 183, 182, 184, 183, 182),
            lo = 100,
            hi = 300,
            bat = 86,
            sig = -72
        )
        val s2 = Station(
            id = 2,
            code = "7B21E0",
            name = "Khu trũng Bình Thạnh",
            place = "Node 02 – ngoài trời",
            history = listOf(140, 150, 170, 200, 240, 270, 290, 310),
            lo = 100,
            hi = 300,
            bat = 64,
            sig = -91,
            alerted = "high"
        )
        val s3 = Station(
            id = 3,
            code = "C04D88",
            name = "Sông – điểm 2",
            place = "Node 03 – ngoài trời",
            history = listOf(120, 118, 115, 110, 104, 98, 92, 85),
            lo = 100,
            hi = 300,
            bat = 41,
            sig = -104
        )

        _stations.value = listOf(s1, s2, s3)
        _logs.value = listOf(
            WebLogItem(
                timeMinutes = t0 - 45,
                stationName = "Khu trũng Bình Thạnh",
                message = "Nước vượt ngưỡng cao (300 mm) – đã vượt 3 lần đọc",
                kind = "alarm"
            )
        )
    }

    private fun hhmm(m: Int): String {
        val normalized = ((m % 1440) + 1440) % 1440
        val hh = (normalized / 60).toString().padStart(2, '0')
        val mm = (normalized % 60).toString().padStart(2, '0')
        return "$hh:$mm"
    }

    private fun currentMinutes(): Int = t0 + tick * 15 - 15

    private fun updateClock() {
        _currentTimeStr.value = hhmm(currentMinutes())
    }

    fun getStartTimeForChart(historyCount: Int): String {
        return hhmm(t0 + (tick - historyCount) * 15)
    }

    fun selectStation(index: Int) {
        if (index in _stations.value.indices) {
            _selectedStationIndex.value = index
            _cmdStatus.value = ""
            _syncStatus.value = ""
        }
    }

    // Ghép nối thiết bị mới
    fun pairDevice(code: String, name: String, maxMm: Int = 400): Boolean {
        if (_stations.value.any { it.code.equals(code, ignoreCase = true) }) {
            return false // Trùng mã
        }

        val nextId = (_stations.value.maxOfOrNull { it.id } ?: 0) + 1
        val newStation = Station(
            id = nextId,
            code = code.uppercase(),
            name = name.ifBlank { "Trạm $code" },
            place = "Node $code – vừa ghép",
            history = listOf(180),
            lo = 100,
            hi = 300,
            maxMm = maxMm,
            bat = 100,
            sig = -65
        )

        _stations.update { it + newStation }
        _selectedStationIndex.value = _stations.value.size - 1

        val log = WebLogItem(
            timeMinutes = currentMinutes(),
            stationName = newStation.name,
            message = "Ghép nối thiết bị mới (${newStation.code}) thành công.",
            kind = "ok"
        )
        _logs.update { listOf(log) + it }
        return true
    }

    // Bỏ ghép thiết bị
    fun unpairDevice(stationId: Int) {
        val target = _stations.value.find { it.id == stationId } ?: return
        _stations.update { list -> list.filterNot { it.id == stationId } }

        if (_selectedStationIndex.value >= _stations.value.size) {
            _selectedStationIndex.value = (_stations.value.size - 1).coerceAtLeast(0)
        }

        val log = WebLogItem(
            timeMinutes = currentMinutes(),
            stationName = target.name,
            message = "Đã bỏ ghép nối thiết bị (${target.code}).",
            kind = "info"
        )
        _logs.update { listOf(log) + it }
    }

    fun toggleDemoMode(enabled: Boolean) {
        _isDemoMode.value = enabled
        if (enabled && _stations.value.isEmpty()) {
            loadDefaultStations()
            _selectedStationIndex.value = 0
        }
    }

    fun updateBrokerConfig(host: String, port: String) {
        _brokerHost.value = host
        _brokerPort.value = port
    }

    fun addReading(delta: Int) {
        val sel = _selectedStationIndex.value
        tick++
        updateClock()

        _stations.update { list ->
            list.mapIndexed { idx, st ->
                val last = st.currentMm
                val nextVal = if (idx == sel) {
                    (last + delta).coerceIn(0, 400)
                } else {
                    (last + Random.nextInt(-2, 3)).coerceIn(0, 400)
                }
                st.copy(history = (st.history + nextVal).takeLast(16))
            }
        }
        checkAlerts()
    }

    private fun checkAlerts() {
        val currentMin = currentMinutes()
        _stations.update { list ->
            list.map { s ->
                val f = s.info
                var updated = s
                if (f.kind == "alarm" && s.alerted != f.dir) {
                    updated = s.copy(alerted = f.dir, isAcked = false)
                    val dirText = if (f.dir == "high") "Vượt ngưỡng cao (${s.hi} mm)" else "Dưới ngưỡng thấp (${s.lo} mm)"
                    val log = WebLogItem(
                        timeMinutes = currentMin,
                        stationName = s.name,
                        message = "$dirText – 3 lần đọc liên tiếp. Đã bật còi, đèn.",
                        kind = "alarm"
                    )
                    _logs.update { listOf(log) + it }
                } else if (f.kind != "alarm" && s.alerted != null) {
                    val log = WebLogItem(
                        timeMinutes = currentMin,
                        stationName = s.name,
                        message = "Mực nước đã trở lại bình thường. Tắt báo động.",
                        kind = "ok"
                    )
                    _logs.update { listOf(log) + it }
                    updated = s.copy(alerted = null, isAcked = false)
                }
                updated
            }
        }
    }

    fun acknowledgeAlarm(station: Station) {
        val currentMin = currentMinutes()
        _stations.update { list ->
            list.map {
                if (it.id == station.id) it.copy(isAcked = true) else it
            }
        }
        val log = WebLogItem(
            timeMinutes = currentMin,
            stationName = station.name,
            message = "Đã xác nhận cảnh báo, gửi lệnh tắt còi xuống trạm.",
            kind = "info"
        )
        _logs.update { listOf(log) + it }
    }

    fun resetToNormal() {
        val sel = _selectedStationIndex.value
        tick += 3
        updateClock()

        _stations.update { list ->
            list.mapIndexed { idx, st ->
                if (idx == sel) {
                    st.copy(history = (st.history + listOf(180, 180, 180)).takeLast(16))
                } else st
            }
        }
        checkAlerts()
    }

    fun toggleOffline() {
        val sel = _selectedStationIndex.value
        val currentMin = currentMinutes()
        _stations.update { list ->
            list.mapIndexed { idx, st ->
                if (idx == sel) {
                    val nextOff = !st.isOffline
                    if (nextOff) {
                        val log = WebLogItem(
                            timeMinutes = currentMin,
                            stationName = st.name,
                            message = "Mất kết nối: không nhận được 3 lần đọc liên tiếp.",
                            kind = "alarm"
                        )
                        _logs.update { listOf(log) + it }
                    }
                    st.copy(isOffline = nextOff)
                } else st
            }
        }
    }

    fun readNow() {
        val sel = _selectedStationIndex.value
        val st = _stations.value.getOrNull(sel) ?: return
        _cmdStatus.value = "Đang gửi lệnh đọc…"
        viewModelScope.launch {
            delay(1200)
            if (st.isOffline) {
                _cmdStatus.value = "Trạm không phản hồi."
            } else {
                addReading(0)
                _cmdStatus.value = "Đã nhận số liệu mới."
            }
        }
    }

    fun muteRemote() {
        val sel = _selectedStationIndex.value
        val st = _stations.value.getOrNull(sel) ?: return
        if (st.isOffline) {
            _cmdStatus.value = "Trạm mất kết nối, chưa gửi được lệnh."
            return
        }
        _cmdStatus.value = "Đang gửi lệnh tắt còi…"
        viewModelScope.launch {
            delay(1200)
            _stations.update { list ->
                list.mapIndexed { idx, s ->
                    if (idx == sel) s.copy(isAcked = true) else s
                }
            }
            val log = WebLogItem(
                timeMinutes = currentMinutes(),
                stationName = st.name,
                message = "Đã tắt còi từ xa.",
                kind = "info"
            )
            _logs.update { listOf(log) + it }
            _cmdStatus.value = "Trạm đã tắt còi."
        }
    }

    fun saveThresholds(lo: Int, hi: Int, maxMm: Int) {
        val sel = _selectedStationIndex.value
        val st = _stations.value.getOrNull(sel) ?: return
        if (st.isOffline) {
            _syncStatus.value = "Trạm đang mất kết nối, chưa gửi được ngưỡng."
            return
        }
        _syncStatus.value = "Đang gửi ngưỡng xuống thiết bị…"
        viewModelScope.launch {
            delay(1200)
            _stations.update { list ->
                list.mapIndexed { idx, s ->
                    if (idx == sel) s.copy(lo = lo, hi = hi, maxMm = maxMm) else s
                }
            }
            val log = WebLogItem(
                timeMinutes = currentMinutes(),
                stationName = st.name,
                message = "Thiết bị đã nhận: thấp $lo mm, cao $hi mm, dải đo $maxMm mm.",
                kind = "info"
            )
            _logs.update { listOf(log) + it }
            checkAlerts()
            _syncStatus.value = "Thiết bị đã xác nhận thông số mới."
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}
