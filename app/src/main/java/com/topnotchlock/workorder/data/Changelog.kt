package com.topnotchlock.workorder.data

/** One released version's notes, newest first in [CHANGELOG] below. */
data class ChangelogEntry(
    val version: String,
    val date: String,
    val notes: List<String>
)

/**
 * Bumped by 0.1 (and versionCode by 1 in app/build.gradle.kts) with every build from
 * here on, so it's always obvious from Settings whether a newly installed APK actually
 * contains the latest changes.
 */
val CHANGELOG = listOf(
    ChangelogEntry(
        version = "1.8",
        date = "2026-12-02",
        notes = listOf(
            "Company profiles: each company now has its own mailing address along with its " +
                "name, phone and logo, and all of it prints in the work order header. Three " +
                "profiles are built in: The Top Notch Lock (Austin), Top Notch Lock LLC " +
                "(Phoenix) and Done Right Locksmith LLC (Fort Worth). Edit them or add more " +
                "in Settings > Company profiles.",
            "New paper-and-clipboard look: work orders read like the printed form, with " +
                "form-line fields and stamp-style badges.",
            "New deadbolt navigation bar: New, History, Vendors and Settings are one tap " +
                "away, and the bolt slides and locks onto the tab you pick.",
            "Works on tablets and in landscape: a side rail replaces the bottom bar and " +
                "History shows the list next to the PDF.",
            "Fields shimmer in while a request is being read, the work order number rolls " +
                "to its new value, an ISSUED stamp lands when the PDF is ready, and History " +
                "rows swipe away to delete (with Undo).",
            "History is kept when updating from 1.7."
        )
    ),
    ChangelogEntry(
        version = "1.7",
        date = "2026-11-24",
        notes = listOf(
            "Fixed: the PDF header printed Top Notch Lock's 800 number whenever a company's " +
                "phone was blank (any new company without a phone, or a phone cleared on the " +
                "Review screen). The header now shows exactly the selected company's name and " +
                "phone, and leaves the phone off if there isn't one."
        )
    ),
    ChangelogEntry(
        version = "1.6",
        date = "2026-11-24",
        notes = listOf(
            "Company logos: tap a company in Settings > Companies to upload its own logo " +
                "from your device. It prints at the top of the work order and as a faded " +
                "watermark - each can be switched on or off per company.",
            "Add a vendor right from the New Work Order vendor picker, or from the new Add " +
                "Vendor row in Vendors. New vendors start with generic rules you can fine-tune."
        )
    ),
    ChangelogEntry(
        version = "1.5",
        date = "2026-11-24",
        notes = listOf(
            "All-new Apple-style look: large collapsing titles, rounded grouped cards, " +
                "filled form fields and springy buttons.",
            "Light and Dark modes (or follow the system) with smooth cross-fading theme changes.",
            "Customize it in Settings > Appearance: theme, accent color, text size, and the " +
                "subtle animated background (can be turned off).",
            "Locked to portrait for one-handed use in the field."
        )
    ),
    ChangelogEntry(
        version = "1.4",
        date = "2026-11-24",
        notes = listOf(
            "Much smaller install file: unused code and resources are now stripped from the " +
                "release build, and only ARM phone/tablet libraries are included."
        )
    ),
    ChangelogEntry(
        version = "1.3",
        date = "2026-11-20",
        notes = listOf(
            "Review screen: your company's phone number (the one printed in the PDF header) " +
                "is now editable right on the work order, under the Company dropdown."
        )
    ),
    ChangelogEntry(
        version = "1.2",
        date = "2026-11-20",
        notes = listOf(
            "Settings > Companies: each company row now shows an arrow to make it clear you " +
                "can tap it to edit that company's name and phone number.",
            "Zip uploads now build the signed release APK (previously still built debug)."
        )
    ),
    ChangelogEntry(
        version = "1.1",
        date = "2026-09-13",
        notes = listOf(
            "Fixed a build pipeline bug where uploading a new zip could produce a stale " +
                "APK with none of the latest changes (the separate Build APK workflow was " +
                "racing the zip-unpack step and grabbing the old source) - it now only runs " +
                "on real code pushes, not zip uploads.",
            "Added the app version and this changelog to Settings.",
            "Switched from a debug build to a properly signed release build, so it installs " +
                "and updates like a normal app instead of showing a debug watermark."
        )
    ),
    ChangelogEntry(
        version = "1.0",
        date = "2026-09-12",
        notes = listOf(
            "Initial release: OCR-based work order generation for all 6 vendors, one-page " +
                "shrink-to-fit PDF output, editable vendor rules, work order history.",
            "Added the Top Notch Lock logo as the app icon, splash screen, PDF header logo, " +
                "and a faded PDF watermark.",
            "Added multi-company support (Settings > Companies) with a per-work-order " +
                "dropdown for which company's name/phone prints on the header.",
            "Added a built-in PDF viewer (pinch-zoom) plus Save to Downloads, alongside Share.",
            "Moved generated PDFs to persistent storage so History always has something to " +
                "open, and made History rows tappable."
        )
    )
)
