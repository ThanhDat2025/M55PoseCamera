package com.m55posecamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m55posecamera.camera.DeviceCameraDiagnostics
import com.m55posecamera.camera.M55HardwareInspector
import com.m55posecamera.camera.ProCameraSettings
import com.m55posecamera.camera.WhiteBalancePreset
import com.m55posecamera.ui.theme.AccentEmerald
import com.m55posecamera.ui.theme.AccentGold
import com.m55posecamera.ui.theme.SurfaceDark
import com.m55posecamera.ui.theme.SurfaceElevated
import com.m55posecamera.ui.theme.TextPrimary
import com.m55posecamera.ui.theme.TextSecondary
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

private enum class ProControlTab(val label: String) {
    EV("EV"),
    ISO("ISO"),
    SHUTTER("Tốc độ"),
    FOCUS("Lấy nét"),
    WB("WB")
}

/**
 * Compact, tactile Pro Mode deck dynamically tailored to the hardware limits reported
 * by the Galaxy M55 5G's Camera2 characteristics.
 */
@Composable
fun ProControlsPanel(
    settings: ProCameraSettings,
    diagnostics: DeviceCameraDiagnostics,
    onSettingsChanged: (ProCameraSettings) -> Unit,
    onResetPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(ProControlTab.EV) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark.copy(alpha = 0.88f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Tab selector row + OIS + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProControlTab.entries.forEach { tab ->
                    val isSelected = tab == activeTab
                    val subtitle = when (tab) {
                        ProControlTab.EV -> String.format("%+.1f", settings.evIndex * diagnostics.evStep)
                        ProControlTab.ISO -> settings.manualIso?.toString() ?: "Auto"
                        ProControlTab.SHUTTER -> settings.manualExposureNs?.let {
                            M55HardwareInspector.formatShutterSpeed(it)
                        } ?: "Auto"
                        ProControlTab.FOCUS -> settings.manualFocusDistance?.let {
                            if (it <= 0.05f) "∞" else String.format("%.1fd", it)
                        } ?: "AF"
                        ProControlTab.WB -> settings.whiteBalance.label
                    }

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) AccentGold.copy(alpha = 0.22f)
                                else SurfaceElevated.copy(alpha = 0.7f)
                            )
                            .clickable { activeTab = tab }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            color = if (isSelected) AccentGold else TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = subtitle,
                            color = if (isSelected) TextPrimary else TextPrimary.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // OIS quick toggle if hardware supports OIS
            if (diagnostics.oisSupported) {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (settings.oisEnabled) AccentEmerald.copy(alpha = 0.22f)
                            else SurfaceElevated
                        )
                        .clickable {
                            onSettingsChanged(settings.copy(oisEnabled = !settings.oisEnabled))
                        }
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (settings.oisEnabled) "OIS ON" else "OIS OFF",
                        color = if (settings.oisEnabled) AccentEmerald else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceElevated)
                    .clickable { onResetPro() }
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Reset",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Active slider or preset chips
        when (activeTab) {
            ProControlTab.EV -> {
                val minEv = diagnostics.evRange.first
                val maxEv = diagnostics.evRange.last
                if (minEv < maxEv) {
                    val isAutoExposureActive = settings.manualIso == null && settings.manualExposureNs == null
                    if (!isAutoExposureActive) {
                        Text(
                            text = "Đang dùng ISO/Tốc độ thủ công — chuyển về Auto để chỉnh bù sáng EV.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Tối", color = TextSecondary, fontSize = 11.sp)
                            Slider(
                                value = settings.evIndex.toFloat().coerceIn(minEv.toFloat(), maxEv.toFloat()),
                                onValueChange = {
                                    onSettingsChanged(settings.copy(evIndex = it.roundToInt()))
                                },
                                valueRange = minEv.toFloat()..maxEv.toFloat(),
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentGold,
                                    activeTrackColor = AccentGold
                                )
                            )
                            Text("Sáng", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                } else {
                    Text("Ống kính này không hỗ trợ bù sáng EV.", color = TextSecondary, fontSize = 11.sp)
                }
            }

            ProControlTab.ISO -> {
                val isoRange = diagnostics.isoRange
                if (diagnostics.manualSensorSupported && isoRange != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoChip(isAuto = settings.manualIso == null) {
                            onSettingsChanged(settings.copy(manualIso = null))
                        }
                        val currentIso = (settings.manualIso ?: isoRange.first).toFloat()
                        Slider(
                            value = currentIso.coerceIn(isoRange.first.toFloat(), isoRange.last.toFloat()),
                            onValueChange = { value ->
                                val stepped = ((value / 25f).roundToInt() * 25)
                                    .coerceIn(isoRange.first, isoRange.last)
                                onSettingsChanged(settings.copy(manualIso = stepped))
                            },
                            valueRange = isoRange.first.toFloat()..isoRange.last.toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentGold,
                                activeTrackColor = AccentGold
                            )
                        )
                        Text(
                            text = "${isoRange.last}",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                } else {
                    Text(
                        text = "Firmware ống kính này khóa ISO thủ công (Camera2 Limited). Dùng EV để chỉnh sáng.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            ProControlTab.SHUTTER -> {
                val expRange = diagnostics.exposureTimeRangeNs
                if (diagnostics.manualSensorSupported && expRange != null) {
                    // Logarithmic slider from fast shutter (1/4000s) to slow shutter (up to 1s for handheld OIS)
                    val minNs = expRange.first.coerceAtLeast(100_000L).toDouble()
                    val maxNs = expRange.last.coerceAtMost(2_000_000_000L).toDouble()
                    val logMin = ln(minNs)
                    val logMax = ln(maxNs.coerceAtLeast(minNs + 1.0))
                    val currentNs = (settings.manualExposureNs ?: 16_666_666L).toDouble()
                        .coerceIn(minNs, maxNs)
                    val normalized = ((ln(currentNs) - logMin) / (logMax - logMin)).toFloat()
                        .coerceIn(0f, 1f)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoChip(isAuto = settings.manualExposureNs == null) {
                            onSettingsChanged(settings.copy(manualExposureNs = null))
                        }
                        Slider(
                            value = normalized,
                            onValueChange = { frac ->
                                val ns = exp(logMin + frac * (logMax - logMin)).toLong()
                                    .coerceIn(expRange.first, expRange.last)
                                onSettingsChanged(settings.copy(manualExposureNs = ns))
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentGold,
                                activeTrackColor = AccentGold
                            )
                        )
                        Text(
                            text = M55HardwareInspector.formatShutterSpeed(maxNs.toLong()),
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                } else {
                    Text(
                        text = "Firmware ống kính này khóa tốc độ màn trập thủ công. Hãy dùng EV hoặc chế độ Đêm/ZSL.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            ProControlTab.FOCUS -> {
                if (diagnostics.supportsManualFocus) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AutoChip(isAuto = settings.manualFocusDistance == null, label = "AF") {
                            onSettingsChanged(settings.copy(manualFocusDistance = null))
                        }
                        Text("∞", color = TextSecondary, fontSize = 12.sp)
                        Slider(
                            value = (settings.manualFocusDistance ?: 0f)
                                .coerceIn(0f, diagnostics.minFocusDistance),
                            onValueChange = { dist ->
                                onSettingsChanged(settings.copy(manualFocusDistance = dist))
                            },
                            valueRange = 0f..diagnostics.minFocusDistance,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = AccentGold,
                                activeTrackColor = AccentGold
                            )
                        )
                        Text("Gần", color = TextSecondary, fontSize = 10.sp)
                    }
                } else {
                    Text(
                        text = "Ống kính cố định tiêu cự (Fixed Focus, ví dụ camera trước) — không có lấy nét tay.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            ProControlTab.WB -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WhiteBalancePreset.entries.forEach { wb ->
                        val selected = wb == settings.whiteBalance
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) AccentGold else SurfaceElevated
                                )
                                .clickable {
                                    onSettingsChanged(settings.copy(whiteBalance = wb))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = wb.label,
                                color = if (selected) Color.Black else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoChip(
    isAuto: Boolean,
    label: String = "Auto",
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isAuto) AccentGold else SurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (isAuto) Color.Black else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
