package com.example.domain

import android.net.Uri

sealed interface CardCodeValidation {
    data class Valid(val cardCode: String) : CardCodeValidation
    data object Empty : CardCodeValidation
    data object NonDigits : CardCodeValidation
}

object UssdFormatter {

    fun validateCardCode(input: String): CardCodeValidation {
        if (input.isEmpty()) {
            return CardCodeValidation.Empty
        }
        if (!input.all { it in '0'..'9' }) {
            return CardCodeValidation.NonDigits
        }
        return CardCodeValidation.Valid(input)
    }

    /**
     * Formats the exact carrier recharge USSD code while preserving all leading zeros
     * and the trailing '#' character.
     *
     * Libyana: *120*CARD_CODE#
     * Almadar: *112*CARD_CODE#
     */
    fun formatRechargeUssd(carrier: Carrier, cardCode: String): String {
        require(validateCardCode(cardCode) is CardCodeValidation.Valid) {
            "Card code must contain ASCII digits 0-9 only and must not be empty."
        }
        return "*${carrier.ussdPrefix}*$cardCode#"
    }

    /**
     * Builds a tel: URI using Uri.fromParts so '#' is percent-encoded (%23)
     * and preserved instead of being stripped as a URI fragment.
     */
    fun buildDialUri(ussdCode: String): Uri {
        return Uri.fromParts("tel", ussdCode, null)
    }
}
