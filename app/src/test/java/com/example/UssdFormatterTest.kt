package com.example

import android.content.Intent
import com.example.domain.Carrier
import com.example.domain.UssdFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UssdFormatterTest {

    @Test
    fun `buildDialUri preserves hash as encoded fragment-safe tel URI`() {
        val ussd = UssdFormatter.formatRechargeUssd(Carrier.LIBYANA, "00123456")
        val uri = UssdFormatter.buildDialUri(ussd)
        val dialIntent = Intent(Intent.ACTION_DIAL, uri)

        assertEquals(Intent.ACTION_DIAL, dialIntent.action)
        assertEquals("tel", uri.scheme)
        assertEquals("*120*00123456#", uri.schemeSpecificPart)
        assertTrue(uri.toString().endsWith("%23"))
    }
}
