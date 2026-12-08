package com.iccardwallet.app.data

import android.content.Context
import com.iccardwallet.app.model.SavedIcCard

data class WidgetConfig(
    val cardIdmHex: String? = null,
    val opacityPercent: Int = DEFAULT_OPACITY_PERCENT,
    val useBrandColor: Boolean = true,
) {
    companion object {
        const val MIN_OPACITY_PERCENT = 15
        const val MAX_OPACITY_PERCENT = 100
        const val DEFAULT_OPACITY_PERCENT = 92
    }
}

object WidgetCardResolver {
    fun clampWidgetOpacity(percent: Int): Int =
        percent.coerceIn(WidgetConfig.MIN_OPACITY_PERCENT, WidgetConfig.MAX_OPACITY_PERCENT)

    fun resolveWidgetCard(cards: List<SavedIcCard>, cardIdmHex: String?): SavedIcCard? {
        if (cards.isEmpty()) return null
        if (!cardIdmHex.isNullOrBlank()) {
            cards.firstOrNull { it.idmHex.equals(cardIdmHex, ignoreCase = true) }?.let { return it }
        }
        return cards.maxByOrNull { it.lastScannedAtEpochMillis } ?: cards.first()
    }
}

class WidgetConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(appWidgetId: Int): WidgetConfig {
        val idm = prefs.getString(keyIdm(appWidgetId), null)?.takeIf { it.isNotBlank() }
        val opacity = WidgetCardResolver.clampWidgetOpacity(
            prefs.getInt(keyOpacity(appWidgetId), WidgetConfig.DEFAULT_OPACITY_PERCENT)
        )
        val useBrandColor = prefs.getBoolean(keyBrandColor(appWidgetId), true)
        return WidgetConfig(
            cardIdmHex = idm,
            opacityPercent = opacity,
            useBrandColor = useBrandColor,
        )
    }

    fun save(appWidgetId: Int, config: WidgetConfig) {
        prefs.edit()
            .putString(keyIdm(appWidgetId), config.cardIdmHex)
            .putInt(keyOpacity(appWidgetId), WidgetCardResolver.clampWidgetOpacity(config.opacityPercent))
            .putBoolean(keyBrandColor(appWidgetId), config.useBrandColor)
            .apply()
    }

    fun delete(appWidgetId: Int) {
        prefs.edit()
            .remove(keyIdm(appWidgetId))
            .remove(keyOpacity(appWidgetId))
            .remove(keyBrandColor(appWidgetId))
            .apply()
    }

    private fun keyIdm(id: Int) = "widget_${id}_idm"
    private fun keyOpacity(id: Int) = "widget_${id}_opacity"
    private fun keyBrandColor(id: Int) = "widget_${id}_brand_color"

    private companion object {
        const val PREFS_NAME = "ic_card_widget_prefs"
    }
}
