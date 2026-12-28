package com.example.firebase

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

object AppAnalytics {
    private fun instance(context: Context): FirebaseAnalytics? {
        return runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) return null
            FirebaseAnalytics.getInstance(context.applicationContext)
        }.getOrNull()
    }

    fun logScreenView(context: Context, screenName: String) {
        val analytics = instance(context) ?: return
        runCatching {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
            }
            analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }
    }

    fun logEvent(context: Context, name: String) {
        val analytics = instance(context) ?: return
        runCatching {
            analytics.logEvent(name, null)
        }
    }
}
