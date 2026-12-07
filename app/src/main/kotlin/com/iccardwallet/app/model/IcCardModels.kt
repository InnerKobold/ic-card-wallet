package com.iccardwallet.app.model

/**
 * Supported Japanese transit IC card brands with visual theme colors.
 */
enum class IcCardBrand(
    val displayName: String,
    val japaneseName: String,
    val defaultRegion: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val accentColorHex: Long,
) {
    SUICA(
        displayName = "Suica",
        japaneseName = "スイカ",
        defaultRegion = "Kanto / JR East",
        primaryColorHex = 0xFF00A859,
        secondaryColorHex = 0xFF007840,
        accentColorHex = 0xFFA6E8C5,
    ),
    WELCOME_SUICA(
        displayName = "Welcome Suica",
        japaneseName = "ウェルカムスイカ",
        defaultRegion = "Kanto / JR East",
        primaryColorHex = 0xFFD92B3A,
        secondaryColorHex = 0xFF9C1622,
        accentColorHex = 0xFFFFCBD0,
    ),
    PASMO(
        displayName = "PASMO",
        japaneseName = "パスモ",
        defaultRegion = "Kanto Private Rail",
        primaryColorHex = 0xFFE6007E,
        secondaryColorHex = 0xFF9E0057,
        accentColorHex = 0xFFFFC1E3,
    ),
    ICOCA(
        displayName = "ICOCA",
        japaneseName = "イコカ",
        defaultRegion = "Kansai / JR West",
        primaryColorHex = 0xFF0077C8,
        secondaryColorHex = 0xFF004F8A,
        accentColorHex = 0xFFAAD8FF,
    ),
    TOICA(
        displayName = "TOICA",
        japaneseName = "トイカ",
        defaultRegion = "Chubu / JR Central",
        primaryColorHex = 0xFF0088CC,
        secondaryColorHex = 0xFF005A8A,
        accentColorHex = 0xFFFFB74D,
    ),
    KITACA(
        displayName = "Kitaca",
        japaneseName = "キタカ",
        defaultRegion = "Hokkaido / JR Hokkaido",
        primaryColorHex = 0xFF4CAF50,
        secondaryColorHex = 0xFF2E7D32,
        accentColorHex = 0xFFDCE775,
    ),
    SUGOCA(
        displayName = "SUGOCA",
        japaneseName = "スゴカ",
        defaultRegion = "Kyushu / JR Kyushu",
        primaryColorHex = 0xFF1565C0,
        secondaryColorHex = 0xFF0D47A1,
        accentColorHex = 0xFF80DEEA,
    ),
    MANACA(
        displayName = "manaca",
        japaneseName = "マナカ",
        defaultRegion = "Nagoya / Chubu",
        primaryColorHex = 0xFFF57C00,
        secondaryColorHex = 0xFFC65102,
        accentColorHex = 0xFFFFE082,
    ),
    NIMOCA(
        displayName = "nimoca",
        japaneseName = "ニモカ",
        defaultRegion = "Fukuoka / Nishitetsu",
        primaryColorHex = 0xFF00897B,
        secondaryColorHex = 0xFF005B4F,
        accentColorHex = 0xFFB2DFDB,
    ),
    HAYAKAKEN(
        displayName = "Hayakaken",
        japaneseName = "はやかけん",
        defaultRegion = "Fukuoka Subway",
        primaryColorHex = 0xFF3949AB,
        secondaryColorHex = 0xFF1A237E,
        accentColorHex = 0xFFC5CAE9,
    ),
    OTHER(
        displayName = "IC Card",
        japaneseName = "交通系IC",
        defaultRegion = "Japan",
        primaryColorHex = 0xFF455A64,
        secondaryColorHex = 0xFF263238,
        accentColorHex = 0xFFCFD8DC,
    ),
}

enum class TransactionCategory {
    TRAIN,
    BUS,
    TOP_UP,
    SHOPPING,
    VENDING,
    ADJUSTMENT,
    ISSUE,
    OTHER,
}

data class IcTransaction(
    val sequenceNumber: Int,
    val dateIso: String,
    val timeText: String?,
    val terminalTypeCode: Int,
    val processTypeCode: Int,
    val terminalLabel: String,
    val actionLabel: String,
    val category: TransactionCategory,
    val regionCode: Int,
    val entryLineCode: Int,
    val entryStationCode: Int,
    val exitLineCode: Int,
    val exitStationCode: Int,
    val balanceYen: Int,
    val deltaYen: Int?,
    val locationHint: String? = null,
)

data class ScannedIcCard(
    val idmHex: String,
    val systemCodeHex: String,
    val balanceYen: Int,
    val regionCode: Int,
    val suggestedBrand: IcCardBrand,
    val transactions: List<IcTransaction>,
    val scannedAtEpochMillis: Long,
    val isDemo: Boolean = false,
)

data class SavedIcCard(
    val idmHex: String,
    val nickname: String,
    val brand: IcCardBrand,
    val balanceYen: Int,
    val regionCode: Int,
    val lastScannedAtEpochMillis: Long,
    val createdAtEpochMillis: Long,
    val transactions: List<IcTransaction>,
    val isDemo: Boolean = false,
) {
    fun maskedIdm(): String {
        val clean = idmHex.uppercase()
        return if (clean.length >= 12) {
            "${clean.take(4)} •••• ${clean.takeLast(4)}"
        } else {
            clean
        }
    }

    fun regionName(): String = regionNameForCode(regionCode)
}

fun regionNameForCode(regionCode: Int): String = when (regionCode) {
    0 -> "Kanto"
    1 -> "Chubu"
    2 -> "Kansai"
    3 -> "Kyushu / Other"
    else -> "Japan"
}
