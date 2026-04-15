package com.example.my_antifraud

import android.content.Context
import android.content.SharedPreferences

object CallSettings {
    private const val PREFS_NAME = "call_fraud_settings"
    private const val KEY_PRE_ANSWER_ENABLED = "pre_answer_enabled"
    private const val KEY_AUTO_BLOCK_ENABLED = "auto_block_enabled"
    private const val KEY_IN_CALL_ENABLED = "in_call_enabled"

    const val WARN_THRESHOLD = 40
    const val BLOCK_THRESHOLD = 70

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var preAnswerEnabled: Boolean
        get() = _prefs?.getBoolean(KEY_PRE_ANSWER_ENABLED, true) ?: true
        set(value) { _prefs?.edit()?.putBoolean(KEY_PRE_ANSWER_ENABLED, value)?.apply() }

    var autoBlockEnabled: Boolean
        get() = _prefs?.getBoolean(KEY_AUTO_BLOCK_ENABLED, false) ?: false
        set(value) { _prefs?.edit()?.putBoolean(KEY_AUTO_BLOCK_ENABLED, value)?.apply() }

    var inCallEnabled: Boolean
        get() = _prefs?.getBoolean(KEY_IN_CALL_ENABLED, true) ?: true
        set(value) { _prefs?.edit()?.putBoolean(KEY_IN_CALL_ENABLED, value)?.apply() }

    @Volatile
    private var _prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (_prefs == null) {
            _prefs = prefs(context)
        }
    }
}
