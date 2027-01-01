package com.saver365.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.saver365.app.MainActivity
import com.saver365.app.R
import com.saver365.app.SaverApp
import com.saver365.app.growth.Event
import com.saver365.app.growth.OnOffName
import com.saver365.app.inAppLanguage
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Engine
import com.saver365.app.logic.Money
import com.saver365.app.logic.Stats
import com.saver365.app.reminder.inBackground
import com.saver365.app.ui.dateLocale
import com.saver365.app.ui.monthName
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** What the widget says. The page that shows it before it is added uses the same texts. */
class WidgetTexts(texts: Resources, challenge: Challenge?, money: Money, today: LocalDate) {
    private val stats = challenge?.let { Stats(it, it.indexOf(today)) }
    private val day = challenge?.days?.getOrNull(stats?.today ?: -1)
    private val known = day != null && (day.opened || day.saved)

    val total: String = money.headline(stats?.saved ?: 0L)
    val part: Float = stats?.progress ?: 0f

    /** The random date once it was opened, for example 14 March. */
    val label: String = when {
        day == null -> texts.getString(R.string.total_saved)
        known -> Engine.dateOf(day.number, challenge!!.length).let { "${it.dayOfMonth} ${it.monthName(dateLocale(texts.configuration.locales[0]))}" }
        else -> texts.getString(R.string.today)
    }
    val amount: String = when {
        day == null -> total
        known -> money.text(challenge!!.amountAt(stats!!.today))
        else -> money.country.symbol + " ?"
    }
    val status: String = texts.getString(
        when {
            day == null -> R.string.open_app
            day.saved -> R.string.status_saved
            day.opened -> R.string.save_today
            else -> R.string.notify_open
        },
    )
    val icon: Int = if (day?.saved == true) R.drawable.ic_check_circle else if (day?.opened == true) R.drawable.ic_savings else R.drawable.ic_tap

    val dayLine: String = if (day == null) "" else texts.getString(R.string.day_of_challenge, (stats!!.today + 1).toString(), challenge!!.length.toString())
    val todayLine: String = if (day == null) status else "$label, $amount"
}

/** Home screen widget. Small it shows today's amount, wide the total with its bar. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = inBackground(context) { refresh(context) }

    /** The first one was placed, the last one was removed. */
    override fun onEnabled(context: Context) = (context.applicationContext as SaverApp).growth.send(Event.widgetSet(OnOffName.ON))
    override fun onDisabled(context: Context) = inBackground(context) { (context.applicationContext as SaverApp).growth.send(Event.widgetSet(OnOffName.OFF)) }

    /** The user made it wider or narrower. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = inBackground(context) { refresh(context) }

    companion object {
        const val EXTRA_OPENED = "from_widget"

        /** From this width on, in dp, the total fits next to its bar. */
        private const val WIDE = 220

        private fun component(context: Context) = ComponentName(context, TodayWidget::class.java)

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(component(context))
            if (ids.isEmpty()) return
            val repository = (context.applicationContext as SaverApp).repository
            val money = Money(repository.country(repository.settings.first()))
            val texts = WidgetTexts(context.inAppLanguage().resources, repository.challenge.first(), money, LocalDate.now())
            for (id in ids) {
                val views = if (Build.VERSION.SDK_INT >= 31) {
                    // The home screen picks the right one by itself, also while the size is being changed.
                    RemoteViews(mapOf(SizeF(100f, 80f) to small(context, texts), SizeF(WIDE.toFloat(), 80f) to wide(context, texts)))
                } else {
                    val width = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                    if (width >= WIDE) wide(context, texts) else small(context, texts)
                }
                manager.updateAppWidget(id, views)
            }
        }

        /** Asks the home screen to add the widget. Returns false when the launcher cannot do that. */
        fun requestPin(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(component(context), null, null)
        }

        private fun layout(context: Context, id: Int) = RemoteViews(context.packageName, id).apply {
            val open = PendingIntent.getActivity(
                context, 1,
                // The app that is still in memory comes back as it is.
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(EXTRA_OPENED, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.widget_root, open)
        }

        private fun small(context: Context, texts: WidgetTexts) = layout(context, R.layout.widget_today).apply {
            setTextViewText(R.id.widget_label, texts.label)
            setTextViewText(R.id.widget_amount, texts.amount)
            setTextViewText(R.id.widget_status, texts.status)
            setImageViewResource(R.id.widget_icon, texts.icon)
        }

        private fun wide(context: Context, texts: WidgetTexts) = layout(context, R.layout.widget_wide).apply {
            setTextViewText(R.id.widget_label, context.inAppLanguage().getString(R.string.total_saved))
            setTextViewText(R.id.widget_amount, texts.total)
            setTextViewText(R.id.widget_day, texts.dayLine)
            setTextViewText(R.id.widget_status, texts.todayLine)
            setProgressBar(R.id.widget_progress, 1000, (texts.part * 1000).toInt(), false)
        }
    }
}
