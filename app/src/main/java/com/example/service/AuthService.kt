package com.example.service

import android.content.Context
import android.content.SharedPreferences
import com.example.data.UserProfile
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object AuthService {
    private const val PREFS_NAME = "creatorflow_auth_prefs"
    private const val KEY_JWT_TOKEN = "jwt_token"
    private const val KEY_USER_PROFILE = "user_profile"

    private lateinit var prefs: SharedPreferences
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val userAdapter = moshi.adapter(UserProfile::class.java)

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isLoggedIn(): Boolean {
        return getJwtToken() != null
    }

    fun getJwtToken(): String? {
        return prefs.getString(KEY_JWT_TOKEN, null)
    }

    fun getUserProfile(): UserProfile? {
        val json = prefs.getString(KEY_USER_PROFILE, null) ?: return null
        return try {
            userAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun login(email: String, name: String): UserProfile {
        val dummyToken = "jwt_token_simulated_for_$email"
        val profile = UserProfile(
            email = email,
            name = name,
            niche = "Agency Owner",
            targetAudience = "Commerce Brands",
            platforms = "LinkedIn,X"
        )
        prefs.edit()
            .putString(KEY_JWT_TOKEN, dummyToken)
            .putString(KEY_USER_PROFILE, userAdapter.toJson(profile))
            .apply()
        return profile
    }

    fun signup(email: String, name: String, niche: String, audience: String, platforms: List<String>): UserProfile {
        val dummyToken = "jwt_token_simulated_for_$email"
        val profile = UserProfile(
            email = email,
            name = name,
            niche = niche,
            targetAudience = audience,
            platforms = platforms.joinToString(",")
        )
        prefs.edit()
            .putString(KEY_JWT_TOKEN, dummyToken)
            .putString(KEY_USER_PROFILE, userAdapter.toJson(profile))
            .apply()
        return profile
    }

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString(KEY_USER_PROFILE, userAdapter.toJson(profile))
            .apply()
    }

    fun logout() {
        prefs.edit()
            .remove(KEY_JWT_TOKEN)
            .remove(KEY_USER_PROFILE)
            .apply()
    }
}
