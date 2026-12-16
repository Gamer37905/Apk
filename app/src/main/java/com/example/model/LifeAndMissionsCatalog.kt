package com.example.model

import com.example.core.AppLanguage

data class VehicleSpec(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val descEn: String,
    val descUr: String,
    val price: Long,
    val speedMultiplier: Float,
    val primaryHex: Long,
    val accentHex: Long
) {
    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.URDU) nameUr else nameEn
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.URDU) descUr else descEn
}

data class PropertySpec(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val descEn: String,
    val descUr: String,
    val price: Long,
    val passiveCoinsPerTick: Int,
    val worldX: Float,
    val worldY: Float,
    val accentHex: Long
) {
    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.URDU) nameUr else nameEn
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.URDU) descUr else descEn
}

data class SecretMissionSpec(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val clueEn: String,
    val clueUr: String,
    val rewardCoins: Long,
    val rewardXp: Long,
    val beaconX: Float,
    val beaconY: Float
) {
    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.URDU) titleUr else titleEn
    fun localizedClue(lang: AppLanguage): String = if (lang == AppLanguage.URDU) clueUr else clueEn
}

data class AvatarAppearance(
    val skinIndex: Int = 1,
    val hairIndex: Int = 0,
    val hairColorIndex: Int = 0,
    val outfitIndex: Int = 0,
    val outfitColorIndex: Int = 0,
    val accessoryIndex: Int = 0
)

object AvatarCatalog {
    val skinColors: List<Long> = listOf(
        0xFFFFDFC4,
        0xFFF3C6A5,
        0xFFD99B72,
        0xFFA86B46,
        0xFF6B4226
    )

    val hairStylesEn = listOf("Spiky", "Side Sweep", "Curly Puff", "Tech Mohawk", "Classic Bob")
    val hairStylesUr = listOf("اسپائکی", "سائیڈ سوئیپ", "گھنگھریالے", "ٹیک موہاک", "کلاسک")

    val hairColors: List<Long> = listOf(
        0xFF1E293B,
        0xFF5C3A21,
        0xFFD97706,
        0xFF00E5FF,
        0xFFEC4899,
        0xFFE2E8F0
    )

    val outfitsEn = listOf("Cyber Hoodie", "Mechanic Suit", "Racer Jacket", "CEO Blazer", "Neon Tracksuit")
    val outfitsUr = listOf("سائبر ہڈی", "مکینک سوٹ", "ریسر جیکٹ", "سی ای او بلیزر", "نیون ٹریک سوٹ")

    val outfitColors: List<Long> = listOf(
        0xFF0EA5E9,
        0xFFF59E0B,
        0xFF10B981,
        0xFF8B5CF6,
        0xFFEF4444,
        0xFF334155
    )

    val accessoriesEn = listOf("None", "Neon Shades", "Beanie Cap", "Pro Headset", "Gold Crown")
    val accessoriesUr = listOf("کچھ نہیں", "نیون چشمہ", "بینی ٹوپی", "گیمنگ ہیڈسیٹ", "گولڈ کراؤن")
}

object LifeAndMissionsCatalog {
    val vehicles: List<VehicleSpec> = listOf(
        VehicleSpec(
            id = "cyber_scooter",
            nameEn = "Neon E-Scooter",
            nameUr = "نیون ای اسکوٹر",
            descEn = "Zip through city alleys at 1.5x walking speed.",
            descUr = "شہر کی گلیوں میں 1.5 گنا تیز رفتار سفر کریں۔",
            price = 350L,
            speedMultiplier = 1.5f,
            primaryHex = 0xFF00E5FF,
            accentHex = 0xFFFFB74D
        ),
        VehicleSpec(
            id = "city_hatch",
            nameEn = "Turbo City Hatch",
            nameUr = "ٹربو سٹی کار",
            descEn = "Compact cartoon hatchback with 1.9x speed boost.",
            descUr = "فاسٹ ڈیلیوری کے لیے شاندار سٹی کار (1.9x اسپیڈ)۔",
            price = 950L,
            speedMultiplier = 1.9f,
            primaryHex = 0xFF34D399,
            accentHex = 0xFF0F172A
        ),
        VehicleSpec(
            id = "cyber_coupe",
            nameEn = "Cyber GT Coupe",
            nameUr = "سائبر اسپورٹس کار",
            descEn = "Glowing street coupe with 2.3x highway speed.",
            descUr = "چمکتی ہوئی اسپورٹس کار جو 2.3x رفتار سے دوڑتی ہے۔",
            price = 2200L,
            speedMultiplier = 2.35f,
            primaryHex = 0xFFF43F5E,
            accentHex = 0xFFFFB74D
        ),
        VehicleSpec(
            id = "quantum_hyper",
            nameEn = "Quantum Hypercar",
            nameUr = "کوانٹم ہائپر کار",
            descEn = "Top-tier futuristic supercar with 2.9x speed.",
            descUr = "شہر کی تیز ترین سپر کار — 2.9x رفتار۔",
            price = 5200L,
            speedMultiplier = 2.9f,
            primaryHex = 0xFFA855F7,
            accentHex = 0xFF00E5FF
        )
    )

    val properties: List<PropertySpec> = listOf(
        PropertySpec(
            id = "studio_loft",
            nameEn = "Neon Studio Loft",
            nameUr = "نیون اسٹوڈیو فلیٹ",
            descEn = "Cozy first apartment in South District. Earns passive rent.",
            descUr = "آپ کا پہلا خوبصورت فلیٹ — ہر منٹ کرایہ کمائیں۔",
            price = 650L,
            passiveCoinsPerTick = 12,
            worldX = 610f,
            worldY = 930f,
            accentHex = 0xFF38BDF8
        ),
        PropertySpec(
            id = "smart_villa",
            nameEn = "Smart Tech Villa",
            nameUr = "سمارٹ ٹیک ولا",
            descEn = "Modern garden villa with solar roof & steady income.",
            descUr = "سولر روف والا جدید ولا جو زبردست آمدنی دیتا ہے۔",
            price = 1900L,
            passiveCoinsPerTick = 32,
            worldX = 990f,
            worldY = 930f,
            accentHex = 0xFF34D399
        ),
        PropertySpec(
            id = "sky_penthouse",
            nameEn = "Skyline Penthouse",
            nameUr = "اسکائی لائن پینٹ ہاؤس",
            descEn = "Luxury glass penthouse overlooking Tech Bazaar.",
            descUr = "شہر کے نظارے والا لگژری پینٹ ہاؤس۔",
            price = 4500L,
            passiveCoinsPerTick = 75,
            worldX = 1320f,
            worldY = 930f,
            accentHex = 0xFFF472B6
        ),
        PropertySpec(
            id = "silicon_tower",
            nameEn = "Silicon Empire HQ",
            nameUr = "سلیکون ایمپائر ٹاور",
            descEn = "Flagship commercial skyscraper generating massive rent.",
            descUr = "شہر کی سب سے بڑی ٹیک بلڈنگ — بھاری منافع کمائیں۔",
            price = 9500L,
            passiveCoinsPerTick = 175,
            worldX = 270f,
            worldY = 930f,
            accentHex = 0xFFFFB74D
        )
    )

    val secretMissions: List<SecretMissionSpec> = listOf(
        SecretMissionSpec(
            id = "secret_scrap_vault",
            titleEn = "Midnight Scrap Vault",
            titleUr = "خفیہ اسکریپ والٹ",
            clueEn = "Search the dark North-West corner behind the Scrapyard for a hidden signal.",
            clueUr = "اسکریپ یارڈ کے پیچھے شمال مغربی کونے میں خفیہ سگنل تلاش کریں۔",
            rewardCoins = 320L,
            rewardXp = 90L,
            beaconX = 115f,
            beaconY = 120f
        ),
        SecretMissionSpec(
            id = "secret_ghost_relay",
            titleEn = "Ghost Circuit Relay",
            titleUr = "خفیہ سرکٹ ریلے",
            clueEn = "Carry 1x Logic Circuit PCB to the hidden relay behind the AI Design Lab (NE).",
            clueUr = "ایک Logic Circuit PCB لے کر AI لیب کے پیچھے شمال مشرقی کونے میں جائیں۔",
            rewardCoins = 520L,
            rewardXp = 140L,
            beaconX = 1485f,
            beaconY = 125f
        ),
        SecretMissionSpec(
            id = "secret_highway_deal",
            titleEn = "Street Racer Delivery",
            titleUr = "ہائی وے سیکرٹ ڈیل",
            clueEn = "Own any Vehicle and drive to the mysterious agent at the South-East Highway.",
            clueUr = "کوئی گاڑی خریدیں اور جنوب مشرقی ہائی وے پر خفیہ ایجنٹ سے ملیں۔",
            rewardCoins = 850L,
            rewardXp = 220L,
            beaconX = 1480f,
            beaconY = 1000f
        ),
        SecretMissionSpec(
            id = "secret_mogul_key",
            titleEn = "Silicon Mogul's Key",
            titleUr = "سلیکون ٹائیکون کی چابی",
            clueEn = "Own any House/Property, hold a Smart Inverter or Gaming PC, and visit SW Monument.",
            clueUr = "گھر خریدیں، سمارٹ انورٹر یا گیمنگ پی سی رکھیں اور جنوب مغربی کونے میں آئیں۔",
            rewardCoins = 1600L,
            rewardXp = 400L,
            beaconX = 115f,
            beaconY = 1000f
        )
    )
}
