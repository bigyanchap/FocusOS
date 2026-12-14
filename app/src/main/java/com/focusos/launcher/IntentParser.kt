package com.focusos.launcher

/**
 * Pure Kotlin intent router. No Android imports, so it is unit tested on the computer.
 *
 * Standing rule: Focus OS bans no app. It bans the feed on the home screen.
 * Google Maps, Gmail, and YouTube stay reachable and downloadable.
 *
 * This rule layer is one replaceable block. A tiny on-device model can take
 * its place later without changing the screen.
 */
sealed interface FocusIntent {
    data object Empty : FocusIntent
    data class YouTubeSearch(val query: String) : FocusIntent
    data class SetAlarm(val hour: Int, val minute: Int) : FocusIntent
    data class Call(val name: String) : FocusIntent
    data object AppsList : FocusIntent
    data object OpenStore : FocusIntent
    data object BuildNote : FocusIntent
    data class InstallApp(val name: String, val packageName: String) : FocusIntent
    data class LaunchApp(val name: String, val packageName: String) : FocusIntent
    data class StoreSearch(val query: String) : FocusIntent
    data class Directions(val destination: String) : FocusIntent
    data object InstallApk : FocusIntent
    data object CreateApp : FocusIntent
    data class Unknown(val raw: String) : FocusIntent
}

object KnownApps {
    const val MAPS_PACKAGE = "com.google.android.apps.maps"
    const val GMAIL_PACKAGE = "com.google.android.gm"
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"

    /** Spoken name to display name and package. */
    val bySpokenName: Map<String, Pair<String, String>> = mapOf(
        "maps" to ("Google Maps" to MAPS_PACKAGE),
        "google maps" to ("Google Maps" to MAPS_PACKAGE),
        "gmail" to ("Gmail" to GMAIL_PACKAGE),
        "youtube" to ("YouTube" to YOUTUBE_PACKAGE),
        "you tube" to ("YouTube" to YOUTUBE_PACKAGE)
    )
}

object IntentParser {

    private val alarmRegex = Regex(
        """^(?:set\s+(?:an\s+)?alarm\s+for|set\s+alarm|alarm)\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?$"""
    )

    fun parse(rawInput: String): FocusIntent {
        val raw = rawInput.trim()
        if (raw.isEmpty()) return FocusIntent.Empty
        val text = raw.lowercase().replace(Regex("\\s+"), " ").trim().trimEnd('.', '!', '?')

        when (text) {
            "apps", "/apps", "all apps", "show apps" -> return FocusIntent.AppsList
            "build note", "build notes" -> return FocusIntent.BuildNote
            "store", "app store", "focus app store", "open store",
            "open app store", "open the app store", "open focus app store" ->
                return FocusIntent.OpenStore
            "install apk", "install an apk", "open apk", "sideload apk" ->
                return FocusIntent.InstallApk
            "create my app", "create app", "make my app", "make an app", "create an app" ->
                return FocusIntent.CreateApp
            "gmail" -> return FocusIntent.LaunchApp("Gmail", KnownApps.GMAIL_PACKAGE)
            "maps", "google maps" ->
                return FocusIntent.LaunchApp("Google Maps", KnownApps.MAPS_PACKAGE)
            "youtube" -> return FocusIntent.LaunchApp("YouTube", KnownApps.YOUTUBE_PACKAGE)
        }

        // Directions first, so "directions to X" never falls into open or watch.
        for (prefix in listOf("directions to ", "navigate to ", "direction to ", "take me to ")) {
            if (text.startsWith(prefix)) {
                val destination = raw.substring(prefix.length).trim().trimEnd('.', '!')
                if (destination.isNotEmpty()) return FocusIntent.Directions(destination)
            }
        }

        // Install and download: reach the store listing for that exact app.
        for (prefix in listOf("install ", "download ", "get ")) {
            if (text.startsWith(prefix)) {
                val spoken = text.removePrefix(prefix).trim()
                val known = KnownApps.bySpokenName[spoken]
                return if (known != null) {
                    FocusIntent.InstallApp(known.first, known.second)
                } else {
                    FocusIntent.StoreSearch(spoken)
                }
            }
        }

        // Open and launch a known app. The screen falls back to Play if missing.
        for (prefix in listOf("open ", "launch ", "start ")) {
            if (text.startsWith(prefix)) {
                val spoken = text.removePrefix(prefix).trim()
                val known = KnownApps.bySpokenName[spoken]
                if (known != null) return FocusIntent.LaunchApp(known.first, known.second)
            }
        }

        alarmRegex.matchEntire(text)?.let { match ->
            var hour = match.groupValues[1].toInt()
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val meridiem = match.groupValues[3]
            if (hour !in 0..23 || minute !in 0..59) return FocusIntent.Unknown(raw)
            when (meridiem) {
                "pm" -> if (hour < 12) hour += 12
                "am" -> if (hour == 12) hour = 0
            }
            return FocusIntent.SetAlarm(hour, minute)
        }

        if (text.startsWith("call ")) {
            val name = raw.substring(5).trim().trimEnd('.', '!')
            if (name.isNotEmpty()) return FocusIntent.Call(name)
        }

        // Watch intents go straight to search results, never to the home feed.
        val watchPrefixes = listOf(
            "i want to watch a video about ",
            "i want to watch a video on ",
            "i want to watch ",
            "watch a video about ",
            "watch a video on ",
            "watch video about ",
            "watch ",
            "youtube ",
            "you tube "
        )
        for (prefix in watchPrefixes) {
            if (text.startsWith(prefix)) {
                val query = raw.substring(prefix.length).trim().trimEnd('.', '!')
                if (query.isNotEmpty()) return FocusIntent.YouTubeSearch(query)
            }
        }

        return FocusIntent.Unknown(raw)
    }
}
