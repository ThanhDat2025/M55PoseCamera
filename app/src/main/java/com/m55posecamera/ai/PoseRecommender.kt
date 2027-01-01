package com.m55posecamera.ai

import com.m55posecamera.camera.CameraExtensionType
import com.m55posecamera.camera.LensPreset

/**
 * Offline recommendation engine that fuses ML Kit face counts, scene labels,
 * camera facing (Front 50MP vs Rear 50MP OIS), and frame luminance with temporal smoothing
 * so suggestions stay responsive yet never flicker.
 */
class PoseRecommender {

    private val categoryHistory = ArrayDeque<SceneCategory>()
    private val maxHistorySize = 4

    fun evaluate(
        isFrontCamera: Boolean,
        peopleCount: Int,
        largestFaceAreaRatio: Float,
        labels: List<String>,
        averageLuma: Float,
        inferenceTimeMs: Long
    ): SceneAnalysisResult {
        val normalizedLabels = labels.map { it.lowercase() }

        val lighting = when {
            averageLuma < 52f -> LightingCondition.LOW_LIGHT
            averageLuma > 205f -> LightingCondition.BRIGHT_HARSH
            else -> LightingCondition.BALANCED
        }

        val rawCategory = classifyCategory(
            isFrontCamera = isFrontCamera,
            peopleCount = peopleCount,
            labels = normalizedLabels,
            lighting = lighting
        )

        // Temporal smoothing (majority vote over last 4 samples) to prevent UI flicker
        categoryHistory.addLast(rawCategory)
        if (categoryHistory.size > maxHistorySize) {
            categoryHistory.removeFirst()
        }
        val stableCategory = categoryHistory
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: rawCategory

        // Rank all poses by contextual relevance
        val rankedPoses = PoseTemplateCatalog.allPoses
            .sortedByDescending { pose ->
                scorePose(
                    pose = pose,
                    category = stableCategory,
                    isFrontCamera = isFrontCamera,
                    peopleCount = peopleCount,
                    largestFaceAreaRatio = largestFaceAreaRatio,
                    labels = normalizedLabels,
                    lighting = lighting
                )
            }
            .take(6)

        val suggestedExtension = when {
            lighting == LightingCondition.LOW_LIGHT -> CameraExtensionType.NIGHT
            lighting == LightingCondition.BRIGHT_HARSH -> CameraExtensionType.HDR
            stableCategory == SceneCategory.PORTRAIT_SOLO ||
                stableCategory == SceneCategory.COUPLE_DUO -> CameraExtensionType.BOKEH
            stableCategory == SceneCategory.SELFIE_50MP -> CameraExtensionType.FACE_RETOUCH
            stableCategory == SceneCategory.NATURE_BEACH ||
                stableCategory == SceneCategory.STREET_URBAN -> CameraExtensionType.HDR
            else -> CameraExtensionType.AUTO
        }

        val suggestedLens = when {
            isFrontCamera -> LensPreset.FRONT_50MP
            stableCategory == SceneCategory.NATURE_BEACH ||
                stableCategory == SceneCategory.STREET_URBAN -> LensPreset.ULTRA_WIDE
            stableCategory == SceneCategory.PORTRAIT_SOLO && largestFaceAreaRatio > 0.045f -> LensPreset.PORTRAIT_2X
            else -> LensPreset.MAIN_1X
        }

        val sceneSummary = buildString {
            append(stableCategory.badge)
            if (peopleCount > 0) {
                append(" • ")
                append(if (peopleCount == 1) "1 người" else "$peopleCount người")
            }
            append(" • ")
            append(lighting.label)
        }

        val aiTip = when {
            lighting == LightingCondition.LOW_LIGHT ->
                "Ánh sáng yếu — Nên bật Chế độ Đêm & giữ vững OIS trên M55 5G"
            lighting == LightingCondition.BRIGHT_HARSH ->
                "Ánh sáng mạnh — Bật HDR để giữ chi tiết bầu trời và gương mặt"
            isFrontCamera ->
                "Camera trước 50MP — Chọn dáng Selfie bên dưới để căn góc mặt đẹp nhất"
            peopleCount >= 3 ->
                "Phát hiện nhóm $peopleCount người — Thử đội hình tam giác để ảnh cân đối"
            peopleCount == 2 ->
                "Phát hiện 2 người — Gợi ý dáng cặp đôi tự nhiên & xóa phông 2x"
            peopleCount == 1 && stableCategory == SceneCategory.CAFE_INDOOR ->
                "Khung cảnh quán Cafe — Thử dáng ngồi cầm ly hoặc góc nghiêng cửa sổ"
            peopleCount == 1 ->
                "Phát hiện chân dung 1 người — Chọn mẫu dáng để căn bố cục chuẩn tỉ lệ"
            stableCategory == SceneCategory.FOOD_FLATLAY ->
                "Phát hiện đồ ăn/bàn — Gợi ý góc chụp Flatlay 90° bằng ống 50MP OIS"
            stableCategory == SceneCategory.NATURE_BEACH ->
                "Cảnh thiên nhiên — Căn đường chân trời 1/3 và cân bằng thước xanh"
            stableCategory == SceneCategory.STREET_URBAN ->
                "Cảnh đường phố/kiến trúc — Tận dụng đường dẫn và ống 0.6x siêu rộng"
            else ->
                "Đưa máy vào khung cảnh hoặc chủ thể để nhận gợi ý dáng chụp tối ưu"
        }

        return SceneAnalysisResult(
            detectedCategory = stableCategory,
            sceneDisplayName = sceneSummary,
            peopleCount = peopleCount,
            lightingCondition = lighting,
            averageLuma = averageLuma,
            rawLabels = labels.take(5),
            recommendedPoses = rankedPoses,
            suggestedExtension = suggestedExtension,
            suggestedLens = suggestedLens,
            aiTip = aiTip,
            inferenceTimeMs = inferenceTimeMs
        )
    }

    fun resetHistory() {
        categoryHistory.clear()
    }

    private fun classifyCategory(
        isFrontCamera: Boolean,
        peopleCount: Int,
        labels: List<String>,
        lighting: LightingCondition
    ): SceneCategory {
        if (isFrontCamera) return SceneCategory.SELFIE_50MP

        val hasFood = labels.any { it in FOOD_KEYWORDS }
        val hasCafe = labels.any { it in CAFE_KEYWORDS }
        val hasNature = labels.any { it in NATURE_KEYWORDS }
        val hasStreet = labels.any { it in STREET_KEYWORDS }

        if (lighting == LightingCondition.LOW_LIGHT && peopleCount <= 2) {
            return SceneCategory.NIGHT_LOWLIGHT
        }
        if (peopleCount >= 3) return SceneCategory.GROUP_FRIENDS
        if (peopleCount == 2) return SceneCategory.COUPLE_DUO

        if (peopleCount == 1) {
            return when {
                hasCafe -> SceneCategory.CAFE_INDOOR
                else -> SceneCategory.PORTRAIT_SOLO
            }
        }

        // 0 faces detected -> classify pure environment / scene
        return when {
            hasFood -> SceneCategory.FOOD_FLATLAY
            hasCafe -> SceneCategory.CAFE_INDOOR
            hasNature -> SceneCategory.NATURE_BEACH
            hasStreet -> SceneCategory.STREET_URBAN
            else -> SceneCategory.PORTRAIT_SOLO
        }
    }

    private fun scorePose(
        pose: PoseTemplate,
        category: SceneCategory,
        isFrontCamera: Boolean,
        peopleCount: Int,
        largestFaceAreaRatio: Float,
        labels: List<String>,
        lighting: LightingCondition
    ): Int {
        var score = 0

        if (pose.category == category) score += 60

        // Facing match
        if (isFrontCamera) {
            score += if (pose.recommendedLens == LensPreset.FRONT_50MP) 50 else -40
        } else {
            if (pose.recommendedLens == LensPreset.FRONT_50MP) score -= 50
        }

        // People count match
        if (peopleCount in pose.minPeople..pose.maxPeople) {
            score += 35
        } else if (peopleCount > 0 && pose.maxPeople == 0) {
            score -= 25
        }

        // Close-up vs Full-body framing cue
        if (peopleCount == 1 && !isFrontCamera) {
            val isCloseUp = largestFaceAreaRatio > 0.045f
            if (isCloseUp && ("halfbody" in pose.tags || "closeup" in pose.tags || "portrait" in pose.tags)) {
                score += 18
            }
            if (!isCloseUp && ("fullbody" in pose.tags || "tall" in pose.tags)) {
                score += 18
            }
        }

        // Lighting synergy
        if (lighting == LightingCondition.LOW_LIGHT && pose.category == SceneCategory.NIGHT_LOWLIGHT) {
            score += 40
        }

        // Semantic tag overlap with ML Kit labels
        val tagMatches = pose.tags.count { tag -> labels.any { lbl -> lbl.contains(tag) } }
        score += tagMatches * 10

        return score
    }

    companion object {
        private val FOOD_KEYWORDS = setOf(
            "food", "dish", "meal", "cuisine", "tableware", "plate", "drink",
            "fast food", "dessert", "cake", "bread", "fruit", "snack", "lunch", "dinner"
        )
        private val CAFE_KEYWORDS = setOf(
            "coffee", "cup", "mug", "cafe", "table", "chair", "furniture",
            "room", "interior", "couch", "desk", "glass", "restaurant", "lamp"
        )
        private val NATURE_KEYWORDS = setOf(
            "sky", "cloud", "tree", "plant", "flower", "grass", "beach", "sea",
            "ocean", "water", "mountain", "forest", "garden", "park", "sunset", "sun", "nature"
        )
        private val STREET_KEYWORDS = setOf(
            "street", "road", "building", "architecture", "city", "car", "vehicle",
            "bridge", "tower", "asphalt", "urban", "skyscraper", "wall", "alley"
        )
    }
}
