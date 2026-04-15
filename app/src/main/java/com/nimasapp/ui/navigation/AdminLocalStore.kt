package com.nimasapp.ui.navigation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

private const val AdminPrefsName = "nimas_admin_local"
private const val AdminUsersKey = "admin_users_json"
private const val AdminMainPinKey = "admin_main_pin"
private const val AdminVerifyPinKey = "admin_verify_pin"

const val DefaultAdminMainPin = "12345"
const val DefaultAdminPassword = "12345"

data class AdminManagedUser(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val username: String,
    val pin: String
) {
    val fullName: String
        get() = "$firstName $lastName".trim()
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
                        firstName = obj.optString("firstName").trim(),
                        lastName = obj.optString("lastName").trim(),
                        username = obj.optString("username").trim(),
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
            .put("firstName", user.firstName)
            .put("lastName", user.lastName)
            .put("username", user.username)
            .put("pin", user.pin)
        jsonArray.put(obj)
    }
    prefs.edit().putString(AdminUsersKey, jsonArray.toString()).apply()
}

fun findManagedUserByCredentials(context: Context, username: String, pin: String): AdminManagedUser? {
    return loadAdminManagedUsers(context).firstOrNull { it.username == username && it.pin == pin }
}

fun hasManagedUsername(context: Context, username: String): Boolean {
    return loadAdminManagedUsers(context).any { it.username == username }
}

fun loadAdminMainPin(context: Context): String {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    return prefs.getString(AdminMainPinKey, DefaultAdminMainPin) ?: DefaultAdminMainPin
}

fun loadAdminPassword(context: Context): String {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    return prefs.getString(AdminVerifyPinKey, DefaultAdminPassword) ?: DefaultAdminPassword
}

fun saveAdminSecurityPins(context: Context, mainPin: String, verifyPin: String) {
    val prefs = context.getSharedPreferences(AdminPrefsName, Context.MODE_PRIVATE)
    prefs.edit()
        .putString(AdminMainPinKey, mainPin)
        .putString(AdminVerifyPinKey, verifyPin)
        .apply()
}
