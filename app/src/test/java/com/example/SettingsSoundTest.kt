package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.ui.LudoViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsSoundTest {

    private lateinit var application: Application
    private lateinit var viewModel: LudoViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = LudoViewModel(application)
    }

    @Test
    fun testDefaultSettingsAreEnabled() {
        assertTrue("Dice sound should be enabled by default", viewModel.soundDiceEnabled.value)
        assertTrue("Move sound should be enabled by default", viewModel.soundMoveEnabled.value)
        assertTrue("Voice alert sound should be enabled by default", viewModel.soundVoiceAlertsEnabled.value)
    }

    @Test
    fun testToggleDiceSoundSettings() {
        viewModel.setSoundDiceEnabled(false)
        assertFalse("Dice sound should be disabled after toggling", viewModel.soundDiceEnabled.value)

        viewModel.setSoundDiceEnabled(true)
        assertTrue("Dice sound should be enabled after toggling back", viewModel.soundDiceEnabled.value)
    }

    @Test
    fun testToggleMoveSoundSettings() {
        viewModel.setSoundMoveEnabled(false)
        assertFalse("Move sound should be disabled after toggling", viewModel.soundMoveEnabled.value)

        viewModel.setSoundMoveEnabled(true)
        assertTrue("Move sound should be enabled after toggling back", viewModel.soundMoveEnabled.value)
    }

    @Test
    fun testToggleVoiceAlertSoundSettings() {
        viewModel.setSoundVoiceAlertsEnabled(false)
        assertFalse("Voice alerts sound should be disabled after toggling", viewModel.soundVoiceAlertsEnabled.value)

        viewModel.setSoundVoiceAlertsEnabled(true)
        assertTrue("Voice alerts sound should be enabled after toggling back", viewModel.soundVoiceAlertsEnabled.value)
    }
}
