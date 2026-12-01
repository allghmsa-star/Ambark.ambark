package com.example

import com.example.data.RechargeHistoryEntity
import com.example.domain.CardCodeValidation
import com.example.domain.Carrier
import com.example.domain.UssdFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UssdFormatterLogicTest {

    @Test
    fun `libyana formats 120 prefix and preserves leading zeros and hash`() {
        val ussd = UssdFormatter.formatRechargeUssd(Carrier.LIBYANA, "0001234567890")
        assertEquals("*120*0001234567890#", ussd)
    }

    @Test
    fun `almadar formats 112 prefix and preserves leading zeros and hash`() {
        val ussd = UssdFormatter.formatRechargeUssd(Carrier.ALMADAR, "009876543210")
        assertEquals("*112*009876543210#", ussd)
    }

    @Test
    fun `carriers do not mix USSD prefixes`() {
        val card = "0123456789012"
        assertEquals("*120*$card#", UssdFormatter.formatRechargeUssd(Carrier.LIBYANA, card))
        assertEquals("*112*$card#", UssdFormatter.formatRechargeUssd(Carrier.ALMADAR, card))
    }

    @Test
    fun `validateCardCode does not impose arbitrary length restriction`() {
        listOf("1", "012345678901", "1234567890123", "00123456789012345678").forEach { code ->
            val validation = UssdFormatter.validateCardCode(code)
            assertTrue("Expected $code to be valid", validation is CardCodeValidation.Valid)
            assertEquals(code, (validation as CardCodeValidation.Valid).cardCode)
        }
    }

    @Test
    fun `validateCardCode rejects empty and non-digit inputs`() {
        assertEquals(CardCodeValidation.Empty, UssdFormatter.validateCardCode(""))
        assertEquals(CardCodeValidation.NonDigits, UssdFormatter.validateCardCode("1234abc"))
        assertEquals(CardCodeValidation.NonDigits, UssdFormatter.validateCardCode("1234-5678"))
        assertEquals(CardCodeValidation.NonDigits, UssdFormatter.validateCardCode(" 123456"))
        assertEquals(CardCodeValidation.NonDigits, UssdFormatter.validateCardCode("*120*123#"))
    }

    @Test
    fun `history entity schema never stores card code or USSD code`() {
        val fieldNames = RechargeHistoryEntity::class.java.declaredFields
            .filter { !it.isSynthetic && !java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .toSet()
        assertEquals(setOf("id", "carrierId", "timestampMillis", "status"), fieldNames)
    }
}
