package com.roamies.freefall.settings

import com.roamies.freefall.feature.settings.LicensesCatalog
import org.junit.Assert.assertTrue
import org.junit.Test

class LicensesCatalogTest {

    @Test
    fun includesAgplAndCoreAndroidAttributionsWithNoEmptyFields() {
        assertTrue(LicensesCatalog.ENTRIES.any { it.license == "AGPL-3.0" })
        assertTrue(LicensesCatalog.ENTRIES.any { it.component.contains("ML Kit") })
        assertTrue(LicensesCatalog.ENTRIES.any { it.component.contains("OkHttp") })
        assertTrue(
            LicensesCatalog.ENTRIES.all {
                it.component.isNotBlank() && it.license.isNotBlank() && it.role.isNotBlank() && it.origin.isNotBlank()
            }
        )
    }
}
