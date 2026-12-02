# TNL Work Orders

Android app for Top Notch Lock: turns a vendor's dispatch request (pasted email text,
screenshot, PDF or photo) into the standard one-page work order PDF.

- Package: `com.topnotchlock.workorder`
- Version: **1.8** (versionCode 9)
- Min Android 8.0 (API 26), target API 34
- Kotlin, Jetpack Compose (Material 3), Room, ML Kit on-device OCR, PdfBox-Android

v1.8 was rebuilt from the v1.1 source plus the shipped v1.7 APK after the 1.2-1.7 source
was lost. It is signed with the same key as every earlier release, so it installs as an
update over v1.7 and keeps History, vendors, companies, logos and numbering.

## Features

**Work orders**
- Bring in a request four ways: paste the email text, import a screenshot, import a PDF,
  or take a photo. Also accepts text, images and PDFs shared in from other apps.
- On-device text recognition (ML Kit) for images and scanned PDFs; PDF text layer read
  directly when there is one.
- Per-vendor extraction rules fill in Site Name, Site ID, Address, Contact, Phone,
  Arrive By, Complete By and Problem Reported. Fields that weren't found are highlighted.
- The NTE/DNE dollar amount is never pulled into any field (enforced by unit tests).
- Review screen: every field editable, with a live preview of the printed header.
- Output is always one US Letter page matching the paper template: header, WO# and date,
  Site Information, Job Details, Problem Reported, 7-item Action Required checklist,
  blank Work Performed lines, blank signature lines. Long text shrinks to fit.
- Work order numbers count up automatically (PREFIX-NUMBER); prefix and next number are
  editable in Settings.

**Company profiles (new in 1.8)**
- Each profile has a name, phone, mailing address and logo. All of it prints in the header.
- Built in: The Top Notch Lock (Austin TX), Top Notch Lock LLC (Phoenix AZ),
  Done Right Locksmith LLC (Fort Worth TX). Edit them or add more in Settings.
- One profile is the default for new work orders; switch per work order on Review.
- Phone and address can be overridden for a single work order without changing the profile.
- Per profile: upload a logo, print it at the top and/or as a faded watermark.
- The header prints exactly the selected profile. A blank phone or address is left off;
  nothing is borrowed from another company.

**Vendors**
- Six vendors included: 23rd Group, CBRE, Dynamic, FrontStreet, Nest, TrueSource.
- Rules are JSON, editable in the app (no update needed). Test bench: paste a sample
  request and see what each field comes out as.
- Add a vendor from the Vendors tab or from the vendor picker on New.

**History and PDFs**
- Every generated PDF is filed in History. Tap to open; swipe (or tap the bin) to delete,
  with Undo.
- Built-in PDF viewer with pinch-zoom and double-tap zoom; Share, Save to Downloads,
  Open in another app.

**Look and layout**
- Paper-and-clipboard design: paper sheets on a clipboard, form-line fields, stamp badges.
- Deadbolt navigation: the bolt slides and locks onto New, History, Vendors or Settings.
- Adaptive: bottom bar and one column on phones; side rail on small tablets and landscape
  phones; permanent side navigation with multi-column sheets and list + detail (History,
  Vendors) on tablets. Works in portrait and landscape, edge to edge.
- Motion: fields shimmer in while a request is read, the work order number rolls like an
  odometer, an ISSUED stamp lands when the PDF is ready.
- Settings > Appearance: System/Light/Dark, 8 accent colors, text size, animated
  background on/off.
- Settings > About: installed version and full changelog.

## Build

Requires JDK 17 and the Android SDK (platform 34, build-tools 34).

    ./gradlew assembleRelease        # signed, minified APK
    ./gradlew testDebugUnitTest      # 34 tests

The APK is written to `app/build/outputs/apk/release/app-release.apk`.

Release signing uses `keystore/release.keystore` with the passwords in
`keystore.properties`. **Keep both.** Without this key a new build cannot install over
the existing app. The passwords are in plain text; keep this project private.

GitHub Actions workflows from v1.1 are still in `.github/workflows` (`unzip.yml`,
`build-apk.yml`) if you want to build from the repo again.

## Tests

- `VendorParserTest`, `BundledVendorTemplatesTest`: extraction rules for all six vendors,
  including the NTE/DNE rule.
- `CompanyProfilesTest`: built-in profiles, upgrade from v1.7 data, profile editing.
- `AdaptiveUiTest`: runs the real app at 360, 600 and 840dp+ in both orientations (and
  dark mode); every navigation tab, company profiles, paste-to-Review.
- `IssueWorkOrderTest`: the printed page for each profile, History list and delete/Undo,
  the ISSUED stamp.

UI tests write screenshots to `app/build/shots`. If Maven Central rate-limits the
Robolectric download, add `-ProbolectricRepo=<mirror url>`.

## Project layout

    app/src/main/java/com/topnotchlock/workorder/
      MainActivity.kt            app shell, navigation, adaptive bar / rail
      data/                      Company profiles, vendors, numbering, changelog, Room
      ocr/  parsing/  pdfgen/    reading requests, extraction rules, PDF page
      ui/MainViewModel.kt        all screen state
      ui/theme/Theme.kt          palette, typography, Appearance settings
      ui/components/             Orion design system (paper, fields, buttons, motion,
                                 deadbolt navigation, adaptive layout helpers)
      ui/screens/                New, Review, History, PDF viewer, Vendors, Settings,
                                 Company profile
    app/src/main/assets/vendors/ bundled vendor rules

## Upgrade notes (1.7 -> 1.8)

- Existing companies are kept as they are; the three built-in profiles are added once.
  Your current default stays the default.
- History is kept (database migrated from schema 2 to 3).
- The portrait lock from 1.5 is removed; the app now rotates.

## Version history

See Settings > About in the app, or `data/Changelog.kt`.
