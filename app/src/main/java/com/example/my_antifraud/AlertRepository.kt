package com.example.my_antifraud

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object AlertRepository {
    private const val MAX_ITEMS = 100
    private const val PREFS_NAME = "alert_history"
    private const val KEY_ALERTS = "alerts_json"

    private val _alerts = MutableStateFlow<List<AlertItem>>(emptyList())
    val alerts: StateFlow<List<AlertItem>> = _alerts.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        _alerts.value = loadAlerts()
    }

    fun addAlert(alert: AlertItem) {
        val updated = listOf(alert) + _alerts.value
        _alerts.value = updated.take(MAX_ITEMS)
        persistAlerts(_alerts.value.filterNot { it.isTest })
    }

    fun clearAlerts(removeTestAlerts: Boolean = true) {
        val updated = if (removeTestAlerts) {
            emptyList()
        } else {
            _alerts.value.filter { it.isTest }
        }
        _alerts.value = updated
        persistAlerts(updated.filterNot { it.isTest })
    }

    private fun loadAlerts(): List<AlertItem> {
        val context = appContext ?: return emptyList()
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ALERTS, null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        AlertItem(
                            source = item.optString("source"),
                            sender = item.optString("sender"),
                            content = item.optString("content"),
                            riskScore = item.optInt("riskScore"),
                            reasons = item.optJSONArray("reasons")
                                ?.let { reasons ->
                                    buildList {
                                        for (reasonIndex in 0 until reasons.length()) {
                                            add(reasons.optString(reasonIndex))
                                        }
                                    }
                                }
                                ?: emptyList(),
                            timestampMs = item.optLong("timestampMs"),
                            isTest = item.optBoolean("isTest", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistAlerts(alerts: List<AlertItem>) {
        val context = appContext ?: return
        val json = JSONArray()
        alerts.take(MAX_ITEMS).forEach { alert ->
            json.put(
                JSONObject().apply {
                    put("source", alert.source)
                    put("sender", alert.sender)
                    put("content", alert.content)
                    put("riskScore", alert.riskScore)
                    put("timestampMs", alert.timestampMs)
                    put("isTest", alert.isTest)
                    put("reasons", JSONArray(alert.reasons))
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALERTS, json.toString())
            .apply()
    }
}
