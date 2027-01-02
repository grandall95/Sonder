package com.example.data.model

data class ReleaseNoteItem(
    val title: String,
    val tag: String? = null,
    val description: String,
    val details: List<String> = emptyList()
)

data class ReleaseNoteSection(
    val title: String,
    val items: List<ReleaseNoteItem>
)

data class ReleaseNotesEntry(
    val versionName: String,
    val versionCode: Int,
    val summary: String,
    val sections: List<ReleaseNoteSection> = emptyList()
)

/**
 * Uniform, structured changelog for Sonder.
 * Versions are ordered newest-first so index 0 is always the current release.
 */
object ReleaseNotesRegistry {

    const val GOOGLE_PLAY_V020_BETA_NOTES: String =
        "What's New in Sonder 0.2.0 (Beta):\n" +
            "• Home Widgets: 5 resizable styles (Daily Hub, Quick Actions, Mood Pulse, Prompt & Micro Tile) with M3, OneUI, Glass, palettes & App Lock privacy.\n" +
            "• Quick Settings Tiles: 5 Control Panel tiles for Today, Temp Check, End-of-Day, New Journal & Insights.\n" +
            "• App Shortcuts: 4 long-press icon shortcuts + new Settings → Widgets & Shortcuts hub.\n" +
            "• Version 0.2.0 (22)."

    const val GOOGLE_PLAY_V014_BETA_NOTES: String =
        "What's New in Sonder 0.1.4 (Beta):\n" +
            "• OneUI Tile Fix: Fixed a visual glitch where accented OneUI cards showed a sharp inner rectangle and dark outer border in Light and Dark modes.\n" +
            "• Flat Opaque Surfaces: OneUI cards, nested tiles, floating pill navigation, and the Journal New Entry button now use solid tonal fills with zero shadow bleed-through.\n" +
            "• Version 0.1.4 (21)."

    const val GOOGLE_PLAY_V013_BETA_NOTES: String = ChannelReleaseNotes.GOOGLE_PLAY_V013_BETA_NOTES

    const val GOOGLE_PLAY_V011_BETA_NOTES: String =
        "What's New in Sonder 0.1.1 (Beta):\n" +
            "• Journal New Entry Styling: New Entry / Add Entry buttons, New Entry dialog, Date Picker & Delete dialog now match Material 3, OneUI, Frosted & Liquid Glass.\n" +
            "• Journal Background Fix: Fixed black backgrounds in Day Detail & journal editors so your UI style, palette & ambient glow stay intact.\n" +
            "• Fluid Edge-to-Edge: Removed static top/bottom system bar strips, synced icon contrast & fixed Onboarding insets.\n" +
            "• Version 0.1.1 (18)."

    const val GOOGLE_PLAY_V010_BETA_NOTES: String =
        "What's New in Sonder 0.1.0 (Beta):\n" +
            "• First-Install Onboarding: 8-step setup for personalization, theme, UI style, AI (Off/Nano/BYOK keys), reminders, backups & App Lock. Re-run anytime in About.\n" +
            "• AI Reporting Flag: Subtle flag on AI replies, takeaways & trends to email sonder.ai-reporting@gagerandall.page.\n" +
            ChannelReleaseNotes.playV010BetaDisclaimerLine +
            "• Security: Patched Apache HttpClient XSS & jose4j JWE DoS.\n" +
            "• Version 0.1.0 (17)."

    const val GOOGLE_PLAY_V016_NOTES: String =
        "What's New in Sonder 0.0.16:\n" +
            "• BYOK Privacy Notice: Clear warnings that online models may train on shared data, links to each provider's Terms & Privacy Policy, and a note on Gemini Nano.\n" +
            "• Personalization Menu: Optional Your Name (Today, Insights, AI & exports) with an AI sharing toggle, plus AI Companion Name moved here.\n" +
            "• Appearance Fixes: Unsupported UI styles & Wallpaper Dynamic are now grayed out on older Android versions.\n" +
            "• Version 0.0.16 (16)."

    const val GOOGLE_PLAY_V015_NOTES: String =
        "What's New in Sonder 0.0.15:\n" +
            "• True Frosted Glass: Live backdrop blur, satin micro-grain, ambient depth & luminous rims.\n" +
            "• True Liquid Glass: Real SDF lens refraction bends live content behind pills & cards, with prismatic rim dispersion & glossy droplet highlights.\n" +
            "• Complete Style Consistency: Every screen, overlay, dialog, sheet, keypad & nested card now adapts cleanly across Material 3, OneUI, Frosted & Liquid Glass.\n" +
            "• Version 0.0.15 (15)."

    const val GOOGLE_PLAY_V014_NOTES: String =
        "What's New in Sonder 0.0.14:\n" +
            "• Journal Editor Fix: Fixed text boxes and the AI chat reply bar being hidden beneath the floating bottom navigation pill across Conversational, Open-Ended, and Prompt-Based journaling.\n" +
            "• Focused Writing Mode: The floating pill bar now hides automatically inside journal editors and returns when you leave, with clean bottom snackbar alignment.\n" +
            "• Maintenance: Version bump to 0.0.14 (14); dependencies unchanged (checked in 0.0.12)."

    const val GOOGLE_PLAY_V013_NOTES: String =
        "What's New in Sonder 0.0.13:\n" +
            "• Dark Mode & Glass Fix: Fixed illegible/invisible text across dark & OLED themes and glass cards.\n" +
            "• Floating Pill & Journal: Raised New Entry button above the pill bar & fixed slide-to-switch gestures.\n" +
            "• UI Alignment: True pill chips for all feelings/factors & centered reminder/filter segments.\n" +
            "• Retention & AI Tuning: Exports default to Keep All (backups last 7), prompt preview, no text wrap & safe BYOK fallback.\n" +
            "• Play Compliance: Re-enabled R8 optimization for faster, smaller release builds."

    const val GOOGLE_PLAY_V012_NOTES: String =
        "What's New in Sonder 0.0.12:\n" +
            "• Custom Items: Edit/delete custom feelings, emotions & factors (past logs stay intact).\n" +
            "• In-App Updates: Auto & manual via Google Play or GitHub Releases (SHA-256).\n" +
            "• UI Styles: Material 3, OneUI, Frosted Glass & Liquid Glass with live sliders.\n" +
            "• Navigation: Floating pill bar (slide-to-switch), Predictive Back & scroll retention.\n" +
            "• Security: Patched 71 advisories (BouncyCastle, Guava, Netty, Lang3, JDOM2) & hardened backups."

    const val GOOGLE_PLAY_V011_NOTES: String =
        "What's New in Sonder 0.0.11:\n" +
            "• Dynamic Reminders: Custom days, per-day times & N-day intervals for Temperature Checks & End-of-Day.\n" +
            "• Custom Sounds: 10 built-in chimes + import your own audio per reminder category.\n" +
            "• Holiday Themes & True Black: 8 seasonal palettes + #000000 AMOLED dark mode.\n" +
            "• AI Emojis & Tuning: Light emoji replies (toggleable) + expert per-provider tuning.\n" +
            "• Fixes: Fixed streaming reply cutoff bug, removed Firebase leftovers & updated dependencies."

    const val GOOGLE_PLAY_V010_NOTES: String =
        "What's New in Sonder 0.0.10:\n" +
            ChannelReleaseNotes.playV010ExportsLine +
            "• Password-Protected PDFs: AES-256 encryption for on-demand and automated PDFs, with a dedicated saved passphrase.\n" +
            "• Smart Local Guide Removed: AI defaults to Off unless Gemini Nano or a BYOK key is ready.\n" +
            "• Tappable AI Labels: Every agent/model label opens AI Settings.\n" +
            "• Markdown Fixes: Consistent rendering & journal Preview."

    const val GOOGLE_PLAY_V007_NOTES: String =
        "What's New in Sonder 0.0.7:\n" +
            "• Recent Feelings & Factors: Quickly pick from up to 8 recently used feelings and factors in Temperature & End-of-Day check-ins.\n" +
            "• Live Markdown in AI Chats: Rich formatting for headings, bold, italics, lists, code, quotes, and links.\n" +
            "• PDF Markdown Support: Markdown in any journal type renders cleanly in exported PDFs.\n" +
            "• BYOK Update: Updated Gemini preset to Gemini 4 Helium.\n" +
            "• Release Notes: First-launch popup, About section row, and tappable Settings footer."

    val allVersions: List<ReleaseNotesEntry> = listOf(
        ReleaseNotesEntry(
            versionName = "0.2.0",
            versionCode = 22,
            summary = "Introduces full Android system-surface integration with 5 customizable Home Screen widgets (supporting Material 3, OneUI, Frosted Glass, Liquid Glass, palettes, holiday themes, opacity & App Lock privacy), 5 Quick Settings tiles, 4 long-press App Shortcuts, and a new Settings → Widgets & Shortcuts hub.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Home Screen Widgets",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "5 Resizable Widget Styles",
                            tag = "New Feature",
                            description = "Added five native, resizable home screen widgets powered by zero new dependencies:",
                            details = listOf(
                                "Daily Check-In Hub (4×2): Greeting, date/holiday badge, today's mood status and check-in count, plus quick buttons for Temperature Check, End-of-Day Reflection, New Journal Entry, and Insights.",
                                "Quick Actions Strip (4×1 & 2×2): Adaptive pill bar that automatically switches between a 5-button horizontal strip and a compact 2×2 grid when resized.",
                                "Weekly Mood Pulse (4×2): Clean 7-day mood dot strip and smooth trend sparkline with one-tap access to Insights.",
                                "Today's Reflection Prompt (4×2 / 3×2): Calm daily prompt drawn from Sonder's local prompt library (date-seeded when privacy hides mood data) to launch journaling.",
                                "Single-Action Micro Tile (1×1 / 2×1): Compact dedicated launcher whose action is selectable in widget configuration (Temperature Check by default)."
                            )
                        ),
                        ReleaseNoteItem(
                            title = "Per-Widget Themes, UI Styles & Opacity",
                            tag = "New Feature",
                            description = "Every widget follows your in-app theme and UI style automatically by default, and can be reconfigured independently by long-pressing it on your home screen. Override UI Style (Material 3, OneUI, Frosted Glass, Liquid Glass), Theme Mode (System, Light, Dark), True Black AMOLED, Color Palette (including Wallpaper Dynamic on Android 12+), Holiday Themes, and Surface Opacity with a live preview."
                        ),
                        ReleaseNoteItem(
                            title = "App Lock Privacy Protection",
                            tag = "Privacy",
                            description = "When App Lock is enabled, widgets automatically hide mood levels, check-in counts, your name, and 7-day mood trends by default (Follow App Lock). Each widget can also be overridden to Always Hide or Always Show details. Tapping any widget, tile, or shortcut honors App Lock before opening the destination."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Quick Settings Tiles & App Shortcuts",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "5 Android Quick Settings Tiles",
                            tag = "New Feature",
                            description = "Add Today, Temp Check, End-of-Day, New Journal, or Insights directly to your Android Control Panel / Quick Settings shade for one-tap access from anywhere on your device. Uses Android 14+ PendingIntent collapse APIs with full compatibility down to Android 8."
                        ),
                        ReleaseNoteItem(
                            title = "4 Long-Press App Shortcuts",
                            tag = "New Feature",
                            description = "Press and hold the Sonder icon to jump directly to Temperature Check, End-of-Day Reflection, New Journal Entry (opens the style picker for today), or Insights. Shortcuts can also be dragged onto your home screen."
                        ),
                        ReleaseNoteItem(
                            title = "Widgets & Shortcuts Hub in Settings",
                            tag = "Enhancement",
                            description = "Added Settings → Widgets & Shortcuts with live theme-matched previews, one-tap Pin buttons for supported launchers, Quick Settings setup tips, and privacy details."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment & Compatibility",
                            tag = "Maintenance",
                            description = "Updated version to 0.2.0 (versionCode 22), added R8 keep rules for widget and tile components, refreshed README.md and BUILDING.md, and kept strict github/play flavor isolation with zero new external dependencies."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.1.4",
            versionCode = 21,
            summary = "Fixes the OneUI visual glitch causing accented tiles to render with a sharp inner rectangle and dark outer border in Light and Dark modes, and hardens related OneUI and non-glass surfaces with solid opaque tonal fills.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Visual Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "OneUI Accented Card Rendering Fix",
                            tag = "Fix",
                            description = "Fixed a rendering glitch where accented OneUI cards (including the Settings privacy banner, Support & Crisis Resources row, Immediate Support card, AI Trend Analysis card, and Today Temperature Check card) showed a dark rounded outer border with a sharp-cornered pale rectangle behind their content. OneUI cards now use 100% opaque tonal color blends with flat 0.dp shadow and tonal elevation across Light, Dark, and True Black AMOLED modes."
                        ),
                        ReleaseNoteItem(
                            title = "Opaque Surface Hardening",
                            tag = "Fix",
                            description = "Updated nested OneUI sub-cards, non-glass floating pill navigation bars (OneUI and Material 3), and the Journal New Entry pill button in True Black mode to use solid opaque fills so shadows and underlying surfaces never bleed through. Frosted Glass and Liquid Glass optical surfaces are unchanged."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment",
                            tag = "Maintenance",
                            description = "Updated version to 0.1.4 (versionCode 21) and refreshed version references in README.md and BUILDING.md. No new external dependencies were added."
                        )
                    )
                )
            )
        ),
        ChannelReleaseNotes.v013Entry,
        ReleaseNotesEntry(
            versionName = "0.1.2",
            versionCode = 19,
            summary = "Splits Sonder into dedicated GitHub Releases and Google Play distribution channels under the same app identity, isolating self-update code and install permissions exclusively to the GitHub flavor.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Distribution & Security",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Two-Channel Flavor Split (github / play)",
                            tag = "Architecture",
                            description = "Introduced channel product flavors (github and play) sharing the same application ID. The GitHub Releases APK updater and in-app install permission now live exclusively in the github flavor, while the play flavor uses Google Play Core in-app updates only."
                        ),
                        ReleaseNoteItem(
                            title = "Channel-Specific Update Controls",
                            tag = "Improvement",
                            description = "Moved GitHub-only update controls (pre-release toggle, direct APK download, SHA-256 verification badge, and install permission prompt) into the github flavor while keeping tappable Google Play and GitHub Releases fallback links on the About screen in both flavors."
                        ),
                        ReleaseNoteItem(
                            title = "Strict GitHub Release Asset Matching",
                            tag = "Security",
                            description = "Updated the GitHub updater to strictly select release assets matching Sonder-v<VERSION_NAME>-<VERSION_CODE>-github.apk (prefix \"Sonder-v\", suffix \"-github.apk\") while preserving SHA-256 verification before install."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment & Guardrails",
                            tag = "Maintenance",
                            description = "Updated version to 0.1.2 (versionCode 19), scoped Google Play Core update dependencies to the play flavor, and added BUILDING.md documenting flavor isolation and GitHub Actions release builds."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.1.1",
            versionCode = 18,
            summary = "Polishes the Beta visual experience with three fixes: full UI Style & appearance consistency for the Journal New Entry / Add Entry buttons and dialogs, restored ambient backdrops and theme backgrounds across Journal Day Detail and all three journal editors, and a true edge-to-edge layout removing static rectangular bars at the top and bottom of every screen.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Visual Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Journal New Entry UI Style Consistency",
                            tag = "Fix",
                            description = "Rebuilt the Journal New Entry and Add Entry floating action buttons and updated the New Entry dialog, nested Date Picker, and Delete Entry confirmation dialog to fully reflect and retain your active UI Style and appearance settings across Material 3, OneUI, Frosted Glass, and Liquid Glass (including Light, Dark, True Black AMOLED, palettes, Holiday Themes, and Battery Saver)."
                        ),
                        ReleaseNoteItem(
                            title = "Journal Day Detail & Editor Background Fix",
                            tag = "Fix",
                            description = "Fixed an issue where opening a day with entries or creating a new journal entry showed a flat black background instead of your active UI Style and appearance settings. Day Detail and all three editors (Conversational, Open-Ended, and Prompt-Based) now share Sonder's backdrop host so Glass ambient meshes and Material 3 / OneUI theme backgrounds stay seamless—while preventing Archive bleed-through during Predictive Back."
                        ),
                        ReleaseNoteItem(
                            title = "Fluid Edge-to-Edge System Bars & Insets",
                            tag = "Fix",
                            description = "Removed the static rectangular strips at the very top and bottom of the screen by configuring fully transparent edge-to-edge system bars, disabling OS contrast scrims, dynamically syncing status/navigation bar icon contrast to Sonder's in-app Light/Dark theme, and letting scrolling content flow fluidly behind both bars across tabs, overlays, and journal editors. Also fixed double system-bar padding in Onboarding and added navigation-bar/IME insets to overlay snackbars."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment",
                            tag = "Maintenance",
                            description = "Updated version to 0.1.1 (versionCode 18). No new external dependencies were added."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.1.0",
            versionCode = 17,
            summary = ChannelReleaseNotes.v010Summary,
            sections = listOf(
                ReleaseNoteSection(
                    title = "First-Install Onboarding (Beta)",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Guided 8-Step Setup Wizard",
                            tag = "New Feature",
                            description = "Fresh installs now open a calm, minimalist onboarding flow covering:",
                            details = listOf(
                                "Welcome & Privacy Promise (100% on-device, zero accounts, non-diagnostic notice).",
                                "Personalization (optional Your Name, share-with-AI toggle, and AI Companion Name).",
                                "Appearance (Theme Mode, True Black AMOLED, Color Palette, and UI Style with live preview and Android-version gating).",
                                "AI Opt-In / Opt-Out (AI Off by default, on-device Gemini Nano download/status, or inline BYOK API key setup with a jump to Full Setup).",
                                ChannelReleaseNotes.v010OnboardingRemindersDetail,
                                "Automated Backups (optional schedule, folder picker, and AES-256 passphrase setup).",
                                "App Lock & Privacy (optional Device Security or 4-digit passcode + Hide in Recents).",
                                "Summary & Review before entering Today."
                            )
                        ),
                        ReleaseNoteItem(
                            title = "Re-run Onboarding Anytime",
                            tag = "New Feature",
                            description = "Added a Setup Guide → Re-run Onboarding row in Settings → About. All steps open prefilled with your current settings, apply changes live, and let you close early whenever you like."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Compliance & AI Safety",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Subtle AI Content Reporting Flag",
                            tag = "Compliance",
                            description = "Added a low-contrast flag icon on Conversational AI replies, Day Reflection Takeaways, and AI Trend Analysis cards. Opens a review dialog with optional comments and a privacy toggle for including prompt & check-in data, then launches a prefilled email to sonder.ai-reporting@gagerandall.page with app version (0.1.0), version code (17), build hash, AI model, exact prompt/context captured locally, and the flagged response. API keys and secrets are never included; oversized reports auto-copy to clipboard."
                        ),
                        ReleaseNoteItem(
                            title = "Unintrusive Non-Diagnostic Disclaimers",
                            tag = "Compliance",
                            description = ChannelReleaseNotes.v010DisclaimersDescription
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Security & Vulnerability Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Apache HttpClient XSS (CVE-2020-13956)",
                            tag = "Security",
                            description = "Pinned minimum patched versions for org.apache.httpcomponents:httpclient (4.5.14) and org.apache.httpcomponents.client5:httpclient5 (5.6.6) across buildscript and project configurations."
                        ),
                        ReleaseNoteItem(
                            title = "jose4j Compressed JWE DoS (CVE-2024-29371)",
                            tag = "Security",
                            description = "Pinned minimum patched version for org.bitbucket.b_c:jose4j (0.9.7; fix introduced in 0.9.6) across buildscript and project configurations."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Beta Graduation & Schema Update",
                            tag = "Maintenance",
                            description = "Graduated to Beta: version 0.1.0 (versionCode 17) with an optional git build hash exposed in BuildConfig.BUILD_HASH. Added lossless Room migration 3 → 4 to store nullable AI prompt/context metadata locally (excluded from backups and exports). Declared mailto query intent for Android 11+ email resolution."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.16",
            versionCode = 16,
            summary = "Adds clear privacy, terms, and data-training warnings for online BYOK AI models, introduces a new Personalization menu for your optional name and AI companion name, and grays out Appearance options that aren't supported on older Android versions.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "BYOK AI Models",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Online AI Privacy & Training Warning",
                            tag = "Enhancement",
                            description = "Added an always-visible privacy notice near the top of each BYOK provider setup screen (plus a compact reminder in AI Reflection Engine). Explains that using an online model falls under that provider's Terms of Use and Privacy Policy—with direct links for Google Gemini, OpenAI, xAI Grok, Groq, and OpenRouter—warns that online models MAY use shared data for training purposes, and notes on-board Gemini Nano for better privacy."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Settings",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Personalization Menu",
                            tag = "New Feature",
                            description = "Added a dedicated Personalization menu right after AI Reflection Engine. Optionally enter your name (with a Save & Clear option and a \"Share my name with AI\" toggle) to personalize the Today greeting, Insights subtitle, AI conversations/takeaways/trends, and exported PDF/Markdown report headers. Leaving your name blank changes nothing in the app. AI Companion Name has also moved here (with a quick link from AI Reflection Engine) and remains saved in Backup & Restore."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Minor Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Unavailable Appearance Settings",
                            tag = "Enhancement",
                            description = "UI Style options that aren't supported on a device's Android version are now grayed out, non-selectable, and clearly labeled with their requirement (Frosted Glass requires Android 12+; Liquid Glass requires Android 13+). Wallpaper Dynamic also uses the same consistent grayed-out styling below Android 12. Unsupported styles restored from backups automatically fall back to Material 3."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment",
                            tag = "Maintenance",
                            description = "Updated version to 0.0.16 (versionCode 16). No new external dependencies were added."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.15",
            versionCode = 15,
            summary = "Major visual overhaul for Frosted Glass and Liquid Glass—introducing real live backdrop sampling, deep satin-grained frosted blur, exact SDF optical lens refraction with subtle prismatic dispersion, glossy droplet floating navigation, and complete UI style consistency across every screen, overlay, dialog, sheet, and nested card.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Visual Fixes & Glass Engine Overhaul",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Real Live Backdrop Sampling",
                            tag = "Fix",
                            description = "Fixed the root cause where RenderEffect blur and refraction only ran on flat card gradients instead of what sat behind them. Glass cards, previews, and floating navigation now capture and optically process the real live pixels behind their exact screen coordinates."
                        ),
                        ReleaseNoteItem(
                            title = "Authentic Frosted Glass",
                            tag = "Enhancement",
                            description = "Rebuilt Frosted Glass with deeper MIRROR-tiled Gaussian blur (preventing darkened edges), a cached fine monochrome satin micro-grain texture, richer translucent ambient glow, and crisp luminous hairline rims with top/bottom center highlights."
                        ),
                        ReleaseNoteItem(
                            title = "True Liquid Glass Lens Refraction",
                            tag = "Enhancement",
                            description = "Replaced the previous distortion shader with an exact rounded-rectangle/capsule SDF optical lens shader on Android 13+ (with a smooth RenderEffect magnification fallback on Android 12). Scrolling text, cards, and shapes genuinely curve and bend along the glass bezel with subtle chromatic RGB edge dispersion, Fresnel specular crescent highlights, and a soft inner meniscus."
                        ),
                        ReleaseNoteItem(
                            title = "Floating Pill Bar & Rail Optics",
                            tag = "Enhancement",
                            description = "Upgraded both the floating bottom pill bar and tablet rail to sample live scrolling content directly underneath them, featuring a glossy liquid-droplet active tab indicator in Liquid Glass and a softly rimmed frosted capsule in Frosted Glass."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "App-Wide Consistency & Tuning",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Complete App-Wide UI Style Consistency",
                            tag = "Enhancement",
                            description = ChannelReleaseNotes.v0015StyleCoverageDescription
                        ),
                        ReleaseNoteItem(
                            title = "Calibrated Glass Defaults & Live Preview",
                            tag = "Fix",
                            description = "Expanded minimum transparency (up to 90% clear) and blur ranges with tuned defaults so Liquid Glass looks genuinely crystal-clear and Frosted Glass looks lush and diffused. Rebuilt the Display Mode preview card with vivid shapes, diagonal lines, and crisp labels so every slider produces an immediate, unmistakable effect."
                        ),
                        ReleaseNoteItem(
                            title = "Shader Stability Fix",
                            tag = "Fix",
                            description = "Corrected reversed smoothstep edge parameters inside the AGSL shader for consistent cross-device rendering, while maintaining automatic graceful fallbacks in Battery Saver mode."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment & Dependency Note",
                            tag = "Maintenance",
                            description = "Updated version to 0.0.15 (versionCode 15). Implemented entirely with native Jetpack Compose GraphicsLayer, Android RenderEffect, and AGSL RuntimeShader—no new external dependencies required."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.14",
            versionCode = 14,
            summary = "Emergency patch fixing journal text boxes and the AI chat composer being hidden behind the floating bottom navigation pill across Conversational, Open-Ended, and Prompt-Based journaling.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Visual & Functional Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Unobstructed Journal Editors",
                            tag = "Fix",
                            description = "Resolved an issue where the floating bottom navigation pill overlapped writing areas across all three journaling methods—covering the Conversational reply composer bar and lower text boxes in Open-Ended and Prompt-Based entries."
                        ),
                        ReleaseNoteItem(
                            title = "Focused Writing Navigation Behavior",
                            tag = "Enhancement",
                            description = "The floating pill navigation bar now hides automatically whenever an entry editor is open and smoothly returns on the Journal Archive and Day Detail views, matching how Check-Ins and other full-screen overlays behave."
                        ),
                        ReleaseNoteItem(
                            title = "Editor Snackbar Positioning",
                            tag = "Fix",
                            description = "Save confirmation snackbars inside journal editors now align cleanly near the bottom edge instead of floating above empty space previously reserved for the navigation pill."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Maintenance",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Version Increment & Dependency Note",
                            tag = "Maintenance",
                            description = "Updated version to 0.0.14 (versionCode 14). Dependency versions were intentionally left unchanged for this emergency patch after being checked earlier in 0.0.12."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.13",
            versionCode = 13,
            summary = "Dark Mode and Glass text legibility fixes, floating pill bar gesture reliability, Journal New Entry FAB clearance, unified pill chips and centered segmented controls, Keep All export retention defaults (backups default to last 7), Advanced Tuning layout and prompt preview fixes, safe BYOK provider fallback, and R8 release optimization for Google Play compliance.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Visual & Functional Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Dark Mode & Glass Text Legibility",
                            tag = "Fix",
                            description = "Resolved invisible or illegible text in Dark Mode (with or without True Black OLED) across Glass style cards, overlays, Settings sub-screen headers, Journal, Check-In flows, dialogs, pickers, and chips by providing explicit theme content colors at the root and container layers."
                        ),
                        ReleaseNoteItem(
                            title = "Journal New Entry Button Clearance",
                            tag = "Fix",
                            description = "Raised the New Entry and Add Entry floating action buttons above the floating pill navigation bar and expanded scroll bottom padding so both the buttons and bottom journal cards remain fully visible and tappable."
                        ),
                        ReleaseNoteItem(
                            title = "Floating Pill Slide-to-Switch Reliability",
                            tag = "Fix",
                            description = "Fixed stale gesture state and Glass slider recomposition interference so horizontal and vertical sliding across the floating pill bar and rail reliably switches tabs every time, not just on the first gesture."
                        ),
                        ReleaseNoteItem(
                            title = "Unified Pill Chips & Alignment",
                            tag = "Fix",
                            description = "All feelings, emotions, and contributing factors—including custom items—now consistently render as true pill shapes aligned along a shared vertical baseline across Material 3, OneUI, Frosted Glass, and Liquid Glass."
                        ),
                        ReleaseNoteItem(
                            title = "Centered Reminder & Custom Item Controls",
                            tag = "Fix",
                            description = "Rebuilt the schedule selector (Daily, Custom Days, Every N Days) for Temperature Checks and End-of-Day Reflection, plus the Custom Feelings & Factors filter tabs and inline Feeling/Factor badges, so labels stay centered, inline, and untruncated with comfortable padding."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Retention & AI Tuning",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Updated Retention Defaults",
                            tag = "Enhancement",
                            description = ChannelReleaseNotes.v0013RetentionDescription
                        ),
                        ReleaseNoteItem(
                            title = "Advanced Tuning Layout & Copy",
                            tag = "Fix",
                            description = "Eliminated text wrapping on Load Default and slider status labels. Temperature and Top-P sliders keep Provider Default consistent without morphing into \"Default\" when adjusted."
                        ),
                        ReleaseNoteItem(
                            title = "Default AI Prompt Preview & Load Default",
                            tag = "Fix",
                            description = "Conversational System Prompt now previews Sonder's full active default prompt (companion name and emoji rule) right from the start, and Load Default copies that exact prompt while keeping the safety and crisis footer protected behind the scenes."
                        ),
                        ReleaseNoteItem(
                            title = "Safe Unconfigured BYOK Provider Fallback",
                            tag = "Fix",
                            description = "Browsing a provider without an API key no longer overwrites your active working provider. Leaving without saving a valid key keeps your last working AI provider active."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Play Store Compliance & Optimization",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "R8 Code Optimization Re-Enabled",
                            tag = "Compliance",
                            description = "Re-enabled R8 release minification with explicit keep rules for Room, WorkManager, PDFBox-Android, BouncyCastle, OkHttp, ML Kit GenAI Prompt, Biometric, and Google Play In-App Updates ahead of Google Play's February 15, 2027 enforcement."
                        ),
                        ReleaseNoteItem(
                            title = "Performance & Security Hygiene",
                            tag = "Optimization",
                            description = "Maintained battery-conscious static backdrops and cached effects while auditing manifest permissions, HTTPS enforcement, and Keystore-backed handling. Dependency versions were intentionally left unchanged for 0.0.13 after being updated earlier in 0.0.12."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.12",
            versionCode = 12,
            summary = "Editable & deletable custom feelings and factors, Google Play & native GitHub in-app updates, Material 3 / OneUI / Frosted Glass / Liquid Glass UI styles with live customization sliders, floating pill navigation with slide-to-switch, fluid spring animations, Predictive Back peek, scroll position retention, privacy/performance hardening, and 71 patched dependency security advisories.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Custom Feelings, Emotions & Factors",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Editable & Deletable Custom Items",
                            tag = "Enhancement",
                            description = "Edit or delete any custom feeling, emotion, or contributing factor directly inside Check-In flows (Feelings Picker rows, factor chip long-press, and quick manage sheet) or from the new Settings → Custom Feelings & Factors screen. Past check-ins and daily entries keep their original logged labels intact."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "About > Check for Updates",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Google Play In-App Updates",
                            tag = "Enhancement",
                            description = "Play Store installs now use Google Play Core AppUpdateManager for manual and throttled background update checks—defaulting to Flexible background downloads (or Immediate when high-priority/stale)—with a direct Play Store listing link always available."
                        ),
                        ReleaseNoteItem(
                            title = "GitHub Native In-App Updater",
                            tag = "New Feature",
                            description = "Adds a live tappable link to GitHub Releases and enables native in-app APK update checks, downloads with progress, optional pre-release opt-in, SHA-256 verification, and Android installer handoff on non-Play installs. Silent background checks display a subtle \"Up to date\" badge with manual recheck anytime."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Display Mode & UI Styles",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "New UI Styles",
                            tag = "New Feature",
                            description = "Personalize Sonder's look under Display Mode with Material 3 (Default), OneUI (squircle cards, flat tonal layers, generous headers, pill controls), Frosted Glass, and Liquid Glass."
                        ),
                        ReleaseNoteItem(
                            title = "Live Glass Customization",
                            tag = "New Feature",
                            description = "Preview and tune Transparency, Blur Intensity, Refraction (Liquid Glass), Specular Border Highlight, and Tint Strength with a Reset to Defaults button. Uses real RenderEffect blur (Android 12+) and AGSL refraction shaders (Android 13+) with graceful translucent fallbacks and Battery Saver / Reduce Motion respect."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "UI & Navigation Updates",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Modern Floating Pill Navigation",
                            tag = "Enhancement",
                            description = "Introduces an adaptive floating pill bar (and matching floating pill rail on wide screens) that stays clear of scrolled content. Tap or slide across tabs with subtle haptic ticks—switching commits when you lift your finger."
                        ),
                        ReleaseNoteItem(
                            title = "Fluid UI & Predictive Back Peek",
                            tag = "Enhancement",
                            description = "Snappy Android 17-inspired spring transitions across tabs and overlays, plus live Predictive Back peek gestures so you can preview the screen behind menus before releasing."
                        ),
                        ReleaseNoteItem(
                            title = "Scroll Position Retention",
                            tag = "Enhancement",
                            description = "Retains your exact scrolled position on previous tabs and menus when backing out via gesture or button navigation."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "App Optimization & Security",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Privacy Backup Hardening",
                            tag = "Security",
                            description = "Disabled Android OS cloud auto-backup and configured explicit exclusion rules for local databases, DataStore preferences, and Keystore-bound secrets so Sonder stays strictly 100% on-device."
                        ),
                        ReleaseNoteItem(
                            title = "Transitive Dependency Security Fixes",
                            tag = "Security",
                            description = "Pinned minimum patched versions across app runtime, KSP, unit tests, and build tooling to resolve 71 dependency security advisories (6 critical, 27 high, 35 moderate, 3 low)—updating BouncyCastle to 1.87, Guava to 33.7.2-jre, Netty 4.1.x to 4.1.142.Final, Commons Lang 3 to 3.18.0, and JDOM2 to 2.0.6.1."
                        ),
                        ReleaseNoteItem(
                            title = "Performance & Dependency Updates",
                            tag = "Maintenance",
                            description = "Added Google Play App Update KTX, memoized derived feelings/factors collections to reduce GC churn and scroll jank, cached glass shaders/effects with Power Saver respect, hardened HTTPS/SHA-256 update downloads, and added R8 keep rules."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.11",
            versionCode = 11,
            summary = "Dynamic notification schedules, 10 built-in chimes plus custom audio sounds, 8 seasonal holiday themes, True Black AMOLED mode, tasteful AI emoji support, provider-aware AI tuning, streaming bug fix, and dependency cleanup/upgrades.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Notifications",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Dynamic Notifications",
                            tag = "Enhancement",
                            description = "Choose Daily, Custom Days (with optional different times for each day of the week), or Every N Days schedules for Temperature Checks and End-of-Day Reflections."
                        ),
                        ReleaseNoteItem(
                            title = "Custom Notification Sounds",
                            tag = "New Feature",
                            description = "Includes 10 new calm built-in chimes with live preview plus the ability to import your own audio files (MP3, WAV, OGG, M4A up to 5 MB). Assign a shared default or override sounds per reminder category."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Appearance & Theme",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Holiday Themes",
                            tag = "New Feature",
                            description = "Automatic calm seasonal themes for New Year's, Valentine's Day, St. Patrick's Day, Easter, 4th of July, Halloween, Thanksgiving, and Christmas—with a subtle Today badge, auto-apply toggle (takes priority over Wallpaper Dynamic during holiday dates), and manual preview/override picker."
                        ),
                        ReleaseNoteItem(
                            title = "True Black for AMOLED Devices",
                            tag = "Enhancement",
                            description = "Toggle true #000000 dark mode backgrounds across standard, Dynamic Wallpaper, and Holiday themes. Auto-detected on HDR/OLED devices, with an opt-in override when detection is uncertain."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Journaling",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Conversational AI Emoji Support",
                            tag = "Enhancement",
                            description = "Send and receive emojis naturally in AI conversations with full UTF-8 preservation across chat and PDF/Markdown exports. AI replies use emojis lightly (0–2 fitting emojis, never during distress/crisis) and include a toggle in AI Settings."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "AI Reflection Engine",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "AI Tuning (Advanced / Expert)",
                            tag = "Enhancement",
                            description = "Each BYOK provider now includes a collapsible Advanced / Expert Tuning panel showing only supported options: Conversational system prompt editing (keeping Sonder's safety footer by default, with optional override), temperature, top-P, max output tokens, and thinking/reasoning toggle & level."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Bug Fixes & Other Changes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "AI Streaming Reply Fix",
                            tag = "Fix",
                            description = "Fixed an issue where a completed AI response stayed stuck showing \"thinking\" and then disappeared with an error. Streams now close cleanly on [DONE], wait for local persistence before clearing the live bubble, and auto-save partial replies if a connection drops mid-stream."
                        ),
                        ReleaseNoteItem(
                            title = "Dependency Cleanup & Upgrades",
                            tag = "Maintenance",
                            description = "Removed leftover unused Firebase configuration files, plugins, and commented-out dependencies, and updated active libraries (Compose BOM, Room, Lifecycle, Activity Compose, WorkManager, DataStore, Core, and OkHttp) to latest compatible stable versions."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.10",
            versionCode = 10,
            summary = ChannelReleaseNotes.v0010SummaryExports,
            sections = buildList {
                add(
                    ReleaseNoteSection(
                        title = "Export Reports: Journal & Moods",
                        items = listOf(
                            ReleaseNoteItem(
                                title = "Automated Exports",
                                tag = "New Feature",
                                description = "Schedule automatic Journal & Moods exports in PDF or Markdown directly to a folder you choose via Android's system folder picker—with independent frequency (Daily, Weekly, Bi-Weekly, Monthly, or Custom 1–365 days), independent lookback date window (defaults to Last 7 Days), retention pruning, optional completion alerts, and an Export Now button."
                            ),
                            ReleaseNoteItem(
                                title = "Password/Passphrase-Protected PDFs",
                                tag = "New Feature",
                                description = "Optionally encrypt exported Journal & Moods PDFs with standard AES-256 password protection on demand or automatically. On-demand exports do not require a saved passphrase; automated password-protected PDFs use your dedicated Saved PDF Passphrase."
                            )
                        )
                    )
                )
                addAll(ChannelReleaseNotes.v0010ExtraSections)
                add(
                    ReleaseNoteSection(
                        title = "Smart Local Guide",
                        items = listOf(
                            ReleaseNoteItem(
                                title = "Removal of Smart Local Guide",
                                tag = "Feature Removal",
                                description = ChannelReleaseNotes.v0010SmartLocalRemovalDescription
                            )
                        )
                    )
                )
                add(
                    ReleaseNoteSection(
                        title = "AI Reflection Engine",
                        items = listOf(
                            ReleaseNoteItem(
                                title = "Tappable Links",
                                tag = "Fix",
                                description = "Everywhere the AI agent and model name appear—including the Today status pill, Journal archive badge, Conversational editor subtitle, streaming and saved AI chat headers, Insights AI Trend Analysis badge, and Settings hub—is now tappable and opens Settings → AI Reflection Engine."
                            )
                        )
                    )
                )
                add(
                    ReleaseNoteSection(
                        title = "Bug Fixes",
                        items = listOf(
                            ReleaseNoteItem(
                                title = "App-Wide Markdown Support",
                                tag = "Fix",
                                description = ChannelReleaseNotes.v0010MarkdownFixDescription
                            )
                        )
                    )
                )
            }
        ),
        ReleaseNotesEntry(
            versionName = "0.0.7",
            versionCode = 7,
            summary = "Faster check-ins with recent tags, live rich Markdown in AI chats and PDF exports, Gemini 4 Helium preset, and built-in Release Notes.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Temperature & End-of-Day Check-Ins",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Recent Feelings & Emotions",
                            tag = "Enhancement",
                            description = "Both Temperature Checks and End-of-Day Check-Ins now showcase a shared Recent row with up to 8 of your most recently logged feelings and emotions while keeping mood-and-intensity dynamic suggestions intact."
                        ),
                        ReleaseNoteItem(
                            title = "Recent Contributing Factors",
                            tag = "Enhancement",
                            description = "Both check-in flows now highlight up to 8 of your most recently used contributing factors at the top of the section for quick one-tap selection."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Conversational AI Journaling",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Live Markdown Support",
                            tag = "Enhancement",
                            description = "AI replies (including live streaming responses) now render rich Markdown directly inside chat—supporting headings, bold, italic, bullet and numbered lists, inline code, code blocks, blockquotes, horizontal rules, and clickable links."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Export Reports",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "PDF Markdown Support",
                            tag = "Enhancement",
                            description = "In addition to separate Markdown export, PDF reports now cleanly render Markdown styling whenever used in Open-Ended entries, Prompt-Based responses, Conversational AI chats, reflection notes, and day takeaways."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Bring Your Own Key (BYOK)",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Gemini Model Preset Update",
                            tag = "Enhancement",
                            description = "Replaced the Gemini 4 Hydrogen preset with Gemini 4 Helium in Google Gemini presets. No functionality changes."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "About & Settings",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Release Notes in About",
                            tag = "New Feature",
                            description = "Added a tappable Release Notes row under Check for Updates in Settings → About that opens a popup showing what's new in the current version, with a button to view previous versions (0.0.1–0.0.6)."
                        ),
                        ReleaseNoteItem(
                            title = "Tappable Version Footer",
                            tag = "New Feature",
                            description = "Tapping the current version footer anywhere on Settings or its sub-pages opens the same Release Notes popup."
                        ),
                        ReleaseNoteItem(
                            title = "Release Notes Popup on First Launch",
                            tag = "New Feature",
                            description = "Automatically displays the Release Notes popup once on the first launch after a new install or update (after unlocking if App Lock is enabled)."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.6",
            versionCode = 6,
            summary = "Saved backup passphrases with Android Keystore protection, automated folder backups, consistent AI model naming, and Android 17 support.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Saved Backup Passphrase",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Set Once, Reuse Anywhere",
                            tag = "New Feature",
                            description = "Save a default backup passphrase (encrypted at rest using Android Keystore AES-256-GCM) so you no longer have to re-enter it on every manual encrypted backup."
                        ),
                        ReleaseNoteItem(
                            title = "Flexible Manual Overrides",
                            tag = "Enhancement",
                            description = "When creating an encrypted manual backup with a saved passphrase configured, choose how to proceed:",
                            details = listOf(
                                "Use Saved Passphrase immediately.",
                                "Use a One-Time Passphrase for that archive only.",
                                "Update Saved Passphrase & Back Up to replace your default passphrase permanently."
                            )
                        ),
                        ReleaseNoteItem(
                            title = "Identity Verification",
                            tag = "Enhancement",
                            description = "Updating or removing a saved passphrase requires verifying your identity via Biometrics / Device Screen Lock, your Sonder 4-digit passcode, or your current saved passphrase."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Automated Backups",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "User-Selected Folder",
                            tag = "New Feature",
                            description = "Pick any destination folder via the Android system folder picker (Storage Access Framework) with no broad storage permissions required."
                        ),
                        ReleaseNoteItem(
                            title = "Customizable Frequency",
                            tag = "New Feature",
                            description = "Schedule background backups Daily, Weekly, Monthly, or on a Custom interval (every N days, from 1 to 365)."
                        ),
                        ReleaseNoteItem(
                            title = "Encryption & API Key Controls",
                            tag = "New Feature",
                            description = "Choose between Encrypted (requires a saved passphrase) or Unencrypted (Plain JSON) automated backups, and optionally include saved BYOK API keys (off by default, with a clear security warning if paired with unencrypted exports)."
                        ),
                        ReleaseNoteItem(
                            title = "Retention Pruning",
                            tag = "New Feature",
                            description = "Keep the past 5 backups by default, or customize retention to 3, 10, any custom count (1–100), or Keep All—older automated archives (Sonder_AutoBackup_*.sonderbackup) are pruned automatically without touching unrelated files."
                        ),
                        ReleaseNoteItem(
                            title = "Silent by Default & On-Demand Runs",
                            tag = "Enhancement",
                            description = "Automated backups run quietly in the background with last-run status displayed in Settings → Backup & Restore, an optional completion notification toggle, and a Back Up to Folder Now button."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Bug Fixes & Platform Updates",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "AI Naming Consistency",
                            tag = "Fix",
                            description = "Fixed inconsistent model labels across the Today badge, Journal header, Insights trend card, Settings hub, AI Reflection Engine, and Custom AI setup screens so every surface consistently follows {Agent_Name} (Simple_Model_Name), such as Sonder (Gemini 4 Hydrogen), Sonder (Gemini Nano), and Sonder (Smart Local Guide)."
                        ),
                        ReleaseNoteItem(
                            title = "Android 17 Targeting",
                            tag = "Enhancement",
                            description = "Updated targetSdk to API Level 37 (versionCode 6, versionName 0.0.6)."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.5",
            versionCode = 5,
            summary = ChannelReleaseNotes.v005Summary,
            sections = listOf(
                ReleaseNoteSection(
                    title = "New Features",
                    items = buildList {
                        add(
                            ReleaseNoteItem(
                                title = "Multiple Emotional Temperature Check Reminders",
                                tag = "New Feature",
                                description = "Schedule as many daily temperature check-in reminders as you need, each with its own time, label, and on/off toggle."
                            )
                        )
                        addAll(ChannelReleaseNotes.v005ExtraItems)
                        add(
                            ReleaseNoteItem(
                                title = "New Journaling Styles",
                                tag = "New Feature",
                                description = "Choose how you want to reflect for every entry:",
                                details = listOf(
                                    "Open-Ended: Write freely with no structure or AI required.",
                                    "Prompt-Based: Browse and pick prompts to add to your entry, with smart recommendations surfaced from your emotional temperature check-ins (or expandable categories when no check-in data is logged).",
                                    "Conversational: Guided AI reflection (when AI is enabled)."
                                )
                            )
                        )
                        add(
                            ReleaseNoteItem(
                                title = "Optional AI Controls",
                                tag = "New Feature",
                                description = ChannelReleaseNotes.v005AiOffDescription
                            )
                        )
                        add(
                            ReleaseNoteItem(
                                title = "Customizable AI Companion Name & Model Labels",
                                tag = "New Feature",
                                description = "AI replies now display the companion name with a simple model name in parentheses—such as Sonder (Gemini 4 Hydrogen), Sonder (Gemini Nano), or Sonder (Smart Local Guide). You can rename Sonder in AI Settings (applied to chat labels, AI persona, exports, and backups), and each past reply remembers the exact model that generated it."
                            )
                        )
                    }
                ),
                ReleaseNoteSection(
                    title = "Improvements",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Upgraded Journal Experience",
                            tag = "Enhancement",
                            description = "The Journal tab now opens to a list of days with entries, supports multiple separate entries per day, and lets you delete individual entries."
                        ),
                        ReleaseNoteItem(
                            title = "Refreshable Day Takeaways",
                            tag = "Enhancement",
                            description = "Save or update an AI takeaway on any selected day across all entries logged that day—never locked after a single use, so it stays up to date as you add, edit, or delete entries."
                        ),
                        ReleaseNoteItem(
                            title = "New About Menu & Consistent Settings Footer",
                            tag = "New Feature",
                            description = "Added an About screen with open-source credits, update checks for Google Play (GitHub coming soon), and developer info linking to Gage Randall's website (https://www.gagerandall.page/), plus a consistent version footer at the bottom of every Settings screen."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Fixes & Reliability",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Reminder Reliability",
                            tag = "Fix",
                            description = "Improved scheduling consistency and automatic rescheduling of all reminders after device reboots or clock/timezone changes."
                        ),
                        ReleaseNoteItem(
                            title = "Data Migration, Export & Backup Consistency",
                            tag = "Enhancement",
                            description = "Added safe, lossless local data migrations and updated PDF/Markdown exports and .sonderbackup backup/restore to include multi-style journal entries, per-message model labels, custom AI companion names, and new reminder schedules."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.4",
            versionCode = 4,
            summary = "100% local-first privacy migration, redesigned BYOK setup with Groq support, reorganized Settings hub, Crisis Resources, unified Backup & Restore, and export fixes.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Privacy & Local-First",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Cloud Integrations Removed",
                            tag = "Enhancement",
                            description = "Completely removed Firebase, Google Account sign-in, keyless cloud AI, and Google Drive integration so all data remains privately on your device."
                        ),
                        ReleaseNoteItem(
                            title = "Private AI Execution",
                            tag = "Enhancement",
                            description = "AI reflections now run strictly via on-device Gemini Nano (on supported devices), Sonder's built-in Smart Local Guide, or your own API key (BYOK)."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "AI Engine & BYOK Upgrades",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Groq & Updated Presets",
                            tag = "New Feature",
                            description = "Added Groq alongside updated top default models for Gemini, OpenAI, Grok, OpenRouter, and OpenAI-compatible endpoints."
                        ),
                        ReleaseNoteItem(
                            title = "API-Key-First Provider Setup",
                            tag = "Enhancement",
                            description = "Redesigned provider setup around entering your API key first to load a live selectable model menu, with curated presets as quick alternatives."
                        ),
                        ReleaseNoteItem(
                            title = "Key Entry & Portal Shortcuts",
                            tag = "Enhancement",
                            description = "Added clipboard paste and show/hide visibility controls for API keys, plus direct links to each provider's API key portal."
                        ),
                        ReleaseNoteItem(
                            title = "Connection Test Fix",
                            tag = "Fix",
                            description = "Fixed an issue where testing a custom AI model returned an empty response."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Settings, Resources & Backup",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Reorganized Settings Hub",
                            tag = "Enhancement",
                            description = "Reorganized Settings into a clean hub with dedicated sections for AI Reflection Engine, Export Reports, Backup & Restore, Appearance & Color Themes, Reminders, Privacy & Security, and Support & Crisis Resources."
                        ),
                        ReleaseNoteItem(
                            title = "Support & Crisis Resources",
                            tag = "New Feature",
                            description = ChannelReleaseNotes.v004ResourcesDescription
                        ),
                        ReleaseNoteItem(
                            title = "Unified Backup & Restore",
                            tag = "New Feature",
                            description = "Introduced unified Backup & Restore supporting passphrase-encrypted or unencrypted backups (with AI API keys excluded by default and an unencrypted warning if opted in) and a choice to merge or replace existing data on restore."
                        ),
                        ReleaseNoteItem(
                            title = "Dynamic Settings Footer",
                            tag = "Enhancement",
                            description = "Updated the Settings footer to dynamically show the current version, version code, and copyright notice."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Export & Bug Fixes",
                    items = buildList {
                        add(
                            ReleaseNoteItem(
                                title = "Standardized Export Metadata",
                                tag = "Enhancement",
                                description = "Standardized exported report filenames and ensured PDF/Markdown headers accurately display export dates and selected date ranges."
                            )
                        )
                        addAll(ChannelReleaseNotes.v004ExtraBugFixItems)
                        add(
                            ReleaseNoteItem(
                                title = "Keyboard Layout Fixes",
                                tag = "Fix",
                                description = "Fixed keyboard overlap on optional quick notes during Temperature Checks and End-of-Day Check-Ins, and eliminated the extra gap above the keyboard in AI Journaling."
                            )
                        )
                    }
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.3",
            versionCode = 3,
            summary = ChannelReleaseNotes.v003Summary,
            sections = listOf(
                ReleaseNoteSection(
                    title = ChannelReleaseNotes.v003ExportSectionTitle,
                    items = buildList {
                        add(
                            ReleaseNoteItem(
                                title = "Upgraded Report Exports & Date Selection",
                                tag = "Enhancement",
                                description = "Added Yesterday, Specific Date, and Custom Date Range calendar pickers for PDF, Markdown, Share, and Google Drive exports."
                            )
                        )
                        addAll(ChannelReleaseNotes.v003ExtraExportItems)
                    }
                ),
                ReleaseNoteSection(
                    title = "AI Engines & Security",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "All AI Engine Modes & Custom AI (BYOK) Submenu",
                            tag = "New Feature",
                            description = "Added Smart Local Guide (No Onboard Gemini) for devices without onboard Gemini Nano, plus a minimalist Custom AI submenu where you can save independent API keys, pick preset or custom models, and test connections for Google Gemini, OpenAI, xAI Grok, OpenRouter, and OpenAI-compatible endpoints."
                        ),
                        ReleaseNoteItem(
                            title = "Encrypted API Key Backup",
                            tag = "New Feature",
                            description = "Keys stay encrypted locally on your device by default with passphrase-encrypted .sonderkeys private file export/restore, plus an optional end-to-end encrypted Google Cloud Vault backup."
                        ),
                        ReleaseNoteItem(
                            title = "Stronger On-Device App Lock",
                            tag = "Enhancement",
                            description = "Added native Android authentication supporting Fingerprint, Face Recognition, and Device PIN/Pattern/Password (standalone or paired with your 4-digit passcode), re-authentication before changing lock settings, and optional Recent Apps privacy hiding."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Fixes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Adaptive Launcher Icon Fix",
                            tag = "Fix",
                            description = "Fixed the bug where Sonder's launcher icon appeared as a solid black square on adaptive/themed Android launchers while keeping the original icon artwork unchanged."
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.2",
            versionCode = 2,
            summary = "Dynamic mood and intensity feeling suggestions, upgraded offline Smart Local Guide with Reflection Focus chips, and Material You dynamic wallpaper theme.",
            sections = listOf(
                ReleaseNoteSection(
                    title = "Check-Ins & Themes",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Dynamic Mood & Intensity Suggestions (Check-In)",
                            tag = "Enhancement",
                            description = "Quick-pick feelings before opening the 850+ browser now respond live to both your chosen mood level (Low through Radiant) and Emotional Temperature band (Quiet, Moderate, or Intense), alongside a curated row of contrasting/mixed feelings, a Shuffle option for fresh matches, and pinned selections that stay put as you adjust your mood."
                        ),
                        ReleaseNoteItem(
                            title = "Adaptive Wallpaper Theme (Material You)",
                            tag = "New Feature",
                            description = "Added a Wallpaper Dynamic color theme in Settings that automatically pulls your light and dark Material 3 palette from your device wallpaper on Android 12+ (with a graceful fallback on older Android versions)."
                        )
                    )
                ),
                ReleaseNoteSection(
                    title = "Offline Mode & Reflection Engine",
                    items = listOf(
                        ReleaseNoteItem(
                            title = "Upgraded Offline Mode (Offline · Smart Local Guide)",
                            tag = "Enhancement",
                            description = "Enhanced on-device emotional intelligence for devices with or without Gemini Nano:",
                            details = listOf(
                                ChannelReleaseNotes.v002OfflineDetail,
                                "Added selectable Reflection Focus chips in the Journal (Auto, Unpack Feelings, Triggers & Factors, Body & Energy, Perspective, and Next Step) alongside automatic rotation tracking so journaling questions and self-care recommendations don't repeat from session to session.",
                                "Feeds your local pattern summary and anti-repetition history into on-device Gemini Nano and optional Gemini Online reflections as well."
                            )
                        )
                    )
                )
            )
        ),
        ReleaseNotesEntry(
            versionName = "0.0.1",
            versionCode = 1,
            summary = "Initial Release.",
            sections = emptyList()
        )
    )

    fun currentVersion(versionName: String): ReleaseNotesEntry =
        allVersions.firstOrNull { it.versionName == versionName } ?: allVersions.first()

    fun previousVersions(versionName: String): List<ReleaseNotesEntry> =
        allVersions.filterNot { it.versionName == versionName }
}
