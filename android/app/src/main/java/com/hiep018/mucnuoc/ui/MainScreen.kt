package com.hiep018.mucnuoc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hiep018.mucnuoc.domain.model.Station
import com.hiep018.mucnuoc.domain.model.WebLogItem
import com.hiep018.mucnuoc.ui.components.AlertBanner
import com.hiep018.mucnuoc.ui.components.WaterChartView
import com.hiep018.mucnuoc.ui.components.WaterTankView
import com.hiep018.mucnuoc.ui.theme.WaterTheme

enum class NavigationTab(val label: String, val icon: ImageVector) {
    STATIONS("Trạm", Icons.Default.Home),
    ALERTS("Cảnh báo", Icons.Default.Notifications),
    DEVICES("Thiết bị", Icons.Default.Settings)
}

@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel()
) {
    val colors = WaterTheme.colors
    var currentTab by remember { mutableStateOf(NavigationTab.STATIONS) }

    val stations by viewModel.stations.collectAsState()
    val selectedIndex by viewModel.selectedStationIndex.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val cmdStatus by viewModel.cmdStatus.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val clockTime by viewModel.currentTimeStr.collectAsState()
    val isDemoMode by viewModel.isDemoMode.collectAsState()
    val brokerHost by viewModel.brokerHost.collectAsState()
    val brokerPort by viewModel.brokerPort.collectAsState()

    val currentStation = stations.getOrNull(selectedIndex) ?: stations.firstOrNull()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                contentColor = colors.ink,
                tonalElevation = 8.dp
            ) {
                NavigationTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentTab = tab },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (tab == NavigationTab.ALERTS && logs.isNotEmpty()) {
                                        Badge(containerColor = colors.alarm, contentColor = Color.White) {
                                            Text("${logs.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (isSelected) colors.water else colors.muted
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                color = if (isSelected) colors.water else colors.muted,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = colors.waterSoft
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(paddingValues)
        ) {
            when (currentTab) {
                NavigationTab.STATIONS -> {
                    StationTabContent(
                        stations = stations,
                        selectedIndex = selectedIndex,
                        currentStation = currentStation,
                        clockTime = clockTime,
                        cmdStatus = cmdStatus,
                        syncStatus = syncStatus,
                        isDemoMode = isDemoMode,
                        onSelectStation = { viewModel.selectStation(it) },
                        onAcknowledgeAlarm = { viewModel.acknowledgeAlarm(it) },
                        onReadNow = { viewModel.readNow() },
                        onMute = { viewModel.muteRemote() },
                        onSaveThresholds = { lo, hi, maxMm -> viewModel.saveThresholds(lo, hi, maxMm) },
                        onGoToPairDevice = { currentTab = NavigationTab.DEVICES },
                        onSimulateDelta = { viewModel.addReading(it) },
                        onSimulateReset = { viewModel.resetToNormal() },
                        onSimulateOffline = { viewModel.toggleOffline() },
                        getStartTimeForChart = { viewModel.getStartTimeForChart(it) }
                    )
                }

                NavigationTab.ALERTS -> {
                    AlertsTabContent(
                        logs = logs,
                        onClearLogs = { viewModel.clearLogs() }
                    )
                }

                NavigationTab.DEVICES -> {
                    DevicesTabContent(
                        stations = stations,
                        isDemoMode = isDemoMode,
                        brokerHost = brokerHost,
                        brokerPort = brokerPort,
                        onPairDevice = { code, name, maxMm ->
                            val success = viewModel.pairDevice(code, name, maxMm)
                            if (success) {
                                currentTab = NavigationTab.STATIONS // Ghép xong tự động chuyển sang xem trạm
                            }
                            success
                        },
                        onUnpairDevice = { viewModel.unpairDevice(it) },
                        onSelectStation = { idx ->
                            viewModel.selectStation(idx)
                            currentTab = NavigationTab.STATIONS
                        },
                        onToggleDemo = { viewModel.toggleDemoMode(it) },
                        onUpdateBroker = { h, p -> viewModel.updateBrokerConfig(h, p) }
                    )
                }
            }
        }
    }
}

// =========================================================================
// TAB 1: TRẠM ĐO (GIÁM SÁT MỰC NƯỚC)
// =========================================================================
@Composable
fun StationTabContent(
    stations: List<Station>,
    selectedIndex: Int,
    currentStation: Station?,
    clockTime: String,
    cmdStatus: String,
    syncStatus: String,
    isDemoMode: Boolean,
    onSelectStation: (Int) -> Unit,
    onAcknowledgeAlarm: (Station) -> Unit,
    onReadNow: () -> Unit,
    onMute: () -> Unit,
    onSaveThresholds: (Int, Int, Int) -> Unit,
    onGoToPairDevice: () -> Unit,
    onSimulateDelta: (Int) -> Unit,
    onSimulateReset: () -> Unit,
    onSimulateOffline: () -> Unit,
    getStartTimeForChart: (Int) -> String
) {
    val colors = WaterTheme.colors
    var loInput by remember(currentStation?.id) { mutableStateOf(currentStation?.lo?.toString() ?: "100") }
    var hiInput by remember(currentStation?.id) { mutableStateOf(currentStation?.hi?.toString() ?: "300") }
    var maxMmInput by remember(currentStation?.id) { mutableStateOf(currentStation?.maxMm?.toString() ?: "400") }
    var demoExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1. Tiêu đề Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Cảnh báo mực nước",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Text(
                    text = "Số liệu nhận từ ESP32 qua MQTT",
                    fontSize = 12.sp,
                    color = colors.muted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).background(colors.ok, CircleShape))
                Text(
                    text = "Cập nhật $clockTime",
                    fontSize = 12.sp,
                    color = colors.muted
                )
            }
        }

        // 2. Banner báo động nếu có trạm vượt ngưỡng
        AlertBanner(
            stationsInAlarm = stations,
            onAcknowledge = onAcknowledgeAlarm
        )

        // 3. Khối chọn trạm đo (Chips ngang)
        WebCard(title = "Trạm đo (${stations.size})") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stations.forEachIndexed { idx, st ->
                    val isSelected = idx == selectedIndex
                    StationItemButton(
                        station = st,
                        isSelected = isSelected,
                        onClick = { onSelectStation(idx) }
                    )
                }

                // Nút ghép nối trạm mới nhanh
                Box(
                    modifier = Modifier
                        .height(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.water, RoundedCornerShape(8.dp))
                        .clickable { onGoToPairDevice() }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Ghép trạm",
                        color = colors.water,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Chi tiết trạm đang chọn
        if (currentStation == null) {
            WebCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Chưa có trạm đo nào được ghép nối.", color = colors.muted)
                        Spacer(modifier = Modifier.height(8.dp))
                        WebButton(text = "Ghép nối thiết bị ngay", isPrimary = true, onClick = onGoToPairDevice)
                    }
                }
            }
        } else {
            val f = currentStation.info

            WebCard(title = "${currentStation.name} (${currentStation.code})") {
                // Hàng mực nước số lớn + Nhãn trạng thái
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${currentStation.currentMm} ",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.ink,
                            lineHeight = 38.sp
                        )
                        Text(
                            text = "mm",
                            fontSize = 16.sp,
                            color = colors.muted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    TagView(station = currentStation)
                }

                // Diễn giải trạng thái
                Text(
                    text = if (currentStation.isOffline) {
                        "Mất kết nối với trạm (>45 phút), số liệu có thể đã cũ."
                    } else {
                        f.txt
                    },
                    fontSize = 13.sp,
                    color = if (f.kind == "alarm") colors.alarm else colors.muted,
                    fontWeight = if (f.kind == "alarm") FontWeight.SemiBold else FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 3 Khối Meta: Pin - Sóng - Lần nhận
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetaBox(label = "Pin", value = "${currentStation.bat}%", modifier = Modifier.weight(1f))
                    MetaBox(label = "Sóng", value = "${currentStation.sig} dBm", modifier = Modifier.weight(1f))
                    val lastSeen = if (currentStation.isOffline) "52p trước" else clockTime
                    MetaBox(label = "Cập nhật", value = lastSeen, modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bể nước SVG chính giữa
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    WaterTankView(station = currentStation)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2 nút lệnh: Đọc ngay & Tắt còi từ xa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WebButton(
                        text = "Đọc ngay",
                        modifier = Modifier.weight(1f),
                        onClick = onReadNow
                    )
                    WebButton(
                        text = "Tắt còi từ xa",
                        modifier = Modifier.weight(1f),
                        onClick = onMute
                    )
                }

                if (cmdStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cmdStatus,
                        fontSize = 12.sp,
                        color = colors.water,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Biểu đồ lịch sử SVG
                Text(
                    text = "Lịch sử mực nước (16 lần đọc gần nhất)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                val startTimeStr = getStartTimeForChart(currentStation.history.takeLast(16).size)
                WaterChartView(
                    station = currentStation,
                    startTimeStr = startTimeStr,
                    endTimeStr = clockTime
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Khối Ngưỡng & Dải đo cảnh báo (Cho phép tùy biến theo từng bể thực tế)
            WebCard(title = "Cấu hình ngưỡng & Chiều cao bể") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Ngưỡng thấp (mm)", fontSize = 13.sp, color = colors.muted)
                        Spacer(modifier = Modifier.height(4.dp))
                        WebNumberInput(
                            value = loInput,
                            onValueChange = { loInput = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Ngưỡng cao (mm)", fontSize = 13.sp, color = colors.muted)
                        Spacer(modifier = Modifier.height(4.dp))
                        WebNumberInput(
                            value = hiInput,
                            onValueChange = { hiInput = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Thêm ô nhập Chiều cao bể / Dải đo tối đa
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Chiều cao bể / Dải đo tối đa (mm)",
                        fontSize = 13.sp,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    WebNumberInput(
                        value = maxMmInput,
                        onValueChange = { maxMmInput = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Nút gửi xuống thiết bị full-width
                WebButton(
                    text = "Gửi xuống thiết bị",
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val lo = loInput.toIntOrNull() ?: currentStation.lo
                        val hi = hiInput.toIntOrNull() ?: currentStation.hi
                        val maxMm = maxMmInput.toIntOrNull() ?: currentStation.maxMm
                        onSaveThresholds(lo, hi, maxMm)
                    }
                )

                if (syncStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = syncStatus,
                        fontSize = 12.sp,
                        color = colors.water
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ngưỡng được gửi xuống node ESP32. Node tự báo còi và đèn tại chỗ khi vượt ngưỡng 3 lần đọc liên tiếp (15 phút/lần) để chống báo giả.",
                    fontSize = 12.sp,
                    color = colors.muted
                )
            }

            // 6. Khối Demo (nếu đang bật chế độ demo)
            if (isDemoMode) {
                Spacer(modifier = Modifier.height(14.dp))
                WebCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { demoExpanded = !demoExpanded }
                            .padding(bottom = if (demoExpanded) 10.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Chế độ mô phỏng dữ liệu (Demo)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Text(text = if (demoExpanded) "▲" else "▼", fontSize = 12.sp, color = colors.muted)
                    }

                    if (demoExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WebButton(
                                text = "+60mm dâng",
                                modifier = Modifier.weight(1f),
                                onClick = { onSimulateDelta(60) }
                            )
                            WebButton(
                                text = "−60mm rút",
                                modifier = Modifier.weight(1f),
                                onClick = { onSimulateDelta(-60) }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WebButton(
                                text = "Về bình thường",
                                modifier = Modifier.weight(1f),
                                onClick = onSimulateReset
                            )
                            WebButton(
                                text = "Mất kết nối",
                                modifier = Modifier.weight(1f),
                                onClick = onSimulateOffline
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 2: NHẬT KÝ CẢNH BÁO
// =========================================================================
@Composable
fun AlertsTabContent(
    logs: List<WebLogItem>,
    onClearLogs: () -> Unit
) {
    val colors = WaterTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nhật ký cảnh báo (${logs.size})",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            if (logs.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onClearLogs() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(text = "Xoá nhật ký", fontSize = 13.sp, color = colors.alarm)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (logs.isEmpty()) {
            WebCard(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Chưa có cảnh báo nào được ghi nhận.", color = colors.muted)
                }
            }
        } else {
            WebCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    logs.forEachIndexed { i, log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = log.formattedTime,
                                fontSize = 12.sp,
                                color = colors.muted,
                                modifier = Modifier.width(44.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val nameCol = when (log.kind) {
                                    "alarm" -> colors.alarm
                                    "ok" -> colors.ok
                                    else -> colors.ink
                                }
                                Text(
                                    text = log.stationName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = nameCol
                                )
                                Text(
                                    text = log.message,
                                    fontSize = 13.sp,
                                    color = colors.ink
                                )
                            }
                        }
                        if (i < logs.size - 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.line)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 3: THIẾT BỊ & GHÉP NỐI
// =========================================================================
@Composable
fun DevicesTabContent(
    stations: List<Station>,
    isDemoMode: Boolean,
    brokerHost: String,
    brokerPort: String,
    onPairDevice: (String, String, Int) -> Boolean,
    onUnpairDevice: (Int) -> Unit,
    onSelectStation: (Int) -> Unit,
    onToggleDemo: (Boolean) -> Unit,
    onUpdateBroker: (String, String) -> Unit
) {
    val colors = WaterTheme.colors
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var maxMmInput by remember { mutableStateOf("400") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hostInput by remember { mutableStateOf(brokerHost) }
    var portInput by remember { mutableStateOf(brokerPort) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Quản lý thiết bị & Ghép nối",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )

        // 1. FORM GHÉP NỐI THIẾT BỊ MỚI
        WebCard(title = "Ghép nối thiết bị mới") {
            Text(
                text = "Mã thiết bị gồm 6 ký tự Hex in hoa (ví dụ: A3F9C2), được tạo từ địa chỉ MAC của ESP32.",
                fontSize = 12.sp,
                color = colors.muted
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(text = "Mã ghép nối (6 ký tự Hex)", fontSize = 13.sp, color = colors.muted)
            Spacer(modifier = Modifier.height(4.dp))
            WebTextInput(
                value = codeInput,
                onValueChange = { input ->
                    val filtered = input.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    codeInput = filtered
                    errorMessage = null
                },
                placeholder = "Ví dụ: A3F9C2",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(text = "Tên gợi nhớ trạm đo", fontSize = 13.sp, color = colors.muted)
            Spacer(modifier = Modifier.height(4.dp))
            WebTextInput(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    errorMessage = null
                },
                placeholder = "Ví dụ: Bể nước sân thượng",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(text = "Chiều cao bể / Dải đo tối đa (mm)", fontSize = 13.sp, color = colors.muted)
            Spacer(modifier = Modifier.height(4.dp))
            WebNumberInput(
                value = maxMmInput,
                onValueChange = { maxMmInput = it },
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = errorMessage ?: "", color = colors.alarm, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            WebButton(
                text = "Ghép nối thiết bị",
                isPrimary = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (codeInput.length != 6) {
                        errorMessage = "Mã phải có đúng 6 ký tự Hex (0-9, A-F)"
                        return@WebButton
                    }
                    val maxMm = maxMmInput.toIntOrNull() ?: 400
                    val ok = onPairDevice(codeInput, nameInput.trim(), maxMm)
                    if (!ok) {
                        errorMessage = "Mã trạm này đã được ghép nối trước đó!"
                    } else {
                        codeInput = ""
                        nameInput = ""
                        maxMmInput = "400"
                        errorMessage = null
                    }
                }
            )
        }

        // 2. DANH SÁCH THIẾT BỊ ĐÃ GHÉP
        WebCard(title = "Thiết bị đã ghép nối (${stations.size})") {
            if (stations.isEmpty()) {
                Text("Chưa có thiết bị nào. Hãy nhập mã ở trên để ghép nối.", fontSize = 13.sp, color = colors.muted)
            } else {
                stations.forEachIndexed { idx, st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectStation(idx) }
                        ) {
                            Text(text = st.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.ink)
                            Text(
                                text = "Mã: ${st.code} · ${st.place} · ${st.currentMm} mm",
                                fontSize = 12.sp,
                                color = colors.muted
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.waterSoft)
                                    .clickable { onSelectStation(idx) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Xem", fontSize = 12.sp, color = colors.water, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.alarmSoft)
                                    .clickable { onUnpairDevice(st.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Bỏ ghép", fontSize = 12.sp, color = colors.alarm, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (idx < stations.size - 1) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                    }
                }
            }
        }

        // 3. CÔNG TẮC CHẾ ĐỘ DEMO
        WebCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Chế độ Dữ liệu mẫu (Demo)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "Dùng 3 trạm mẫu để thử nghiệm tính năng khi chưa có mạch ESP32 thật.",
                        fontSize = 12.sp,
                        color = colors.muted
                    )
                }
                Switch(
                    checked = isDemoMode,
                    onCheckedChange = onToggleDemo
                )
            }
        }

        // 4. CẤU HÌNH MQTT BROKER
        WebCard(title = "Cấu hình MQTT Broker") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(2f)) {
                    Text(text = "Host Broker", fontSize = 12.sp, color = colors.muted)
                    Spacer(modifier = Modifier.height(4.dp))
                    WebTextInput(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Port", fontSize = 12.sp, color = colors.muted)
                    Spacer(modifier = Modifier.height(4.dp))
                    WebNumberInput(
                        value = portInput,
                        onValueChange = { portInput = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            WebButton(
                text = "Lưu cấu hình Broker",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onUpdateBroker(hostInput, portInput) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mặc định sử dụng HiveMQ Broker công cộng cổng 1883. Khi triển khai thực tế có thể đổi sang IP Broker riêng của bạn.",
                fontSize = 12.sp,
                color = colors.muted
            )
        }
    }
}

// =========================================================================
// CÁC COMPOSABLE PHỤ TRỢ (GIAO DIỆN THEO WEB)
// =========================================================================
@Composable
fun WebCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = WaterTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(12.dp))
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        content()
    }
}

@Composable
fun StationItemButton(
    station: Station,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = WaterTheme.colors
    val bg = if (isSelected) colors.waterSoft else colors.surface
    val borderCol = if (isSelected) colors.water else colors.line

    Column(
        modifier = Modifier
            .width(190.dp)
            .background(bg, RoundedCornerShape(8.dp))
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = station.name,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.ink,
                maxLines = 1
            )
            TagView(station = station)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${station.currentMm} mm · Mã: ${station.code}",
            fontSize = 12.sp,
            color = colors.muted,
            maxLines = 1
        )
    }
}

@Composable
fun TagView(station: Station) {
    val colors = WaterTheme.colors
    val f = station.info

    val (text, tagBg, textCol) = when {
        station.isOffline -> Triple("Mất kết nối", colors.warnSoft, colors.warn)
        f.kind == "alarm" -> Triple(
            if (station.isAcked) "Đã xác nhận" else "Báo động",
            colors.alarm,
            Color.White
        )
        f.kind == "warn" -> Triple("Theo dõi", colors.warnSoft, colors.warn)
        else -> Triple("Bình thường", colors.ok.copy(alpha = 0.18f), colors.ok)
    }

    Box(
        modifier = Modifier
            .background(tagBg, RoundedCornerShape(99.dp))
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textCol
        )
    }
}

@Composable
fun MetaBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = WaterTheme.colors
    Column(
        modifier = modifier
            .background(colors.bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, fontSize = 11.sp, color = colors.muted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.ink)
    }
}

@Composable
fun WebButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false
) {
    val colors = WaterTheme.colors
    val bg = if (isPrimary) colors.ink else colors.surface
    val borderCol = if (isPrimary) colors.ink else colors.line
    val textCol = if (isPrimary) colors.bg else colors.ink

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
            color = textCol
        )
    }
}

@Composable
fun WebNumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = WaterTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .background(colors.bg, RoundedCornerShape(8.dp))
            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontSize = 15.sp,
                color = colors.ink
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun WebTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier
) {
    val colors = WaterTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .background(colors.bg, RoundedCornerShape(8.dp))
            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(text = placeholder, color = colors.muted.copy(alpha = 0.6f), fontSize = 14.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontSize = 14.sp,
                color = colors.ink
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
