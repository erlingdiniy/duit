package com.diniy.duit.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.diniy.duit.R

/**
 * Launcher long-press shortcuts (Expense / Income / Transfer). Dynamic, not static XML, so they work for every
 * application ID suffix (.beta, .bench) without hardcoding a package. They reuse the widget deep links.
 */
object QuickEntryShortcuts {
    fun publish(context: Context) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val items = listOf(
            Triple("add_expense", context.getString(R.string.sys_add_expense), WidgetDeepLink.QUICK_ADD_EXPENSE to R.drawable.ic_qa_expense),
            Triple("add_income", context.getString(R.string.sys_add_income), WidgetDeepLink.QUICK_ADD_INCOME to R.drawable.ic_qa_income),
            Triple("add_transfer", context.getString(R.string.t_transfer), WidgetDeepLink.QUICK_ADD_TRANSFER to R.drawable.ic_qa_transfer)
        ).map { (id, label, target) ->
            ShortcutInfo.Builder(context, id)
                .setShortLabel(label)
                .setIcon(Icon.createWithResource(context, target.second))
                .setIntent(WidgetDeepLink.createLaunchIntent(context, target.first))
                .build()
        }
        runCatching { manager.dynamicShortcuts = items }
    }
}

/** Quick Settings tile: one tap opens duit. straight into a new expense (the app lock still applies). */
class QuickExpenseTileService : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.sys_add_expense)
            updateTile()
        }
    }

    override fun onClick() {
        val intent = WidgetDeepLink.createLaunchIntent(this, WidgetDeepLink.QUICK_ADD_EXPENSE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 7, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
