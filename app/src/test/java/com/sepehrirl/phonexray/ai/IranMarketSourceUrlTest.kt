package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IranMarketSourceUrlTest {
    @Test
    fun acceptsKnownMarketplaceProductPagesAndEmallsSellerRedirects() {
        assertTrue(isAllowedIranMarketSourceUrl("https://torob.com/p/example/"))
        assertTrue(isAllowedIranMarketSourceUrl("https://www.digikala.com/product/dkp-123/example"))
        assertTrue(isAllowedIranMarketSourceUrl("https://emalls.ir/مشخصات~id~19616381"))
        assertTrue(
            isAllowedIranMarketSourceUrl(
                "https://click.emalls.ir/click?itemid=19616381&exid=304985777&shopType=1"
            )
        )
    }

    @Test
    fun rejectsUntrustedHostsAndUnsafeUrlComponents() {
        assertFalse(isAllowedIranMarketSourceUrl("http://emalls.ir/"))
        assertFalse(isAllowedIranMarketSourceUrl("https://example.com/product"))
        assertFalse(isAllowedIranMarketSourceUrl("https://click.emalls.ir/other"))
        assertFalse(isAllowedIranMarketSourceUrl("https://user:pass@emalls.ir/product"))
        assertFalse(isAllowedIranMarketSourceUrl("https://emalls.ir:8443/product"))
    }
}
