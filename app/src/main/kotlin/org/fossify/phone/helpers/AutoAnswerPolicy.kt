package org.fossify.phone.helpers

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil

/** Exact E.164 matching; deliberately reject suffix matching and dial sequences. */
object AutoAnswerPolicy {
    fun normalize(raw: String?): String? {
        if (raw.isNullOrBlank() || !raw.matches(Regex("[+0-9 ()-]+"))) return null
        val number = raw.replace(Regex("[ ()-]"), "")
        if (!number.matches(Regex("(?:0[1-9][0-9]{8,9}|\\+[1-9][0-9]{7,14})"))) return null
        return try {
            val util = PhoneNumberUtil.getInstance()
            val parsed = util.parse(number, "JP")
            if (parsed.hasExtension() || !util.isValidNumber(parsed)) null
            else util.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
        } catch (_: NumberParseException) {
            null
        }
    }

    fun shouldAnswer(
        enabled: Boolean,
        savedNumber: String,
        incomingNumber: String?,
        incoming: Boolean,
        ringing: Boolean,
        numberPresented: Boolean,
        otherCallPresent: Boolean,
        alreadyAttempted: Boolean
    ): Boolean {
        if (!enabled || !incoming || !ringing || !numberPresented || otherCallPresent || alreadyAttempted) return false
        val saved = normalize(savedNumber) ?: return false
        return normalize(incomingNumber) == saved
    }
}
