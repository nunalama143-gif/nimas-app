package com.nimasapp.ui.navigation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

private const val AdminPrefsName = "nimas_admin_local"
private const val AdminUsersKey = "admin_users_json"
private const val AdminMainPinKey = "admin_main_pin"
private const val AdminVerifyPinKey = "admin_verify_pin"

const val DefaultAdminMainPin = "12345"
const val DefaultAdminPassword = ""

data class AdminManagedUser(
    val id: Long,
    val restaurantName: String,
    val ownerName: String,
    val pin: String
) {
    val displayName: String
        get() = "$restaurantName • $ownerName"
}

fun loadAdminManagedUsers(context: Context): List<AdminManagedUser> {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    val rawJson = prefs.getString(AdminUsersKey, null).orEmpty()
    if (rawJson.isBlank()) return emptyList()

    return try {
        val jsonArray = JSONArray(rawJson)
        buildList {
            for (index in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(index) ?: continue
                add(
                    AdminManagedUser(
                        id = obj.optLong("id", System.currentTimeMillis() + index),
                        restaurantName = obj.optString("restaurantName")
                            .ifBlank { obj.optString("businessName") }
                            .ifBlank { obj.optString("username") }
                            .trim(),
                        ownerName = obj.optString("ownerName")
                            .ifBlank {
                                val first = obj.optString("firstName").trim()
                                val last = obj.optString("lastName").trim()
                                "$first $last".trim()
                            }
                            .trim(),
                        pin = obj.optString("pin").trim()
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun saveAdminManagedUsers(context: Context, users: List<AdminManagedUser>) {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    val jsonArray = JSONArray()
    users.forEach { user ->
        val obj = JSONObject()
            .put("id", user.id)
            .put("restaurantName", user.restaurantName)
            .put("ownerName", user.ownerName)
            .put("pin", user.pin)
        jsonArray.put(obj)
    }
    prefs.edit().putString(AdminUsersKey, jsonArray.toString()).apply()
}

fun findManagedUserByPin(context: Context, pin: String): AdminManagedUser? {
    return loadAdminManagedUsers(context).firstOrNull { it.pin == pin }
}

fun hasManagedPin(context: Context, pin: String): Boolean {
    return loadAdminManagedUsers(context).any { it.pin == pin }
}

fun loadAdminMainPin(context: Context): String {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    return prefs.getString(AdminMainPinKey, DefaultAdminMainPin) ?: DefaultAdminMainPin
}

fun loadAdminPassword(context: Context): String {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    return prefs.getString(AdminVerifyPinKey, DefaultAdminPassword) ?: DefaultAdminPassword
}

fun hasAdminPassword(context: Context): Boolean {
    return loadAdminPassword(context).isNotBlank()
}

fun saveAdminSecurityPins(context: Context, mainPin: String, verifyPin: String) {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    prefs.edit()
        .putString(AdminMainPinKey, mainPin)
        .putString(AdminVerifyPinKey, verifyPin)
        .apply()
}

fun saveAdminMainPin(context: Context, mainPin: String) {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    prefs.edit().putString(AdminMainPinKey, mainPin).apply()
}

fun saveAdminPassword(context: Context, password: String) {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    prefs.edit().putString(AdminVerifyPinKey, password).apply()
}
