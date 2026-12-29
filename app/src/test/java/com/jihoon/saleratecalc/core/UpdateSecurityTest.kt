package com.jihoon.saleratecalc.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateSecurityTest {

    @Test
    fun manifestUrl_onlyExactGithubRawUrlAllowed() {
        assertTrue(UpdateSecurity.isAllowedManifestUrl(UpdateSecurity.MANIFEST_URL))
        assertFalse(UpdateSecurity.isAllowedManifestUrl(UpdateSecurity.MANIFEST_URL.replace("https", "http")))
        assertFalse(UpdateSecurity.isAllowedManifestUrl("https://raw.githubusercontent.com/reachman08/SafeMemo/main/releases/update.json"))
        assertFalse(UpdateSecurity.isAllowedManifestUrl("https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/update.json?x=1"))
        assertFalse(UpdateSecurity.isAllowedManifestUrl("https://evil.com/reachman08/SaleRateCalc/main/releases/update.json"))
        assertFalse(UpdateSecurity.isAllowedManifestUrl(null))
    }

    @Test
    fun currenciesUrl_onlyExactGithubRawUrlAllowed() {
        assertTrue(UpdateSecurity.isAllowedCurrenciesUrl(UpdateSecurity.CURRENCIES_URL))
        assertFalse(UpdateSecurity.isAllowedCurrenciesUrl(UpdateSecurity.MANIFEST_URL))
        assertFalse(UpdateSecurity.isAllowedCurrenciesUrl("https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/currencies.json?raw=1"))
        assertFalse(UpdateSecurity.isAllowedCurrenciesUrl(""))
    }

    @Test
    fun apkUrl_acceptsGithubAndRawUnderSaleRateCalcRepo() {
        assertTrue(
            UpdateSecurity.isAllowedApkUrl(
                "https://github.com/reachman08/SaleRateCalc/raw/main/releases/SaleRateCalc-v1.0.0.apk"
            )
        )
        assertTrue(
            UpdateSecurity.isAllowedApkUrl(
                "https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/SaleRateCalc-v1.0.0.apk"
            )
        )
    }

    @Test
    fun apkUrl_rejectsOtherRepoHostSchemeAndTraversal() {
        assertFalse(UpdateSecurity.isAllowedApkUrl("http://github.com/reachman08/SaleRateCalc/raw/main/releases/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl("https://github.com/reachman08/SafeMemo/raw/main/releases/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl("https://evil.com/reachman08/SaleRateCalc/raw/main/releases/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl("https://github.com/reachman08/SaleRateCalc/../SafeMemo/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl("https://user@github.com/reachman08/SaleRateCalc/raw/main/releases/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl("https://github.com:8443/reachman08/SaleRateCalc/raw/main/releases/a.apk"))
        assertFalse(UpdateSecurity.isAllowedApkUrl(""))
        assertFalse(UpdateSecurity.isAllowedApkUrl(null))
    }

    @Test
    fun finalUrl_onlyAllowedHttpsHosts() {
        assertTrue(UpdateSecurity.isAllowedFinalUrl("https://raw.githubusercontent.com/a/b"))
        assertTrue(UpdateSecurity.isAllowedFinalUrl("https://github.com/a/b"))
        assertTrue(UpdateSecurity.isAllowedFinalUrl("https://objects.githubusercontent.com/a/b"))
        assertFalse(UpdateSecurity.isAllowedFinalUrl("https://evil.com/a/b"))
        assertFalse(UpdateSecurity.isAllowedFinalUrl("http://github.com/a/b"))
        assertFalse(UpdateSecurity.isAllowedFinalUrl(null))
    }

    @Test
    fun isNewerVersion_strictlyGreater() {
        assertTrue(UpdateSecurity.isNewerVersion(1, 2))
        assertFalse(UpdateSecurity.isNewerVersion(1, 1))
        assertFalse(UpdateSecurity.isNewerVersion(2, 1))
    }
}
