package com.saver365.app

import android.app.Application
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.saver365.app.data.Repository
import com.saver365.app.data.SaverDb
import com.saver365.app.data.SettingsStore
import com.saver365.app.widget.TodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SaverApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Picked on the language page and not stored by Android yet. */
    var pickedLanguage: String? by mutableStateOf(null)

    val repository: Repository by lazy {
        Repository(
            dao = SaverDb.open(this).dao(),
            store = SettingsStore(this),
            phoneCountry = Resources.getSystem().configuration.locales[0].country,
        )
    }

    override fun onCreate() {
        super.onCreate()
        // The widget follows every change to the savings or the country.
        scope.launch { repository.challenge.collect { TodayWidget.refresh(this@SaverApp) } }
    }

    fun refreshWidget() { scope.launch { TodayWidget.refresh(this@SaverApp) } }
}
