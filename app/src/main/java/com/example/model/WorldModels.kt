package com.example.model

import com.example.core.AppLanguage

const val WORLD_WIDTH = 1600f
const val WORLD_HEIGHT = 1100f

enum class ZoneType {
    WORKSHOP,
    SUPPLY_DEPOT,
    TECH_BAZAAR,
    SCRAPYARD,
    AI_LAB
}

data class WorldZone(
    val type: ZoneType,
    val centerX: Float,
    val centerY: Float,
    val radius: Float
)

data class NpcBuyer(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val wantedItemId: String,
    val wantedQty: Int,
    val bonusPercent: Int,
    val x: Float,
    val y: Float,
    val homeX: Float,
    val homeY: Float,
    val colorHex: Long
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.URDU) nameUr else nameEn
}

data class ScrapNode(
    val id: String,
    val x: Float,
    val y: Float,
    val rewardItemId: String,
    val rewardQty: Int,
    val cooldownUntilMs: Long = 0L
)

data class CustomerOrder(
    val id: String,
    val clientEn: String,
    val clientUr: String,
    val itemId: String,
    val quantity: Int,
    val bonusPercent: Int
) {
    fun localizedClient(lang: AppLanguage): String =
        if (lang == AppLanguage.URDU) clientUr else clientEn
}

data class CraftingJob(
    val item: CatalogItem,
    val startedAtMs: Long,
    val endsAtMs: Long
)

object WorldDefaults {
    val zones: List<WorldZone> = listOf(
        WorldZone(ZoneType.WORKSHOP, centerX = 800f, centerY = 620f, radius = 140f),
        WorldZone(ZoneType.SUPPLY_DEPOT, centerX = 300f, centerY = 640f, radius = 135f),
        WorldZone(ZoneType.TECH_BAZAAR, centerX = 1300f, centerY = 620f, radius = 150f),
        WorldZone(ZoneType.SCRAPYARD, centerX = 360f, centerY = 250f, radius = 145f),
        WorldZone(ZoneType.AI_LAB, centerX = 1240f, centerY = 250f, radius = 135f)
    )

    val initialScrapNodes: List<ScrapNode> = listOf(
        ScrapNode("scrap_1", 260f, 190f, "copper_coil", 2),
        ScrapNode("scrap_2", 420f, 180f, "capacitor_pack", 2),
        ScrapNode("scrap_3", 310f, 320f, "silicon_wafer", 1),
        ScrapNode("scrap_4", 490f, 290f, "copper_coil", 2),
        ScrapNode("scrap_5", 190f, 300f, "capacitor_pack", 2)
    )

    fun createBuyers(workshopTier: Int): List<NpcBuyer> {
        val pool = mutableListOf(
            NpcBuyer("npc_1", "Zain Cyber", "زین سائبر", "logic_pcb", 1, 20, 1210f, 560f, 1210f, 560f, 0xFF34D399),
            NpcBuyer("npc_2", "Ayesha Tech", "عائشہ ٹیک", "power_psu", 1, 25, 1340f, 670f, 1340f, 670f, 0xFF00E5FF),
            NpcBuyer("npc_3", "Bilal Solar", "بلال سولر", "smart_inverter", 1, 28, 1260f, 740f, 1260f, 740f, 0xFFFFB74D),
            NpcBuyer("npc_4", "Sana Studio", "ثنا اسٹوڈیو", "nvme_ssd", 1, 22, 1410f, 570f, 1410f, 570f, 0xFFA78BFA)
        )
        if (workshopTier >= 2) {
            pool.add(NpcBuyer("npc_5", "Hamza Pro", "حمزہ پرو", "office_pc", 1, 30, 1180f, 690f, 1180f, 690f, 0xFF38BDF8))
        }
        if (workshopTier >= 3) {
            pool.add(NpcBuyer("npc_6", "Esports Arena", "ای اسپورٹس کلب", "gaming_pc", 1, 35, 1380f, 630f, 1380f, 630f, 0xFFF472B6))
        }
        return pool
    }
}
