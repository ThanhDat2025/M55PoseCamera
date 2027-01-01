package com.m55posecamera.ai

import com.m55posecamera.camera.CameraExtensionType
import com.m55posecamera.camera.LensPreset

enum class SceneCategory(
    val displayName: String,
    val badge: String
) {
    PORTRAIT_SOLO("Chân dung 1 người", "Chân dung"),
    SELFIE_50MP("Selfie 50MP", "Selfie"),
    COUPLE_DUO("Cặp đôi (2 người)", "Cặp đôi"),
    GROUP_FRIENDS("Nhóm bạn (3+)", "Nhóm"),
    CAFE_INDOOR("Quán Cafe / Trong nhà", "Cafe"),
    STREET_URBAN("Đường phố / Kiến trúc", "Đường phố"),
    NATURE_BEACH("Thiên nhiên / Biển", "Thiên nhiên"),
    FOOD_FLATLAY("Đồ ăn & Bàn", "Đồ ăn"),
    NIGHT_LOWLIGHT("Chụp đêm / Ánh đèn", "Đêm")
}

enum class LightingCondition(val label: String) {
    LOW_LIGHT("Thiếu sáng"),
    BALANCED("Ánh sáng đẹp"),
    BRIGHT_HARSH("Sáng gắt / Ngược sáng")
}

/**
 * Each enum entry corresponds to a custom artistic vector overlay rendered on the viewfinder Canvas.
 */
enum class PoseSilhouetteType {
    SOLO_OVER_SHOULDER,
    SOLO_FULL_BODY_WALK,
    SOLO_LEAN_WALL,
    SOLO_HALF_BODY_CHIN,
    SOLO_LOW_ANGLE_HERO,
    CAFE_SITTING_CUP,
    CAFE_WINDOW_PROFILE,
    SELFIE_45_GLOW,
    SELFIE_HAND_CHEEK,
    SELFIE_HALF_FACE_ART,
    COUPLE_HAND_WALK,
    COUPLE_SHOULDER_LEAN,
    COUPLE_FACE_TO_FACE,
    GROUP_TRIANGLE_3,
    GROUP_CASUAL_ROW,
    STREET_LEADING_LINES,
    NATURE_HORIZON_THIRD,
    FOOD_FLATLAY_TOP,
    NIGHT_BOKEH_PORTRAIT
}

data class PoseTemplate(
    val id: String,
    val name: String,
    val category: SceneCategory,
    val silhouetteType: PoseSilhouetteType,
    val subjectTip: String,
    val photographerTip: String,
    val recommendedLens: LensPreset,
    val recommendedExtension: CameraExtensionType,
    val minPeople: Int,
    val maxPeople: Int,
    val tags: Set<String> = emptySet()
)

data class SceneAnalysisResult(
    val detectedCategory: SceneCategory = SceneCategory.PORTRAIT_SOLO,
    val sceneDisplayName: String = "Đang quét khung cảnh...",
    val peopleCount: Int = 0,
    val lightingCondition: LightingCondition = LightingCondition.BALANCED,
    val averageLuma: Float = 120f,
    val rawLabels: List<String> = emptyList(),
    val recommendedPoses: List<PoseTemplate> = PoseTemplateCatalog.allPoses.take(6),
    val suggestedExtension: CameraExtensionType? = null,
    val suggestedLens: LensPreset? = null,
    val aiTip: String = "Đưa camera vào khung cảnh để AI gợi ý dáng chụp",
    val inferenceTimeMs: Long = 0L
)
