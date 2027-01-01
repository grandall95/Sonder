package com.example.data.model

internal object ChannelReleaseNotes {
    const val GOOGLE_PLAY_V013_BETA_NOTES: String =
        "What's New in Sonder 0.1.3 (Beta):\n" +
            "• Focused Google Play Build: Streamlined Sonder on Google Play to focus purely on daily mood check-ins, journaling, charts, AI reflections, and crisis resources.\n" +
            "• Channel Split: Features outside journaling and mood tracking now live solely in the separate GitHub Releases edition.\n" +
            "• Your Data & Backups: Existing journals, moods, settings, and encrypted backups continue working seamlessly.\n" +
            "• Version 0.1.3 (20)."

    val v013Entry: ReleaseNotesEntry = ReleaseNotesEntry(
        versionName = "0.1.3",
        versionCode = 20,
        summary = "Refines the Google Play release to focus strictly on personal journaling, mood tracking, self-care insights, and support resources under the two-channel split.",
        sections = listOf(
            ReleaseNoteSection(
                title = "Distribution & Channel Focus",
                items = listOf(
                    ReleaseNoteItem(
                        title = "Focused Journaling & Mood Experience",
                        tag = "Compliance",
                        description = "Aligned the Google Play channel strictly around daily temperature checks, end-of-day reflections, journaling, mood trends, AI reflections, and Support & Crisis Resources."
                    ),
                    ReleaseNoteItem(
                        title = "Clean Onboarding, Reminders, Exports & Credits",
                        tag = "Improvement",
                        description = "Streamlined Onboarding, Reminders, Report Exports, Backup summaries, and About credits to reflect only the features available in the Google Play build while keeping backup compatibility intact."
                    )
                )
            ),
            ReleaseNoteSection(
                title = "Maintenance",
                items = listOf(
                    ReleaseNoteItem(
                        title = "Version Increment & Guardrails",
                        tag = "Maintenance",
                        description = "Updated version to 0.1.3 (versionCode 20) and documented channel isolation guardrails in BUILDING.md."
                    )
                )
            )
        )
    )

    const val playV010BetaDisclaimerLine: String =
        "• Disclaimers: Clear non-diagnostic notices on AI & About.\n"

    const val playV010ExportsLine: String =
        "• Automated Exports: Schedule Journal & Moods reports independently (PDF/Markdown, custom cadence & date range).\n"

    const val v010Summary: String =
        "Sonder graduates to Beta! Adds a calm 8-step fresh-install Onboarding wizard (re-runnable anytime from Settings → About), a subtle AI content reporting flag to email sonder.ai-reporting@gagerandall.page with exact prompt/context metadata, unintrusive non-diagnostic disclaimers across AI outputs and About, and patches two transitive security vulnerabilities (Apache HttpClient XSS and jose4j JWE DoS)."

    const val v010OnboardingRemindersDetail: String =
        "Reminders (Temperature Checks and End-of-Day Reflection with notification permission prompt)."

    const val v010DisclaimersDescription: String =
        "Added concise, calm reminders that Sonder is a self-reflection tool and not intended for medical diagnosis across the Insights AI Trend Analysis card, Conversational AI composer, Day Reflection Takeaway card, and About screen."

    const val v0015StyleCoverageDescription: String =
        "Unified every screen, overlay, top bar, modal dialog, bottom sheet, PIN keypad, badge pill, chart track, and nested card—spanning Today, Journal (Archive, Day Detail & Editors), Insights, Check-Ins, Custom AI setup, App Lock, About, Resources, and Settings—so every component adapts cleanly across Material 3, OneUI, Frosted Glass, and Liquid Glass. Nested panels use a lightweight matching surface helper to keep scrolling smooth with zero double-blur overhead."

    const val v0013RetentionDescription: String =
        "Automated Journal & Moods exports now default to Keep All. Automated backups default to keeping the last 7 backups."

    const val v0010SummaryExports: String =
        "Automated exports for Journal & Moods, AES-256 password-protected PDFs, Smart Local Guide removal, tappable AI engine links, and app-wide Markdown fixes."

    val v0010ExtraSections: List<ReleaseNoteSection> = emptyList()

    const val v0010SmartLocalRemovalDescription: String =
        "Smart Local Guide has been deprecated and removed from selectable AI engines and fallbacks. AI features now default to Off unless on-device Gemini Nano is available or you have configured an API key for a selected AI service. Past messages created with Smart Local Guide keep their original historical labels, and all non-AI check-ins, journals, and charts continue working 100% offline."

    const val v0010MarkdownFixDescription: String =
        "Fixed missing Markdown rendering across Temperature Check notes, End-of-Day summaries, Day Reflection Takeaways, and Insights AI Trend Analysis (overview, patterns, factors, and self-care bullets). Added clean plain-text stripping for Journal Archive and Day Detail previews, plus a live Write / Preview toggle in Open-Ended and Prompt-Based journal editors."

    const val v005Summary: String =
        "Multiple temperature reminders, multi-style journaling, optional AI off mode, customizable companion name, and About screen."

    val v005ExtraItems: List<ReleaseNoteItem> = emptyList()

    const val v005AiOffDescription: String =
        "Turn off all AI features completely (including Gemini Nano, Smart Local Guide, and Custom AI) in Settings → AI Reflection Engine. AI-dependent features are dimmed with a reminder to re-enable AI, while check-ins, charts, and non-AI journaling remain fully available."

    const val v004ResourcesDescription: String =
        "Added Support & Crisis Resources with quick actions to call or text 911, 988, and the Crisis Text Line, plus curated adult and youth support links."

    val v004ExtraBugFixItems: List<ReleaseNoteItem> = emptyList()

    const val v003Summary: String =
        "Upgraded date-range report exports, BYOK submenu, encrypted key backups, stronger App Lock, and adaptive launcher icon fix."

    const val v003ExportSectionTitle: String = "Exports & Reports"

    val v003ExtraExportItems: List<ReleaseNoteItem> = emptyList()

    const val v002OfflineDetail: String =
        "Seamlessly analyzes your check-in history on-device—surfacing top mood lifters, energy drains, time-of-day rhythms, and co-occurring mixed feelings—even on devices without Gemini Nano."
}
