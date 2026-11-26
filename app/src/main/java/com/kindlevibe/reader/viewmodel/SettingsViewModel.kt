package com.kindlevibe.reader.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kindlevibe.reader.core.KindleVibeApp
import com.kindlevibe.reader.data.prefs.UserPrefs
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {

    private val prefsStore = KindleVibeApp.prefsStore

    val userPrefs: StateFlow<UserPrefs> = prefsStore.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPrefs("day", 1.0f, 1.4f, 1.0f, true)
    )

    fun updateTheme(theme: String) {
        viewModelScope.launch { prefsStore.updateTheme(theme) }
    }

    fun updateFontSize(size: Float) {
        viewModelScope.launch { prefsStore.updateFontSize(size) }
    }

    fun updateLineHeight(height: Float) {
        viewModelScope.launch { prefsStore.updateLineHeight(height) }
    }

    fun updatePageMargins(margins: Float) {
        viewModelScope.launch { prefsStore.updatePageMargins(margins) }
    }

    fun updatePagedMode(paged: Boolean) {
        viewModelScope.launch { prefsStore.updatePagedMode(paged) }
    }

    fun resetDefaults() {
        viewModelScope.launch { prefsStore.resetAll() }
    }
}
