package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyJsonTest {

    private val sample = """
        {
          "version": 1,
          "currencies": [
            {"code":"EUR","symbol":"€","nameKo":"유로","nameJa":"ユーロ","nameEn":"Euro","decimals":2,"flag":"🇪🇺"},
            {"code":"GBP","symbol":"£","nameKo":"영국 파운드","nameJa":"英ポンド","nameEn":"British Pound","decimals":2,"flag":"🇬🇧"},
            {"code":"CNY","symbol":"CN¥","nameKo":"중국 위안","nameJa":"中国人民元","nameEn":"Chinese Yuan","decimals":2,"flag":"🇨🇳"},
            {"code":"TWD","symbol":"NT$","nameKo":"대만 달러","nameJa":"台湾ドル","nameEn":"Taiwan Dollar","decimals":2,"flag":"🇹🇼"},
            {"code":"THB","symbol":"฿","nameKo":"태국 바트","nameJa":"タイバーツ","nameEn":"Thai Baht","decimals":2,"flag":"🇹🇭"},
            {"code":"VND","symbol":"₫","nameKo":"베트남 동","nameJa":"ベトナムドン","nameEn":"Vietnamese Dong","decimals":0,"flag":"🇻🇳"},
            {"code":"CAD","symbol":"C$","nameKo":"캐나다 달러","nameJa":"カナダドル","nameEn":"Canadian Dollar","decimals":2,"flag":"🇨🇦"},
            {"code":"AUD","symbol":"A$","nameKo":"호주 달러","nameJa":"豪ドル","nameEn":"Australian Dollar","decimals":2,"flag":"🇦🇺"}
          ]
        }
    """.trimIndent()

    @Test
    fun parse_readsAllEightExtraCurrencies() {
        val list = CurrencyJson.parse(sample)
        assertNotNull(list)
        assertEquals(8, list!!.size)
        val eur = list.first { it.code == "EUR" }
        assertEquals("€", eur.symbol)
        assertEquals("유로", eur.nameKo)
        assertEquals("ユーロ", eur.nameJa)
        assertEquals("Euro", eur.nameEn)
        assertEquals(2, eur.decimals)
        assertEquals("🇪🇺", eur.flag)
        val vnd = list.first { it.code == "VND" }
        assertEquals(0, vnd.decimals)
    }

    @Test
    fun parse_acceptsTopLevelArray() {
        val list = CurrencyJson.parse("""[{"code":"EUR","symbol":"€","nameKo":"유로","nameJa":"ユーロ","nameEn":"Euro","decimals":2,"flag":"🇪🇺"}]""")
        assertEquals(1, list?.size)
    }

    @Test
    fun parse_skipsInvalidEntries() {
        val json = """
            {"currencies":[
              {"code":"EU","symbol":"€","decimals":2},
              {"code":"eur","symbol":"€","decimals":2},
              {"code":"E1R","symbol":"€","decimals":2},
              {"code":"EUR","symbol":"","decimals":2},
              {"code":"GBP","symbol":"£","decimals":5},
              {"code":"GBP","symbol":"£","decimals":-1},
              {"code":"JPY","symbol":"¥","decimals":0},
              "not an object",
              {"code":"CAD","symbol":"C$","decimals":2}
            ]}
        """.trimIndent()
        val list = CurrencyJson.parse(json)
        assertNotNull(list)
        assertEquals(listOf("JPY", "CAD"), list!!.map { it.code })
    }

    @Test
    fun parse_returnsNullForBrokenInput() {
        assertNull(CurrencyJson.parse(null))
        assertNull(CurrencyJson.parse(""))
        assertNull(CurrencyJson.parse("not json"))
        assertNull(CurrencyJson.parse("""{"version":1}"""))
        assertNull(CurrencyJson.parse("""{"currencies":[]}"""))
        assertNull(CurrencyJson.parse("""{"currencies":"nope"}"""))
    }

    @Test
    fun mergeWithBuiltIn_putsBuiltInsFirst_andSkipsDuplicateCodes() {
        val remote = CurrencyJson.parse(sample)!! + BuiltInCurrencies.KRW
        val merged = CurrencyJson.mergeWithBuiltIn(remote)
        assertEquals(listOf("KRW", "USD", "JPY", "EUR", "GBP", "CNY", "TWD", "THB", "VND", "CAD", "AUD"), merged.map { it.code })
        // 내장 KRW 가 우선
        assertEquals("₩", merged.first().symbol)
    }

    @Test
    fun mergeWithBuiltIn_nullFallsBackToBuiltIns() {
        assertEquals(BuiltInCurrencies.ALL, CurrencyJson.mergeWithBuiltIn(null))
        assertEquals(BuiltInCurrencies.ALL, CurrencyJson.mergeWithBuiltIn(emptyList()))
    }

    @Test
    fun extrasOnly_removesBuiltIns_andDedupes() {
        val remote = CurrencyJson.parse(sample)!! + BuiltInCurrencies.JPY + BuiltInCurrencies.JPY
        val extras = CurrencyJson.extrasOnly(remote)
        assertEquals(8, extras.size)
        assertTrue(extras.none { it.code == "JPY" })
        assertEquals(extras.size, extras.map { it.code }.toSet().size)
        assertTrue(CurrencyJson.extrasOnly(null).isEmpty())
    }

    @Test
    fun currency_namesSwitchByLanguage() {
        val eur = CurrencyJson.parse(sample)!!.first()
        assertEquals("유로", eur.name("ko"))
        assertEquals("ユーロ", eur.name("ja"))
        assertEquals("Euro", eur.name("en"))
        // 알 수 없는 언어는 한국어
        assertEquals("유로", eur.name("fr"))
    }
}
