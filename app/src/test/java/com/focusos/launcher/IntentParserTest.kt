package com.focusos.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentParserTest {

    @Test fun emptyInput() {
        assertEquals(FocusIntent.Empty, IntentParser.parse("   "))
    }

    @Test fun watchNaturalSentence() {
        assertEquals(
            FocusIntent.YouTubeSearch("BC548 transistors"),
            IntentParser.parse("I want to watch a video about BC548 transistors")
        )
    }

    @Test fun watchShort() {
        assertEquals(
            FocusIntent.YouTubeSearch("embedded systems microcontrollers"),
            IntentParser.parse("watch embedded systems microcontrollers")
        )
    }

    @Test fun youtubePrefix() {
        assertEquals(
            FocusIntent.YouTubeSearch("fairphone repair"),
            IntentParser.parse("youtube fairphone repair")
        )
    }

    @Test fun alarmAm() {
        assertEquals(FocusIntent.SetAlarm(5, 45), IntentParser.parse("set an alarm for 5:45 am"))
    }

    @Test fun alarmPm() {
        assertEquals(FocusIntent.SetAlarm(19, 30), IntentParser.parse("alarm 7:30 PM"))
    }

    @Test fun alarmMidnight() {
        assertEquals(FocusIntent.SetAlarm(0, 15), IntentParser.parse("alarm 12:15 am"))
    }

    @Test fun callName() {
        assertEquals(FocusIntent.Call("Sarju"), IntentParser.parse("call Sarju"))
    }

    @Test fun appsList() {
        assertEquals(FocusIntent.AppsList, IntentParser.parse("apps"))
        assertEquals(FocusIntent.AppsList, IntentParser.parse("/apps"))
    }

    @Test fun openStore() {
        assertEquals(FocusIntent.OpenStore, IntentParser.parse("open app store"))
        assertEquals(FocusIntent.OpenStore, IntentParser.parse("store"))
    }

    @Test fun buildNote() {
        assertEquals(FocusIntent.BuildNote, IntentParser.parse("build note"))
    }

    @Test fun installMaps() {
        assertEquals(
            FocusIntent.InstallApp("Google Maps", KnownApps.MAPS_PACKAGE),
            IntentParser.parse("install maps")
        )
    }

    @Test fun downloadGmail() {
        assertEquals(
            FocusIntent.InstallApp("Gmail", KnownApps.GMAIL_PACKAGE),
            IntentParser.parse("download gmail")
        )
    }

    @Test fun getYouTube() {
        assertEquals(
            FocusIntent.InstallApp("YouTube", KnownApps.YOUTUBE_PACKAGE),
            IntentParser.parse("get youtube")
        )
    }

    @Test fun openMaps() {
        assertEquals(
            FocusIntent.LaunchApp("Google Maps", KnownApps.MAPS_PACKAGE),
            IntentParser.parse("open maps")
        )
    }

    @Test fun openGmailAndYouTube() {
        assertEquals(
            FocusIntent.LaunchApp("Gmail", KnownApps.GMAIL_PACKAGE),
            IntentParser.parse("open gmail")
        )
        assertEquals(
            FocusIntent.LaunchApp("YouTube", KnownApps.YOUTUBE_PACKAGE),
            IntentParser.parse("open youtube")
        )
    }

    @Test fun gmailAloneOpensGmail() {
        assertEquals(
            FocusIntent.LaunchApp("Gmail", KnownApps.GMAIL_PACKAGE),
            IntentParser.parse("gmail")
        )
    }

    @Test fun directionsTo() {
        assertEquals(
            FocusIntent.Directions("Kathmandu airport"),
            IntentParser.parse("directions to Kathmandu airport")
        )
    }

    @Test fun navigateTo() {
        assertEquals(
            FocusIntent.Directions("home"),
            IntentParser.parse("navigate to home")
        )
    }

    @Test fun installUnknownGoesToStoreSearch() {
        assertEquals(
            FocusIntent.StoreSearch("signal"),
            IntentParser.parse("install signal")
        )
    }

    @Test fun installApk() {
        assertEquals(FocusIntent.InstallApk, IntentParser.parse("install apk"))
    }

    @Test fun createMyApp() {
        assertEquals(FocusIntent.CreateApp, IntentParser.parse("create my app"))
        assertEquals(FocusIntent.CreateApp, IntentParser.parse("make an app"))
    }

    @Test fun unknownIntent() {
        assertEquals(
            FocusIntent.Unknown("tell me a story"),
            IntentParser.parse("tell me a story")
        )
    }
}
