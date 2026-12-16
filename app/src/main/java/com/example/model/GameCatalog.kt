package com.example.model

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val coins: Long = 550L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val workshopTier: Long = 1L,
    val totalSold: Long = 0L,
    val totalEarned: Long = 0L,
    val playerX: Double = 800.0,
    val playerY: Double = 660.0,
    val ownedVehicles: List<String> = emptyList(),
    val activeVehicle: String = "",
    val ownedProperties: List<String> = emptyList(),
    val homeProperty: String = "",
    val completedMissions: List<String> = emptyList(),
    val avatarSkin: Long = 1L,
    val avatarHair: Long = 0L,
    val avatarHairColor: Long = 0L,
    val avatarOutfit: Long = 0L,
    val avatarOutfitColor: Long = 0L,
    val avatarAccessory: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryEntry(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val quantity: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ListingStatus {
    OPEN,
    SOLD,
    CANCELLED;

    companion object {
        fun safeFrom(raw: String?): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class MarketListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val buyerId: String? = null,
    val itemId: String = "",
    val itemName: String = "",
    val quantity: Long = 1L,
    val price: Long = 100L,
    val status: String = ListingStatus.OPEN.name,
    val payoutClaimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ItemCategory {
    RAW_MATERIAL,
    COMPONENT,
    COMPLETE_PC
}

data class IngredientCost(
    val itemId: String,
    val quantity: Int
)

data class CatalogItem(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val descEn: String,
    val descUr: String,
    val category: ItemCategory,
    val baseBuyPrice: Int,
    val baseSellPrice: Int,
    val requiredTier: Int,
    val craftDurationMs: Long,
    val xpReward: Int,
    val recipe: List<IngredientCost> = emptyList(),
    val salvageable: Boolean = false,
    val aiPromptTemplate: String = ""
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.URDU) nameUr else nameEn

    fun localizedDesc(lang: AppLanguage): String =
        if (lang == AppLanguage.URDU) descUr else descEn
}

object GameCatalog {
    val items: List<CatalogItem> = listOf(
        // TIER 0: Raw Materials
        CatalogItem(
            id = "copper_coil",
            nameEn = "Copper Coil",
            nameUr = "تانبے کا کوائل",
            descEn = "Conductive copper winding for PCBs, PSUs, and coolers.",
            descUr = "سرکٹ بورڈ، پاور سپلائی اور کولر کے لیے خالص تانبا۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 18,
            baseSellPrice = 12,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 5,
            salvageable = true
        ),
        CatalogItem(
            id = "capacitor_pack",
            nameEn = "Capacitor Pack",
            nameUr = "کیپیسیٹر پیک",
            descEn = "High-voltage solid capacitors for stable power delivery.",
            descUr = "برقی رو کو متوازن رکھنے کے لیے مضبوط کیپیسیٹرز۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 24,
            baseSellPrice = 16,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 5,
            salvageable = true
        ),
        CatalogItem(
            id = "silicon_wafer",
            nameEn = "Silicon Wafer",
            nameUr = "سلیکون ویفر",
            descEn = "Ultra-pure semiconductor wafer for SSDs, chips, and GPUs.",
            descUr = "چپس، SSD اور گرافکس کارڈ بنانے کے لیے خالص سلیکون۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 35,
            baseSellPrice = 24,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 8,
            salvageable = true
        ),
        CatalogItem(
            id = "aluminum_shell",
            nameEn = "Aluminum Chassis",
            nameUr = "ایلومینیم باڈی",
            descEn = "Brushed CNC metal frame for power supplies and PC towers.",
            descUr = "پاور سپلائی اور پی سی کیسنگ کے لیے مضبوط دھاتی فریم۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 42,
            baseSellPrice = 28,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 6
        ),
        CatalogItem(
            id = "gold_pins",
            nameEn = "Gold Pins",
            nameUr = "گولڈ کنیکٹرز",
            descEn = "Precision gold-plated pins for motherboards and GPUs.",
            descUr = "مدر بورڈ اور جی پی یو کے لیے تیز رفتار گولڈ پنز۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 50,
            baseSellPrice = 35,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 8
        ),
        CatalogItem(
            id = "tempered_glass",
            nameEn = "Tempered Glass",
            nameUr = "ٹیمپرڈ گلاس",
            descEn = "Tinted showcase glass panel for liquid coolers and RGB rigs.",
            descUr = "گیمنگ پی سی اور کولرز کے لیے مضبوط شفاف شیشہ۔",
            category = ItemCategory.RAW_MATERIAL,
            baseBuyPrice = 45,
            baseSellPrice = 30,
            requiredTier = 1,
            craftDurationMs = 0L,
            xpReward = 6
        ),

        // TIER 1-2: Electrical Components
        CatalogItem(
            id = "logic_pcb",
            nameEn = "Logic Circuit PCB",
            nameUr = "لاجک سرکٹ PCB",
            descEn = "Essential micro-controller circuit board used across all electronics.",
            descUr = "ہر الیکٹرانک ڈیوائس کی بنیاد — جدید لاجک سرکٹ بورڈ۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 85,
            requiredTier = 1,
            craftDurationMs = 1800L,
            xpReward = 20,
            recipe = listOf(
                IngredientCost("copper_coil", 1),
                IngredientCost("capacitor_pack", 1)
            ),
            aiPromptTemplate = "Detailed studio product photo of a glowing cyan and gold custom Logic Circuit PCB motherboard module with micro-resistors, dark slate background, isometric hardware render"
        ),
        CatalogItem(
            id = "power_psu",
            nameEn = "750W Smart PSU",
            nameUr = "750W اسمارٹ پاور سپلائی",
            descEn = "Modular voltage-regulated power supply unit for PCs & inverters.",
            descUr = "پی سی اور سمارٹ انورٹرز کے لیے محفوظ ماڈیولر پاور سپلائی۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 175,
            requiredTier = 1,
            craftDurationMs = 2400L,
            xpReward = 35,
            recipe = listOf(
                IngredientCost("copper_coil", 2),
                IngredientCost("capacitor_pack", 1),
                IngredientCost("aluminum_shell", 1)
            ),
            aiPromptTemplate = "Sleek industrial 750W modular PC power supply unit in brushed gunmetal aluminum with amber LED status indicators and braided cables, studio lighting"
        ),
        CatalogItem(
            id = "nvme_ssd",
            nameEn = "2TB NVMe SSD",
            nameUr = "2TB تیز رفتار SSD",
            descEn = "High-speed flash storage module etched from pure silicon wafers.",
            descUr = "سلیکون ویفر سے بنی انتہائی تیز رفتار اسٹوریج ڈرائیو۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 155,
            requiredTier = 1,
            craftDurationMs = 2200L,
            xpReward = 30,
            recipe = listOf(
                IngredientCost("silicon_wafer", 1),
                IngredientCost("gold_pins", 1)
            ),
            aiPromptTemplate = "Futuristic M.2 NVMe SSD drive with matte black heatsink, cyan laser-etched circuit lines, and gold contact pins, macro hardware photography"
        ),
        CatalogItem(
            id = "cooling_fan",
            nameEn = "RGB Liquid Cooler",
            nameUr = "RGB لیکوڈ کولر",
            descEn = "Dual-chamber copper radiator with tempered glass pump block.",
            descUr = "تانبے کے ریڈی ایٹر اور RGB روشنی والا طاقتور کولر۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 195,
            requiredTier = 2,
            craftDurationMs = 2600L,
            xpReward = 40,
            recipe = listOf(
                IngredientCost("copper_coil", 1),
                IngredientCost("aluminum_shell", 1),
                IngredientCost("tempered_glass", 1)
            ),
            aiPromptTemplate = "Custom PC AIO liquid CPU cooler with glowing cyan infinity-mirror glass pump head, copper coldplate and dual neon fans, product showcase render"
        ),
        CatalogItem(
            id = "motherboard",
            nameEn = "Cyber Motherboard",
            nameUr = "سائبر مدر بورڈ",
            descEn = "Multi-layer ATX motherboard engineered for high-end processors.",
            descUr = "جدید پروسیسرز اور گیمنگ رِگز کے لیے ملٹی لیئر مدر بورڈ۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 260,
            requiredTier = 2,
            craftDurationMs = 3000L,
            xpReward = 55,
            recipe = listOf(
                IngredientCost("logic_pcb", 1),
                IngredientCost("silicon_wafer", 1),
                IngredientCost("gold_pins", 1)
            ),
            aiPromptTemplate = "High-end cyberpunk ATX PC motherboard with dark anodized armor, glowing cyan VRM heatsinks, gold CPU socket pins, ultra sharp studio render"
        ),
        CatalogItem(
            id = "gpu_card",
            nameEn = "RTX Cyber GPU",
            nameUr = "RTX گرافکس کارڈ",
            descEn = "Flagship triple-fan graphics card built for 4K gaming and AI compute.",
            descUr = "گیمنگ اور AI کے لیے طاقتور ٹرپل فین گرافکس کارڈ۔",
            category = ItemCategory.COMPONENT,
            baseBuyPrice = 0,
            baseSellPrice = 540,
            requiredTier = 3,
            craftDurationMs = 4000L,
            xpReward = 110,
            recipe = listOf(
                IngredientCost("silicon_wafer", 2),
                IngredientCost("logic_pcb", 1),
                IngredientCost("gold_pins", 1),
                IngredientCost("cooling_fan", 1)
            ),
            aiPromptTemplate = "Flagship triple-fan RTX graphics card with brushed titanium shroud, glowing cyan and amber light bars, copper heatpipes, dramatic hardware render"
        ),

        // TIER 1-4: Complete PCs & Smart Systems
        CatalogItem(
            id = "smart_inverter",
            nameEn = "Solar Smart Inverter",
            nameUr = "سولر اسمارٹ انورٹر",
            descEn = "Automated home hybrid power inverter ready for commercial buyers.",
            descUr = "گھروں اور دکانوں کے لیے جدید آٹومیٹک سمارٹ انورٹر۔",
            category = ItemCategory.COMPLETE_PC,
            baseBuyPrice = 0,
            baseSellPrice = 340,
            requiredTier = 1,
            craftDurationMs = 3200L,
            xpReward = 75,
            recipe = listOf(
                IngredientCost("logic_pcb", 1),
                IngredientCost("power_psu", 1)
            ),
            aiPromptTemplate = "Modern wall-mounted smart hybrid solar power inverter with crisp digital OLED telemetry screen, sleek white and cyan chassis, architectural product render"
        ),
        CatalogItem(
            id = "office_pc",
            nameEn = "Pro Office PC",
            nameUr = "پرو آفس پی سی",
            descEn = "Reliable workstation tower assembled with SSD and Cyber Motherboard.",
            descUr = "تیز رفتار SSD اور مدر بورڈ کے ساتھ مکمل آفس کمپیوٹر۔",
            category = ItemCategory.COMPLETE_PC,
            baseBuyPrice = 0,
            baseSellPrice = 840,
            requiredTier = 2,
            craftDurationMs = 4200L,
            xpReward = 160,
            recipe = listOf(
                IngredientCost("motherboard", 1),
                IngredientCost("power_psu", 1),
                IngredientCost("nvme_ssd", 1),
                IngredientCost("aluminum_shell", 1)
            ),
            aiPromptTemplate = "Minimalist compact pro workstation desktop PC in brushed silver aluminum with subtle teal power LED on a modern creator desk"
        ),
        CatalogItem(
            id = "gaming_pc",
            nameEn = "Neon RTX Gaming PC",
            nameUr = "نیون RTX گیمنگ پی سی",
            descEn = "Showpiece liquid-cooled RGB gaming rig coveted by Tech Bazaar buyers.",
            descUr = "لیکوڈ کولنگ اور RTX گرافکس کارڈ والا شاندار گیمنگ پی سی۔",
            category = ItemCategory.COMPLETE_PC,
            baseBuyPrice = 0,
            baseSellPrice = 1720,
            requiredTier = 3,
            craftDurationMs = 5200L,
            xpReward = 340,
            recipe = listOf(
                IngredientCost("motherboard", 1),
                IngredientCost("gpu_card", 1),
                IngredientCost("power_psu", 1),
                IngredientCost("nvme_ssd", 1),
                IngredientCost("cooling_fan", 1),
                IngredientCost("tempered_glass", 1)
            ),
            aiPromptTemplate = "Custom showcase cyberpunk RGB gaming PC tower with tempered glass side panel, glowing cyan and amber liquid cooling tubes, RTX GPU inside, 3D hardware render"
        ),
        CatalogItem(
            id = "ai_workstation",
            nameEn = "Quantum AI Server Rig",
            nameUr = "کوانٹم AI سرور رِگ",
            descEn = "Dual-GPU enterprise compute rig commanding top prices in the city.",
            descUr = "ڈبل گرافکس کارڈ اور ڈبل SSD والا الٹرا پاورفل AI سرور۔",
            category = ItemCategory.COMPLETE_PC,
            baseBuyPrice = 0,
            baseSellPrice = 3150,
            requiredTier = 4,
            craftDurationMs = 6500L,
            xpReward = 650,
            recipe = listOf(
                IngredientCost("motherboard", 1),
                IngredientCost("gpu_card", 2),
                IngredientCost("power_psu", 1),
                IngredientCost("nvme_ssd", 2),
                IngredientCost("cooling_fan", 1)
            ),
            aiPromptTemplate = "Ultra-futuristic dual-GPU AI supercomputer workstation chassis with gold circuit busbars, cyan holographic cooling core, dark studio lighting"
        )
    )

    val byId: Map<String, CatalogItem> = items.associateBy { it.id }

    val rawMaterials: List<CatalogItem> = items.filter { it.category == ItemCategory.RAW_MATERIAL }
    val craftables: List<CatalogItem> = items.filter { it.category != ItemCategory.RAW_MATERIAL }
    val salvageItems: List<CatalogItem> = items.filter { it.salvageable }

    fun tierUpgradeCost(currentTier: Int): Int = when (currentTier) {
        1 -> 600
        2 -> 1600
        3 -> 3500
        4 -> 7000
        else -> 0
    }

    fun levelForXp(xp: Long): Long = 1L + (xp / 180L)
}
