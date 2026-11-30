package com.hiep018.mucnuoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiep018.mucnuoc.domain.model.Station
import com.hiep018.mucnuoc.ui.theme.WaterTheme

@Composable
fun AlertBanner(
    stationsInAlarm: List<Station>,
    onAcknowledge: (Station) -> Unit,
    modifier: Modifier = Modifier
) {
    val unackedAlarm = stationsInAlarm.firstOrNull { it.info.kind == "alarm" && !it.isAcked } ?: return
    val colors = WaterTheme.colors
    val info = unackedAlarm.info
    val dirText = if (info.dir == "high") "nước đang quá cao" else "nước đang quá thấp"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .background(colors.alarmSoft, RoundedCornerShape(10.dp))
            .border(2.dp, colors.alarm, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "${unackedAlarm.name}: $dirText (${unackedAlarm.currentMm} mm)",
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Còi và đèn tại trạm đang bật. Gửi tin cho người phụ trách khu vực.",
                    color = colors.muted,
                    fontSize = 13.sp
                )
            }

            // Button "Xác nhận và tắt còi" (.primary button)
            androidx.compose.material3.Button(
                onClick = { onAcknowledge(unackedAlarm) },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = colors.ink,
                    contentColor = colors.bg
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Xác nhận và tắt còi",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }
    }
}
