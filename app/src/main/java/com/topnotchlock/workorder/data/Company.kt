package com.topnotchlock.workorder.data

import org.json.JSONObject

/**
 * One company profile this app can generate work orders for. Everything here prints in
 * the PDF header when the profile is selected: name, phone, mailing address and logo.
 *
 * [address] is free text, one line per row exactly as it should print.
 * [logoPath] is an absolute path to an uploaded logo (see [LogoStore]); blank means
 * "no uploaded logo" (Top Notch Lock profiles then fall back to the bundled logo).
 */
data class Company(
    val id: String,
    val name: String,
    val phone: String,
    val address: String = "",
    val logoPath: String = "",
    val headerLogo: Boolean = true,
    val watermark: Boolean = true
) {
    /** Profiles that use the bundled Top Notch Lock logo until a custom one is uploaded. */
    val isTopNotch: Boolean get() = id in TOP_NOTCH_IDS

    /** Address split into the non-blank lines that print under the company name. */
    val addressLines: List<String>
        get() = address.lines().map { it.trim() }.filter { it.isNotEmpty() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("phone", phone)
        put("address", address)
        put("logoPath", logoPath)
        put("headerLogo", headerLogo)
        put("watermark", watermark)
    }

    companion object {
        const val TOP_NOTCH_ID = "top_notch_lock"
        const val TNL_AUSTIN_ID = "the_top_notch_lock_austin"
        const val TNL_PHOENIX_ID = "top_notch_lock_llc_phoenix"
        const val DONE_RIGHT_ID = "done_right_locksmith_llc"

        private val TOP_NOTCH_IDS = setOf(TOP_NOTCH_ID, TNL_AUSTIN_ID, TNL_PHOENIX_ID)

        fun fromJson(json: JSONObject): Company = Company(
            id = json.optString("id"),
            name = json.optString("name"),
            phone = json.optString("phone"),
            address = json.optString("address"),
            logoPath = json.optString("logoPath"),
            headerLogo = json.optBoolean("headerLogo", true),
            watermark = json.optBoolean("watermark", true)
        )
    }
}
