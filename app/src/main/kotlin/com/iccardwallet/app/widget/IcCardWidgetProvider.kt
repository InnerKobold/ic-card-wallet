package com.iccardwallet.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.iccardwallet.app.MainActivity
import com.iccardwallet.app.R
import com.iccardwallet.app.data.JsonFileCardStorage
import com.iccardwallet.app.data.WidgetCardResolver
import com.iccardwallet.app.data.WidgetConfig
import com.iccardwallet.app.data.WidgetConfigStore
import com.iccardwallet.app.notifications.AndroidIcCardNotifier
import com.iccardwallet.app.ui.components.formatRelativeScan
import com.iccardwallet.app.ui.components.formatYen
import java.io.File
import kotlin.math.roundToInt

class IcCardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = WidgetConfigStore(context)
        appWidgetIds.forEach { store.delete(it) }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, IcCardWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { updateWidget(appContext, manager, it) }
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val cards = JsonFileCardStorage(File(context.filesDir, "saved_ic_cards.json")).loadCards()
            val config = WidgetConfigStore(context).load(appWidgetId)
            val card = WidgetCardResolver.resolveWidgetCard(cards, config.cardIdmHex)

            val isNightMode = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

            val views = RemoteViews(context.packageName, R.layout.widget_ic_card)

            val opacity255 = ((WidgetCardResolver.clampWidgetOpacity(config.opacityPercent) / 100f) * 255f)
                .roundToInt()
                .coerceIn(38, 255)

            val useDarkSurface = !config.useBrandColor && isNightMode
            val useLightSurface = !config.useBrandColor && !isNightMode

            val bgColor = when {
                card != null && config.useBrandColor -> card.brand.primaryColorHex.toInt()
                isNightMode -> 0xFF17171A.toInt()
                else -> 0xFFFFFFFF.toInt()
            }

            views.setInt(R.id.widget_background, "setColorFilter", bgColor)
            views.setInt(R.id.widget_background, "setImageAlpha", opacity255)

            val primaryTextColor = if (useLightSurface) 0xFF010102.toInt() else Color.WHITE
            val secondaryTextColor = if (useLightSurface) 0xFF636366.toInt() else 0xD9FFFFFF.toInt()
            val brandTextColor = when {
                useLightSurface -> card?.brand?.primaryColorHex?.toInt() ?: 0xFF0381FE.toInt()
                useDarkSurface -> 0xFF3E91FF.toInt()
                else -> Color.WHITE
            }

            views.setTextColor(R.id.widget_brand, brandTextColor)
            views.setTextColor(R.id.widget_nickname, secondaryTextColor)
            views.setTextColor(R.id.widget_balance, primaryTextColor)
            views.setTextColor(R.id.widget_last_scanned, secondaryTextColor)
            views.setTextColor(R.id.widget_idm, secondaryTextColor)
            views.setInt(R.id.widget_icon, "setColorFilter", primaryTextColor)

            if (card != null) {
                views.setTextViewText(R.id.widget_brand, card.brand.displayName)
                views.setTextViewText(R.id.widget_nickname, card.nickname)
                views.setTextViewText(R.id.widget_balance, formatYen(card.balanceYen))
                views.setTextViewText(
                    R.id.widget_last_scanned,
                    "Last scanned: ${formatRelativeScan(card.lastScannedAtEpochMillis)}",
                )
                views.setTextViewText(R.id.widget_idm, card.maskedIdm())
                views.setViewVisibility(
                    R.id.widget_low_badge,
                    if (card.balanceYen < 500) View.VISIBLE else View.GONE,
                )
            } else {
                views.setTextViewText(R.id.widget_brand, "IC Card Wallet")
                views.setTextViewText(R.id.widget_nickname, "No cards saved yet")
                views.setTextViewText(R.id.widget_balance, "Tap to scan")
                views.setTextViewText(R.id.widget_last_scanned, "Hold Suica, PASMO, or ICOCA")
                views.setTextViewText(R.id.widget_idm, "")
                views.setViewVisibility(R.id.widget_low_badge, View.GONE)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (card != null) {
                    putExtra(AndroidIcCardNotifier.EXTRA_CARD_IDM, card.idmHex)
                } else {
                    putExtra(AndroidIcCardNotifier.EXTRA_OPEN_SCAN, true)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
