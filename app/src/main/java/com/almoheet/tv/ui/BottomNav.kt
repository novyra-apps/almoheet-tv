package com.almoheet.tv.ui

import android.app.Activity
import android.content.Intent
import android.view.View
import com.almoheet.tv.R

/**
 * Style C floating dock. Purely a navigation shortcut: it never changes the
 * layout of the screen it sits on.
 */
object BottomNav {

    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    fun bind(activity: Activity, current: String) {
        val dock = activity.findViewById<View>(R.id.bottomNav) ?: return
        val items = mapOf(
            HOME to R.id.navHome,
            LIBRARY to R.id.navLibrary,
            SEARCH to R.id.navSearch,
            SETTINGS to R.id.navSettings
        )
        for ((key, id) in items) {
            val item = dock.findViewById<View>(id) ?: continue
            item.isSelected = key == current
            if (key == current) {
                item.setOnClickListener(null)
            } else {
                item.setOnClickListener { open(activity, key) }
            }
        }
    }

    private fun open(activity: Activity, key: String) {
        val target = when (key) {
            HOME -> HomeActivity::class.java
            LIBRARY -> MediaCatalogActivity::class.java
            SEARCH -> SearchActivity::class.java
            SETTINGS -> SettingsActivity::class.java
            else -> return
        }
        if (activity.javaClass == target) return
        activity.startActivity(Intent(activity, target))
    }
}
