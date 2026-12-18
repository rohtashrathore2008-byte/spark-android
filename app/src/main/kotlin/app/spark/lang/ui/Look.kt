package app.spark.lang.ui

import android.graphics.Color
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.spark.lang.R
import app.spark.lang.core.domain.ThemeMode
import app.spark.lang.data.user.AppPrefsRepository
import app.spark.lang.ui.theme.SparkTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LookViewModel @Inject constructor(prefsRepo: AppPrefsRepository) : ViewModel() {
    val themeMode: StateFlow<ThemeMode?> = prefsRepo.prefs
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)
}

private val LIGHT_BAR = Color.argb(0xe6, 0xF5, 0xF1, 0xE8)
private val DARK_BAR = Color.argb(0x80, 0x0B, 0x0B, 0x0A)

internal fun splashOf(theme: ThemeMode): Int = when (theme) {
    ThemeMode.PHONE -> 0
    ThemeMode.DARK -> R.style.Theme_Spark_Dark
    ThemeMode.LIGHT -> R.style.Theme_Spark_Light
}

internal fun View.holdFirstFrame(ready: () -> Boolean) {
    viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean = ready().also { if (it) viewTreeObserver.removeOnPreDrawListener(this) }
    })
}

fun ComponentActivity.setSparkContent(content: @Composable () -> Unit) {
    var shown = false
    setContent {
        val mode by hiltViewModel<LookViewModel>().themeMode.collectAsStateWithLifecycle()
        val resolved = mode ?: return@setContent
        SideEffect { shown = true }
        Themed(resolved, content)
    }
    findViewById<View>(android.R.id.content).holdFirstFrame { shown }
}

@Composable
private fun ComponentActivity.Themed(mode: ThemeMode, content: @Composable () -> Unit) {
    LaunchedEffect(mode) { splashScreen.setSplashScreenTheme(splashOf(mode)) }
    val dark = when (mode) {
        ThemeMode.PHONE -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    DisposableEffect(dark) {
        enableEdgeToEdge(
            SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            SystemBarStyle.auto(LIGHT_BAR, DARK_BAR) { dark },
        )
        onDispose {}
    }
    SparkTheme(dark = dark, content = content)
}
