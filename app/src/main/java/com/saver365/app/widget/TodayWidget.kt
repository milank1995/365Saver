package com.saver365.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.saver365.app.MainActivity
import com.saver365.app.R
import com.saver365.app.SaverApp
import com.saver365.app.inAppLanguage
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Money
import com.saver365.app.logic.Stats
import com.saver365.app.reminder.inBackground
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Home screen widget with today's amount and the total so far. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = inBackground { refresh(context) }

    companion object {
        private fun component(context: Context) = ComponentName(context, TodayWidget::class.java)

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.getAppWidgetIds(component(context)).isEmpty()) return
            val repository = (context.applicationContext as SaverApp).repository
            val money = Money(repository.country(repository.settings.first()))
            manager.updateAppWidget(component(context), views(context, repository.challenge.first(), money))
        }

        /** Asks the home screen to add the widget. Returns false when the launcher cannot do that. */
        fun requestPin(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(component(context), null, null)
        }

        private fun views(context: Context, challenge: Challenge?, money: Money): RemoteViews {
            val texts = context.inAppLanguage()
            val views = RemoteViews(context.packageName, R.layout.widget_today)
            val open = PendingIntent.getActivity(
                context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)

            val stats = challenge?.let { Stats(it, it.indexOf(LocalDate.now())) }
            val day = challenge?.days?.getOrNull(stats?.today ?: -1)
            views.setTextViewText(
                R.id.widget_label,
                if (stats == null) texts.getString(R.string.app_name)
                else texts.getString(R.string.total_saved) + " " + money.text(stats.saved),
            )
            views.setTextViewText(
                R.id.widget_amount,
                when {
                    challenge == null || stats == null || day == null -> money.text(stats?.saved ?: 0L)
                    day.opened || day.saved -> money.text(challenge.amountAt(stats.today))
                    else -> "?"
                },
            )
            views.setTextViewText(
                R.id.widget_status,
                texts.getString(
                    when {
                        day == null -> R.string.open_app
                        day.saved -> R.string.status_saved
                        day.opened -> R.string.save_today
                        else -> R.string.tap_to_open
                    },
                ),
            )
            views.setProgressBar(R.id.widget_progress, 1000, ((stats?.progress ?: 0f) * 1000).toInt(), false)
            return views
        }
    }
}
