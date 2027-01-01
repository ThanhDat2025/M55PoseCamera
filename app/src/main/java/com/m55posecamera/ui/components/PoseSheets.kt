package com.m55posecamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.m55posecamera.ai.PoseTemplate
import com.m55posecamera.ai.PoseTemplateCatalog
import com.m55posecamera.ai.SceneCategory
import com.m55posecamera.camera.DeviceCameraDiagnostics
import com.m55posecamera.camera.M55HardwareInspector
import com.m55posecamera.ui.overlay.PoseThumbnailCanvas
import com.m55posecamera.ui.theme.AccentCyan
import com.m55posecamera.ui.theme.AccentEmerald
import com.m55posecamera.ui.theme.AccentGold
import com.m55posecamera.ui.theme.SurfaceDark
import com.m55posecamera.ui.theme.SurfaceElevated
import com.m55posecamera.ui.theme.TextPrimary
import com.m55posecamera.ui.theme.TextSecondary

/**
 * Full categorized pose & framing library sheet (19 curated templates, 100% offline).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoseLibrarySheet(
    selectedPoseId: String?,
    detectedCategory: SceneCategory,
    onSelectPose: (PoseTemplate, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeCategory by remember { mutableStateOf<SceneCategory?>(null) }

    val displayedPoses = remember(activeCategory) {
        if (activeCategory == null) PoseTemplateCatalog.allPoses
        else PoseTemplateCatalog.byCategory(activeCategory!!)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Thư viện dáng chụp (${PoseTemplateCatalog.allPoses.size} mẫu)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "AI đang nhận diện cảnh: ${detectedCategory.displayName}",
                fontSize = 12.sp,
                color = AccentGold,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            // Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryFilterChip(
                    label = "Tất cả",
                    isSelected = activeCategory == null,
                    onClick = { activeCategory = null }
                )
                SceneCategory.entries.forEach { category ->
                    CategoryFilterChip(
                        label = category.badge,
                        isSelected = activeCategory == category,
                        onClick = { activeCategory = category }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedPoses, key = { it.id }) { pose ->
                    val isSelected = pose.id == selectedPoseId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) AccentGold.copy(alpha = 0.16f)
                                else SurfaceElevated
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) AccentGold else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelectPose(pose, false)
                                onDismiss()
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(4.dp)
                        ) {
                            PoseThumbnailCanvas(
                                silhouetteType = pose.silhouetteType,
                                isSelected = isSelected,
                                modifier = Modifier.matchParentSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = pose.name,
                                    color = if (isSelected) AccentGold else TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${pose.recommendedLens.label} • ${pose.recommendedExtension.shortLabel}",
                                        color = AccentCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Mẫu: ${pose.subjectTip}",
                                color = TextPrimary.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Máy M55: ${pose.photographerTip}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Áp dụng dáng + thông số M55 khuyên dùng →",
                                color = AccentGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    onSelectPose(pose, true)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) AccentGold else SurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.Black else TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Live hardware capability diagnostics modal displaying exact Camera2 & Samsung CameraX Extension
 * metrics discovered on the device (Samsung Galaxy M55 5G).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareDiagnosticsSheet(
    diagnostics: DeviceCameraDiagnostics,
    aiInferenceMs: Long,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Chẩn đoán phần cứng Camera",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AccentGold
            )
            Text(
                text = "Thông số thực tế đọc trực tiếp từ Camera2 HAL & CameraX Extensions trên thiết bị này.",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            DiagnosticRow("Thiết bị", diagnostics.deviceModel)
            DiagnosticRow("Vi xử lý (SoC)", diagnostics.socName)
            DiagnosticRow("Camera ID đang dùng", "#${diagnostics.activeCameraId} (Sau: ${diagnostics.availableBackCameraCount} • Trước: ${diagnostics.availableFrontCameraCount})")
            DiagnosticRow("Camera2 Hardware Level", diagnostics.hardwareLevel)
            DiagnosticRow("Độ phân giải ảnh tĩnh tối đa", "${diagnostics.maxStillResolution} (~${diagnostics.maxMegapixels} MP)")
            DiagnosticRow(
                "Chống rung quang học (OIS)",
                if (diagnostics.oisSupported) "CÓ — Đã kích hoạt cho ảnh tĩnh" else "Không có trên ống kính này",
                highlight = diagnostics.oisSupported
            )
            DiagnosticRow(
                "Zero-Shutter Lag (ZSL)",
                if (diagnostics.zslSupported) "Hỗ trợ chụp siêu tốc không trễ" else "Dùng chế độ Max Quality",
                highlight = diagnostics.zslSupported
            )
            DiagnosticRow(
                "Điều khiển Pro cảm biến (ISO/Shutter)",
                if (diagnostics.manualSensorSupported) {
                    val iso = diagnostics.isoRange?.let { "ISO ${it.first}–${it.last}" } ?: ""
                    val exp = diagnostics.exposureTimeRangeNs?.let {
                        "${M55HardwareInspector.formatShutterSpeed(it.first)}–${M55HardwareInspector.formatShutterSpeed(it.last)}"
                    } ?: ""
                    "Mở khóa ($iso • $exp)"
                } else {
                    "Bị firmware giới hạn (dùng EV + WB + Extensions)"
                },
                highlight = diagnostics.manualSensorSupported
            )
            DiagnosticRow(
                "Dải Zoom phần cứng",
                String.format("%.2fx – %.1fx", diagnostics.minZoomRatio, diagnostics.maxZoomRatio)
            )
            DiagnosticRow(
                "Samsung CameraX Extensions khả dụng",
                diagnostics.availableExtensions.joinToString(", ") { it.shortLabel },
                highlight = diagnostics.availableExtensions.size > 1
            )
            DiagnosticRow(
                "Tốc độ AI phân tích khung cảnh (Offline)",
                if (aiInferenceMs > 0) "${aiInferenceMs} ms / khung (chạy nền, giữ preview 60fps)" else "Đang khởi động..."
            )
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.46f)
        )
        Text(
            text = value,
            color = if (highlight) AccentEmerald else TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.54f)
        )
    }
}
