package com.m55posecamera.ai

import com.m55posecamera.camera.CameraExtensionType
import com.m55posecamera.camera.LensPreset

/**
 * Curated offline pose & composition library crafted specifically for Galaxy M55 5G photography
 * (50MP OIS Main, 50MP Front Selfie, 8MP Ultra-Wide, 2x Portrait Crop).
 */
object PoseTemplateCatalog {

    val allPoses: List<PoseTemplate> = listOf(
        // === CHÂN DUNG 1 NGƯỜI (SOLO PORTRAIT) ===
        PoseTemplate(
            id = "solo_full_walk",
            name = "Bước đi hack dáng",
            category = SceneCategory.PORTRAIT_SOLO,
            silhouetteType = PoseSilhouetteType.SOLO_FULL_BODY_WALK,
            subjectTip = "Bước nhẹ 1 chân lên trước, mắt nhìn sang ngang hoặc hơi ngoái lại, thả lỏng 2 tay.",
            photographerTip = "Đặt chân mẫu sát mép dưới khung hình, dùng 1x 50MP OIS hoặc ZSL bắt chuyển động.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("street", "outdoor", "fullbody", "fashion")
        ),
        PoseTemplate(
            id = "solo_over_shoulder",
            name = "Nghiêng vai ngoái nhìn",
            category = SceneCategory.PORTRAIT_SOLO,
            silhouetteType = PoseSilhouetteType.SOLO_OVER_SHOULDER,
            subjectTip = "Đứng xoay lưng 3/4, hạ nhẹ vai gần máy xuống và quay mặt nhìn qua vai về ống kính.",
            photographerTip = "Chuyển 2x Chân dung + Bokeh để làm nổi bật đường nét gương mặt và bờ vai.",
            recommendedLens = LensPreset.PORTRAIT_2X,
            recommendedExtension = CameraExtensionType.BOKEH,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("portrait", "halfbody", "elegant")
        ),
        PoseTemplate(
            id = "solo_lean_wall",
            name = "Dựa tường chéo chân",
            category = SceneCategory.PORTRAIT_SOLO,
            silhouetteType = PoseSilhouetteType.SOLO_LEAN_WALL,
            subjectTip = "Tựa vai hoặc lưng vào tường, bắt chéo chân ngoài lên trước, một tay bỏ túi hoặc chạm tóc.",
            photographerTip = "Giữ máy thẳng cân bằng chân trời (màu xanh), dùng ống 1x 50MP lấy trọn dáng.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.AUTO,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("wall", "street", "building", "fullbody")
        ),
        PoseTemplate(
            id = "solo_half_chin",
            name = "Bán thân chống cằm",
            category = SceneCategory.PORTRAIT_SOLO,
            silhouetteType = PoseSilhouetteType.SOLO_HALF_BODY_CHIN,
            subjectTip = "Nghiêng người 30°, khẽ chạm ngón tay vào cằm hoặc má, giữ ánh mắt mềm tự nhiên.",
            photographerTip = "Dùng 2x Chân dung + Bokeh, lấy nét vào mắt gần máy nhất.",
            recommendedLens = LensPreset.PORTRAIT_2X,
            recommendedExtension = CameraExtensionType.BOKEH,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("portrait", "closeup", "indoor")
        ),
        PoseTemplate(
            id = "solo_low_hero",
            name = "Góc thấp tôn chiều cao",
            category = SceneCategory.PORTRAIT_SOLO,
            silhouetteType = PoseSilhouetteType.SOLO_LOW_ANGLE_HERO,
            subjectTip = "Đưa một chân về phía camera, hơi ngẩng cằm, để bầu trời hoặc kiến trúc làm nền phía sau.",
            photographerTip = "Hạ thấp M55 5G ngang hông và dùng 0.6x góc siêu rộng 123° để kéo dài đôi chân!",
            recommendedLens = LensPreset.ULTRA_WIDE,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("sky", "outdoor", "architecture", "tall")
        ),

        // === QUÁN CAFE / TRONG NHÀ ===
        PoseTemplate(
            id = "cafe_sitting_cup",
            name = "Ngồi cafe cầm ly",
            category = SceneCategory.CAFE_INDOOR,
            silhouetteType = PoseSilhouetteType.CAFE_SITTING_CUP,
            subjectTip = "Ngồi hơi nghiêng về mép ghế, 2 tay nâng nhẹ ly nước, nhìn chếch ra cửa sổ hoặc cười nhẹ.",
            photographerTip = "Bật 2x Chân dung hoặc 1x OIS, lấy cả bàn nước tiền cảnh tạo chiều sâu.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.BOKEH,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("cafe", "coffee", "indoor", "table", "chair")
        ),
        PoseTemplate(
            id = "cafe_window_profile",
            name = "Góc nghiêng bên cửa sổ",
            category = SceneCategory.CAFE_INDOOR,
            silhouetteType = PoseSilhouetteType.CAFE_WINDOW_PROFILE,
            subjectTip = "Xoay góc mặt nghiêng đón ánh sáng cửa sổ, chống khuỷu tay lên bàn và thả lỏng vai.",
            photographerTip = "Giảm EV nhẹ (-0.3 đến -0.7) trong chế độ Pro để ánh sáng cửa sổ có chiều sâu nghệ thuật.",
            recommendedLens = LensPreset.PORTRAIT_2X,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("window", "indoor", "cafe", "moody")
        ),

        // === SELFIE 50MP (CAMERA TRƯỚC M55 5G) ===
        PoseTemplate(
            id = "selfie_45_glow",
            name = "Selfie 50MP góc 45°",
            category = SceneCategory.SELFIE_50MP,
            silhouetteType = PoseSilhouetteType.SELFIE_45_GLOW,
            subjectTip = "Đưa máy cao hơn tầm mắt 15°, xoay nhẹ góc mặt đẹp nhất về nguồn sáng tự nhiên.",
            photographerTip = "Tận dụng cảm biến trước 50MP của M55 5G, bật HDR nếu ngược sáng phía sau.",
            recommendedLens = LensPreset.FRONT_50MP,
            recommendedExtension = CameraExtensionType.FACE_RETOUCH,
            minPeople = 1,
            maxPeople = 2,
            tags = setOf("selfie", "front", "portrait")
        ),
        PoseTemplate(
            id = "selfie_hand_cheek",
            name = "Selfie tay chạm má",
            category = SceneCategory.SELFIE_50MP,
            silhouetteType = PoseSilhouetteType.SELFIE_HAND_CHEEK,
            subjectTip = "Khẽ áp mu bàn tay hoặc 2 ngón tay sát má/cằm để tạo điểm nhấn thon gọn gương mặt.",
            photographerTip = "Giữ tay cầm M55 vững, bật Bokeh hoặc Làm đẹp cho ảnh chân dung sắc nét.",
            recommendedLens = LensPreset.FRONT_50MP,
            recommendedExtension = CameraExtensionType.BOKEH,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("selfie", "front", "cute")
        ),
        PoseTemplate(
            id = "selfie_half_art",
            name = "Selfie nửa mặt nghệ thuật",
            category = SceneCategory.SELFIE_50MP,
            silhouetteType = PoseSilhouetteType.SELFIE_HALF_FACE_ART,
            subjectTip = "Đặt khuôn mặt lệch về 1/3 khung hình, để phần còn lại khoe khung cảnh hoặc ánh nắng.",
            photographerTip = "Bật lưới 3x3 và đặt mắt nằm đúng điểm giao đường 1/3 phía trên.",
            recommendedLens = LensPreset.FRONT_50MP,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 1,
            maxPeople = 1,
            tags = setOf("selfie", "front", "art", "aesthetic")
        ),

        // === CẶP ĐÔI (2 NGƯỜI) ===
        PoseTemplate(
            id = "couple_hand_walk",
            name = "Nắm tay bước đi",
            category = SceneCategory.COUPLE_DUO,
            silhouetteType = PoseSilhouetteType.COUPLE_HAND_WALK,
            subjectTip = "Hai người nắm tay cùng bước chậm, quay sang cười nói tự nhiên thay vì nhìn thẳng máy.",
            photographerTip = "Bật ZSL Siêu tốc trên M55 5G để bắt trọn khoảnh khắc tự nhiên không bị nhòe.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.AUTO,
            minPeople = 2,
            maxPeople = 2,
            tags = setOf("couple", "outdoor", "street", "walk")
        ),
        PoseTemplate(
            id = "couple_shoulder_lean",
            name = "Tựa vai ngọt ngào",
            category = SceneCategory.COUPLE_DUO,
            silhouetteType = PoseSilhouetteType.COUPLE_SHOULDER_LEAN,
            subjectTip = "Một người đứng/ngồi thẳng, người còn lại nghiêng đầu tựa nhẹ lên vai, 2 đầu gần nhau tạo tam giác ấm áp.",
            photographerTip = "Dùng 2x Chân dung + Bokeh để xóa phông hậu cảnh thật mượt.",
            recommendedLens = LensPreset.PORTRAIT_2X,
            recommendedExtension = CameraExtensionType.BOKEH,
            minPeople = 2,
            maxPeople = 2,
            tags = setOf("couple", "romantic", "portrait")
        ),
        PoseTemplate(
            id = "couple_face_to_face",
            name = "Đối diện nhìn nhau",
            category = SceneCategory.COUPLE_DUO,
            silhouetteType = PoseSilhouetteType.COUPLE_FACE_TO_FACE,
            subjectTip = "Đứng đối diện cách nhau nửa bước chân, hơi nghiêng người vào nhau và giữ ánh nhìn tự nhiên.",
            photographerTip = "Canh cả 2 người cân xứng ở hai trục 1/3 trái & phải khung hình.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 2,
            maxPeople = 2,
            tags = setOf("couple", "sunset", "beach", "street")
        ),

        // === NHÓM BẠN (3+ NGƯỜI) ===
        PoseTemplate(
            id = "group_triangle",
            name = "Nhóm đội hình tam giác",
            category = SceneCategory.GROUP_FRIENDS,
            silhouetteType = PoseSilhouetteType.GROUP_TRIANGLE_3,
            subjectTip = "Người cao đứng trung tâm hoặc phía sau, người thấp hơi ngồi/nghiêng về giữa tạo bố cục kim tự tháp.",
            photographerTip = "Dùng 1x hoặc 0.6x góc rộng, giữ máy cân bằng để người ở mép khung không bị méo.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 3,
            maxPeople = 10,
            tags = setOf("group", "friends", "family")
        ),
        PoseTemplate(
            id = "group_casual_row",
            name = "Nhóm dáng tự nhiên",
            category = SceneCategory.GROUP_FRIENDS,
            silhouetteType = PoseSilhouetteType.GROUP_CASUAL_ROW,
            subjectTip = "Mỗi người xoay vai nhẹ vào giữa nhóm, khoác vai hoặc nghiêng đầu tạo cảm giác gắn kết.",
            photographerTip = "Bật 1x 50MP HQ để mọi gương mặt trong nhóm đều cực kỳ sắc nét khi phóng to.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.AUTO,
            minPeople = 3,
            maxPeople = 10,
            tags = setOf("group", "friends", "travel")
        ),

        // === KHUNG CẢNH / ĐƯỜNG PHỐ / THIÊN NHIÊN / ĐỒ ĂN / ĐÊM ===
        PoseTemplate(
            id = "street_leading",
            name = "Đường phố đường dẫn",
            category = SceneCategory.STREET_URBAN,
            silhouetteType = PoseSilhouetteType.STREET_LEADING_LINES,
            subjectTip = "Căn các mép đường, hàng cây hoặc dãy nhà hội tụ về tâm khung hình (hoặc vị trí mẫu đứng).",
            photographerTip = "Thử 0.6x góc siêu rộng cho kiến trúc hoành tráng hoặc 1x 50MP OIS cho ảnh sắc nét.",
            recommendedLens = LensPreset.ULTRA_WIDE,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 0,
            maxPeople = 2,
            tags = setOf("street", "building", "architecture", "road")
        ),
        PoseTemplate(
            id = "nature_horizon",
            name = "Thiên nhiên tỉ lệ 1/3",
            category = SceneCategory.NATURE_BEACH,
            silhouetteType = PoseSilhouetteType.NATURE_HORIZON_THIRD,
            subjectTip = "Đặt đường chân trời (biển/núi) đúng vạch 1/3 dưới nếu trời đẹp, hoặc 1/3 trên nếu mặt nước đẹp.",
            photographerTip = "Canh thước cân bằng về 0° (xanh lá) + bật HDR để giữ chi tiết cả mây trời và vùng tối.",
            recommendedLens = LensPreset.ULTRA_WIDE,
            recommendedExtension = CameraExtensionType.HDR,
            minPeople = 0,
            maxPeople = 2,
            tags = setOf("nature", "beach", "sky", "landscape", "tree")
        ),
        PoseTemplate(
            id = "food_flatlay",
            name = "Đồ ăn & Bàn Flatlay",
            category = SceneCategory.FOOD_FLATLAY,
            silhouetteType = PoseSilhouetteType.FOOD_FLATLAY_TOP,
            subjectTip = "Đặt món chính tại tâm hoặc điểm giao 1/3, xếp ly nước và phụ kiện tạo hình tam giác cân đối.",
            photographerTip = "Chụp từ trên xuống 90° hoặc nghiêng 45° với 1x 50MP OIS, tránh bóng điện thoại che món.",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.AUTO,
            minPeople = 0,
            maxPeople = 1,
            tags = setOf("food", "coffee", "table", "flatlay", "drink")
        ),
        PoseTemplate(
            id = "night_bokeh",
            name = "Chụp đêm ánh đèn OIS",
            category = SceneCategory.NIGHT_LOWLIGHT,
            silhouetteType = PoseSilhouetteType.NIGHT_BOKEH_PORTRAIT,
            subjectTip = "Đứng cách phông đèn phố/quán 2–3m, hướng mặt về phía có ánh sáng dịu từ biển hiệu hoặc đèn đường.",
            photographerTip = "Bật Chế độ Đêm + giữ vững OIS (đợi báo 'Giữ vững máy') để M55 5G ghép đa khung cực nét!",
            recommendedLens = LensPreset.MAIN_1X,
            recommendedExtension = CameraExtensionType.NIGHT,
            minPeople = 0,
            maxPeople = 2,
            tags = setOf("night", "lowlight", "bokeh", "lights")
        )
    )

    fun byCategory(category: SceneCategory): List<PoseTemplate> =
        allPoses.filter { it.category == category }
}
