package com.example.data.api

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ChatRequest(
    val message: String,
    val session_context: Map<String, Any>? = null
)

@JsonClass(generateAdapter = true)
data class ChatResponse(
    val active_agent: String,
    val response_text: String,
    val session_context: Map<String, Any>? = null
)

// Helper extension functions to extract known customer parameters type-safely from the dynamic context map
fun Map<String, Any>?.getAccountNumber(): String? {
    return this?.get("account_number")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getCustomerName(): String? {
    return this?.get("name")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getPhone(): String? {
    return this?.get("phone")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getEmail(): String? {
    return this?.get("email")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getPlanTier(): String? {
    return this?.get("plan_tier")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getBillingStatus(): String? {
    return this?.get("billing_status")?.toString()?.takeIf { it.isNotBlank() }
}

fun Map<String, Any>?.getStatus(): String? {
    return this?.get("status")?.toString()?.takeIf { it.isNotBlank() }
}
