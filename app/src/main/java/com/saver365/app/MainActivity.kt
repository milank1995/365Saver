package com.saver365.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import com.saver365.app.ui.App
import com.saver365.app.ui.AppViewModel
import com.saver365.app.ui.ProvideTexts

/** AppCompatActivity is needed to store the language on Android 12 and older. */
class MainActivity : AppCompatActivity() {
    private val viewModel: AppViewModel by viewModels()
    private val app: SaverApp get() = application as SaverApp
    private var configuration by mutableStateOf(Configuration())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        show(resources.configuration)
        setContent { ProvideTexts(configuration, app.pickedLanguage) { App(viewModel) } }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        show(newConfig)
        app.refreshWidget()
    }

    private fun show(config: Configuration) {
        configuration = Configuration(config)
        // Android has the picked language now; from here on its own setting counts.
        if (config.locales[0].toLanguageTag() == app.pickedLanguage) app.pickedLanguage = null
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
    }

    /** Android can redraw the whole app when it stores a language, so that waits until the app is out of sight. */
    override fun onStop() {
        super.onStop()
        app.pickedLanguage?.let { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it)) }
    }
}
