package com.example.my_antifraud

import android.content.Context
import android.database.Cursor
import android.provider.CallLog
import android.provider.ContactsContract

data class PreCallFeatures(
    val phoneNumber: String,
    val isHiddenNumber: Boolean,
    val isInContacts: Boolean,
    val recentCallCount: Int,
    val repeatInShortWindowCount: Int,
    val countryCode: String,
    val isVoipPrefix: Boolean,
    val suspiciousPrefix: Boolean
)

object PreCallFeatureExtractor {

    private val VOIP_PREFIXES = setOf("8800", "804", "805", "806")
    private val SUSPICIOUS_PREFIXES = setOf("8900", "8901", "8902")

    fun extract(context: Context, rawNumber: String?): PreCallFeatures {
        val number = rawNumber?.trim() ?: ""
        val isHidden = number.isBlank() || number == "-1" || number == "Unknown"

        val normalized = normalizeNumber(number)
        val countryCode = detectCountryCode(normalized)
        val prefix4 = normalized.take(4).trimStart('+')
        val prefix3 = normalized.take(3).trimStart('+')

        val isVoip = prefix4 in VOIP_PREFIXES || prefix3 in VOIP_PREFIXES
        val suspiciousPrefix = prefix4 in SUSPICIOUS_PREFIXES

        val inContacts = if (isHidden) false else isNumberInContacts(context, number)
        val (recentCount, shortWindowCount) = if (isHidden) 0 to 0
        else queryCallHistory(context, number)

        return PreCallFeatures(
            phoneNumber = number,
            isHiddenNumber = isHidden,
            isInContacts = inContacts,
            recentCallCount = recentCount,
            repeatInShortWindowCount = shortWindowCount,
            countryCode = countryCode,
            isVoipPrefix = isVoip,
            suspiciousPrefix = suspiciousPrefix
        )
    }

    private fun normalizeNumber(number: String): String {
        return number.replace(Regex("[\\s\\-().]"), "")
    }

    private fun detectCountryCode(normalized: String): String {
        return when {
            normalized.startsWith("+7") || normalized.startsWith("8") -> "RU"
            normalized.startsWith("+380") -> "UA"
            normalized.startsWith("+375") -> "BY"
            normalized.startsWith("+1") -> "US"
            else -> "UNKNOWN"
        }
    }

    private fun isNumberInContacts(context: Context, number: String): Boolean {
        return try {
            val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
                .buildUpon().appendPath(number).build()
            val cursor: Cursor? = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null, null, null
            )
            cursor?.use { it.count > 0 } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun queryCallHistory(context: Context, number: String): Pair<Int, Int> {
        return try {
            val nowMs = System.currentTimeMillis()
            val window7d = nowMs - 7L * 24 * 60 * 60 * 1000
            val window30min = nowMs - 30L * 60 * 1000

            val cursor: Cursor? = context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.DATE, CallLog.Calls.TYPE),
                "${CallLog.Calls.NUMBER} = ? AND ${CallLog.Calls.DATE} > ?",
                arrayOf(number, window7d.toString()),
                "${CallLog.Calls.DATE} DESC"
            )

            var total = 0
            var shortWindow = 0
            cursor?.use {
                val dateIdx = it.getColumnIndex(CallLog.Calls.DATE)
                val typeIdx = it.getColumnIndex(CallLog.Calls.TYPE)
                while (it.moveToNext()) {
                    val type = if (typeIdx >= 0) it.getInt(typeIdx) else -1
                    if (type == CallLog.Calls.INCOMING_TYPE || type == CallLog.Calls.MISSED_TYPE) {
                        total++
                        val date = if (dateIdx >= 0) it.getLong(dateIdx) else 0L
                        if (date >= window30min) shortWindow++
                    }
                }
            }
            total to shortWindow
        } catch (_: Exception) {
            0 to 0
        }
    }
}
