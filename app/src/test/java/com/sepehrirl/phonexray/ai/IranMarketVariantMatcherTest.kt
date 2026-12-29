package com.sepehrirl.phonexray.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IranMarketVariantMatcherTest {
    @Test
    fun acceptsExactSamsungModelCodeAliasAndCapacities() {
        assertTrue(
            isExactDigikalaVariant(
                title = "گوشی موبایل سامسونگ مدل Galaxy A15 4G ظرفیت 128 گیگابایت رم 6 گیگابایت",
                brand = "Samsung",
                model = "SM-A155F",
                ramGb = 6,
                storageGb = 128
            )
        )
    }

    @Test
    fun rejectsWrongNetworkVariantForKnownModelCode() {
        assertFalse(
            isExactDigikalaVariant(
                title = "گوشی سامسونگ Galaxy A15 5G ظرفیت 128 گیگابایت رم 6 گیگابایت",
                brand = "Samsung",
                model = "SM-A155F",
                ramGb = 6,
                storageGb = 128
            )
        )
    }

    @Test
    fun rejectsWrongRamOrStorage() {
        val title = "Samsung Galaxy A15 4G 8GB RAM 256GB"
        assertFalse(isExactDigikalaVariant(title, "Samsung", "Galaxy A15 4G", 6, 128))
        assertFalse(isExactDigikalaVariant(title, "Samsung", "Galaxy A15 4G", 8, 128))
    }

    @Test
    fun acceptsPersianDigitsAndSlashCapacityNotation() {
        assertTrue(
            isExactDigikalaVariant(
                title = "سامسونگ Galaxy A15 4G رم ۶/۱۲۸ گیگابایت",
                brand = "Samsung",
                model = "Galaxy A15 4G",
                ramGb = 6,
                storageGb = 128
            )
        )
    }

    @Test
    fun acceptsCompactRamStorageNotationWithGbSuffixes() {
        assertTrue(isExactDigikalaVariant("Samsung Galaxy A15 4G 6GB/128GB", "Samsung", "Galaxy A15 4G", 6, 128))
        assertTrue(isExactDigikalaVariant("Samsung Galaxy A15 4G 6/128", "Samsung", "Galaxy A15 4G", 6, 128))
    }

    @Test
    fun matchesSamsungModelCodeToCommonRetailerTitleFormats() {
        assertTrue(isExactDigikalaVariant("Samsung A15 4G 128GB/6GB", "Samsung", "SM-A155F", 6, 128))
        assertFalse(isExactDigikalaVariant("Samsung Galaxy A15 5G 128GB/6GB", "Samsung", "SM-A155F", 6, 128))
    }

    @Test
    fun rejectsUsedAndRefurbishedListingsEvenWhenVariantMatches() {
        val titles = listOf(
            "Samsung Galaxy A15 4G 6GB RAM 128GB کارکرده",
            "Samsung Galaxy A15 4G 6GB RAM 128GB دست دوم",
            "Samsung Galaxy A15 4G 6GB RAM 128GB refurbished",
            "Samsung Galaxy A15 4G 6GB RAM 128GB used"
        )
        titles.forEach { title ->
            assertFalse(isExactDigikalaVariant(title, "Samsung", "Galaxy A15 4G", 6, 128))
        }
    }

    @Test
    fun rejectsDifferentBrandEvenWhenModelAndCapacitiesMatch() {
        assertFalse(
            isExactDigikalaVariant(
                title = "Xiaomi Redmi Note 13 6GB RAM 128GB",
                brand = "Samsung",
                model = "Redmi Note 13",
                ramGb = 6,
                storageGb = 128
            )
        )
    }
}
