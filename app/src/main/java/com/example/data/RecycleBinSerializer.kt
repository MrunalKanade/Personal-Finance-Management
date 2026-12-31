package com.example.data

import com.google.firebase.firestore.FieldValue
import org.json.JSONObject

object RecycleBinSerializer {

    private val allowedCollections = setOf(
        "properties",
        "fixedDeposits",
        "investments",
        "sipPlans",
        "otherAssets",
        "transactions",
        "liabilities",
        "documents",
        "reminders",
        "familyMembers",
        "valuationHistory",
        "fdRenewals",
        "investmentTxns",
        "loanRepayments"
    )

    fun isAllowedCollection(collection: String): Boolean = collection in allowedCollections

    fun encodeMap(map: Map<String, Any?>): String {
        val obj = JSONObject()
        for ((k, v) in map) {
            if (k == "createdAt" || k == "updatedAt" || k == "userId" || k == "id" || v == null) continue
            when (v) {
                is Boolean, is Int, is Long, is Double, is String -> obj.put(k, v)
                else -> obj.put(k, v.toString())
            }
        }
        return obj.toString()
    }

    fun decodeToRestoreMap(json: String, ownerUid: String, collection: String): Map<String, Any> {
        require(isAllowedCollection(collection)) { "Unsupported restore collection." }
        val obj = JSONObject(json)
        val out = mutableMapOf<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k == "createdAt" || k == "updatedAt" || k == "userId" || k == "id") continue
            val value = obj.opt(k)
            if (value == null || value === JSONObject.NULL) continue
            when (value) {
                is Boolean -> out[k] = value
                is Int -> out[k] = value.toLong()
                is Long -> out[k] = value
                is Double -> out[k] = value
                is Number -> out[k] = value.toDouble()
                is String -> out[k] = value
                else -> out[k] = value.toString()
            }
        }
        // Normalize integer-typed fields that Firestore rules expect as `int`
        when (collection) {
            "fixedDeposits" -> (out["durationMonths"] as? Number)?.let { out["durationMonths"] = it.toLong() }
            "sipPlans" -> {
                (out["installmentDay"] as? Number)?.let { out["installmentDay"] = it.toLong() }
                (out["totalInstallments"] as? Number)?.let { out["totalInstallments"] = it.toLong() }
            }
            "documents" -> (out["fileSizeBytes"] as? Number)?.let { out["fileSizeBytes"] = it.toLong() }
            "reminders" -> (out["advanceDays"] as? Number)?.let { out["advanceDays"] = it.toLong() }
        }
        // Always re-bind owner UID and server timestamps on restore (never trust serialized values)
        out["userId"] = ownerUid
        out["createdAt"] = FieldValue.serverTimestamp()
        out["updatedAt"] = FieldValue.serverTimestamp()
        return out
    }
}
