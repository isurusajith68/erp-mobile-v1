package com.example.erpmobile.utils

import android.content.Context
import android.content.SharedPreferences

object SharedPrefHelper {

    private const val PREF_NAME = "ERP_APP"
    private const val KEY_USERNAME = "username"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_ORG_NAME = "org_name"
    private const val KEY_SCHEMA = "schema"
    private const val KEY_TOKEN = "token"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun saveUser(
        context: Context,
        username: String?,
        userId: Int,
        orgName: String?,
        schema: String?
    ) {
        val editor = getPrefs(context).edit()
        editor.putString(KEY_USERNAME, username)
        editor.putInt(KEY_USER_ID, userId)
        editor.putString(KEY_ORG_NAME, orgName)
        editor.putString(KEY_SCHEMA, schema)
        editor.apply()
    }

    fun saveToken(context: Context, token: String?) {
        val editor = getPrefs(context).edit()
        editor.putString(KEY_TOKEN, token)
        editor.apply()
    }

    fun getUsername(context: Context): String? {
        return getPrefs(context).getString(KEY_USERNAME, null)
    }

    fun getUserId(context: Context): Int {
        return getPrefs(context).getInt(KEY_USER_ID, -1)
    }

    fun getOrgName(context: Context): String? {
        return getPrefs(context).getString(KEY_ORG_NAME, null)
    }

    fun getSchema(context: Context): String? {
        return getPrefs(context).getString(KEY_SCHEMA, null)
    }

    fun getToken(context: Context): String? {
        return getPrefs(context).getString(KEY_TOKEN, null)
    }

    fun clear(context: Context) {
        getPrefs(context).edit().clear().apply()
    }
}
