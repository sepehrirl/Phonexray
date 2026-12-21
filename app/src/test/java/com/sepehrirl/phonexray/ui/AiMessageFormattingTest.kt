package com.sepehrirl.phonexray.ui

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiMessageFormattingTest {
    @Test
    fun formatsMarkdownBoldWithoutShowingDelimiterCharacters() {
        val formatted = formatAiMessage("باتری **خیلی داغ** شده است")

        assertEquals("باتری خیلی داغ شده است", formatted.text)
        assertTrue(formatted.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun formatsInlineCodeWithoutShowingBackticks() {
        val formatted = formatAiMessage("از دستور `adb shell` استفاده کن")

        assertEquals("از دستور adb shell استفاده کن", formatted.text)
        assertTrue(formatted.spanStyles.any { it.item.fontFamily == androidx.compose.ui.text.font.FontFamily.Monospace })
    }

    @Test
    fun leavesUnmatchedMarkdownMarkersReadable() {
        val formatted = formatAiMessage("این متن **ناقص است")

        assertEquals("این متن **ناقص است", formatted.text)
    }


    @Test
    fun autoScrollKeepsTheReaderNearTheLatestMessageWithoutForcingOlderContent() {
        assertTrue(shouldAutoScrollToLatest(lastVisibleItemIndex = 9, totalItemsCount = 10))
        assertTrue(shouldAutoScrollToLatest(lastVisibleItemIndex = 7, totalItemsCount = 10))
        assertFalse(shouldAutoScrollToLatest(lastVisibleItemIndex = 4, totalItemsCount = 10))
        assertTrue(shouldAutoScrollToLatest(lastVisibleItemIndex = -1, totalItemsCount = 0))
    }

    @Test
    fun introIsShownOnlyBeforeFirstMessageAndBeforeItWasSeen() {
        assertTrue(shouldShowAiIntro(hasSeenIntro = false, messageCount = 0))
        assertFalse(shouldShowAiIntro(hasSeenIntro = true, messageCount = 0))
        assertFalse(shouldShowAiIntro(hasSeenIntro = false, messageCount = 1))
    }

    @Test
    fun deviceSuggestionsOfferSixDistinctFollowUpsWithIcons() {
        val suggestions = suggestedPromptsFor("باتری گوشی زود خالی می‌شود", isPersian = true)

        assertEquals(6, suggestions.size)
        assertEquals(6, suggestions.map { it.text }.distinct().size)
        assertTrue(suggestions.map { it.icon }.distinct().size >= 4)
    }

    @Test
    fun deviceSuggestionsAdaptToTheLatestQuestion() {
        val batterySuggestions = suggestedPromptsFor("باتری گوشی داغ می‌شود", isPersian = true)
        val networkSuggestions = suggestedPromptsFor("وای فای قطع و وصل می‌شود", isPersian = true)

        assertTrue(batterySuggestions.any { it.text.contains("باتری") })
        assertTrue(networkSuggestions.any { it.text.contains("شبکه") || it.text.contains("وای‌فای") })
    }

    @Test
    fun deviceSuggestionsSupportEnglish() {
        val suggestions = suggestedPromptsFor("My Wi-Fi keeps disconnecting", isPersian = false)

        assertEquals(6, suggestions.size)
        assertTrue(suggestions.any { it.text.contains("network", ignoreCase = true) })
    }
}
