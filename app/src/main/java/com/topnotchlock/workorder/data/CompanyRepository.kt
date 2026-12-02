package com.topnotchlock.workorder.data

import android.content.Context
import org.json.JSONArray

/**
 * Company profiles, stored as a small JSON list in SharedPreferences.
 *
 * Same "companies" prefs file and keys as v1.0-1.7, so profiles (and uploaded logos)
 * carry over when v1.8 is installed on top of an older version.
 */
class CompanyRepository(context: Context) {

    private val prefs = context.getSharedPreferences("companies", Context.MODE_PRIVATE)

    private fun ensureSeeded() {
        if (!prefs.contains(KEY_LIST)) {
            // Fresh install: start with the three built-in profiles.
            saveList(BUILT_IN_PROFILES)
            setDefaultCompanyId(BUILT_IN_PROFILES.first().id)
            prefs.edit().putBoolean(KEY_PROFILES_V18, true).apply()
            return
        }
        if (!prefs.getBoolean(KEY_PROFILES_V18, false)) {
            // Upgrade from 1.7 or older: keep every existing company exactly as it is
            // and add the built-in profiles that aren't there yet. Runs once.
            val existing = readList()
            val existingIds = existing.map { it.id }.toSet()
            saveList(existing + BUILT_IN_PROFILES.filter { it.id !in existingIds })
            prefs.edit().putBoolean(KEY_PROFILES_V18, true).apply()
        }
    }

    private fun readList(): List<Company> {
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { Company.fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    private fun saveList(list: List<Company>) {
        prefs.edit().putString(KEY_LIST, JSONArray(list.map { it.toJson() }).toString()).apply()
    }

    fun listCompanies(): List<Company> {
        ensureSeeded()
        return readList()
    }

    fun getCompany(id: String): Company? = listCompanies().firstOrNull { it.id == id }

    fun defaultCompanyId(): String {
        ensureSeeded()
        return prefs.getString(KEY_DEFAULT, null) ?: listCompanies().firstOrNull()?.id.orEmpty()
    }

    fun defaultCompany(): Company? {
        val all = listCompanies()
        val defaultId = defaultCompanyId()
        return all.firstOrNull { it.id == defaultId } ?: all.firstOrNull()
    }

    fun setDefaultCompanyId(id: String) {
        prefs.edit().putString(KEY_DEFAULT, id).apply()
    }

    /** Updates the profile in place (keeps its position in the list) or appends a new one. */
    fun addOrUpdate(company: Company) {
        val all = listCompanies()
        val updated = if (all.any { it.id == company.id }) {
            all.map { if (it.id == company.id) company else it }
        } else {
            all + company
        }
        saveList(updated)
    }

    fun delete(id: String) {
        val remaining = listCompanies().filter { it.id != id }
        saveList(remaining)
        if (defaultCompanyId() == id) setDefaultCompanyId(remaining.firstOrNull()?.id.orEmpty())
    }

    /** Turns a display name into a unique id. */
    fun newId(name: String): String {
        val base = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "company" }
        val taken = listCompanies().map { it.id }.toSet()
        var candidate = base
        var suffix = 1
        while (candidate in taken) {
            suffix += 1
            candidate = "${base}_$suffix"
        }
        return candidate
    }

    companion object {
        private const val KEY_LIST = "list"
        private const val KEY_DEFAULT = "default_id"
        private const val KEY_PROFILES_V18 = "profiles_v18_seeded"

        const val TNL_PHONE = "(800)-381-7033"

        /** The company profiles that ship with the app (added in v1.8). */
        val BUILT_IN_PROFILES = listOf(
            Company(
                id = Company.TNL_AUSTIN_ID,
                name = "The Top Notch Lock",
                phone = TNL_PHONE,
                address = "14425 Falcon Head Blvd\nBuilding E Suite 100\nAustin TX 78378"
            ),
            Company(
                id = Company.TNL_PHOENIX_ID,
                name = "Top Notch Lock LLC",
                phone = TNL_PHONE,
                address = "4435 E Chandler Blvd\nPhoenix AZ 85048"
            ),
            Company(
                id = Company.DONE_RIGHT_ID,
                name = "Done Right Locksmith LLC",
                phone = "",
                address = "1617 Park Place Ave\nSuite 110\nFort Worth TX 76110"
            )
        )
    }
}
