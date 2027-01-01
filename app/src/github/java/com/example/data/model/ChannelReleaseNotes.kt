package com.example.data.model

internal object ChannelReleaseNotes {
    const val GOOGLE_PLAY_V013_BETA_NOTES: String =
        "What's New in Sonder 0.1.3 (Beta):\n" +
            "• Channel Split: Moved PHQ-9 & GAD-7 check-ins strictly to the GitHub Releases build. The Google Play build now focuses purely on journaling and mood tracking.\n" +
            "• GitHub Unchanged: Full check-ins, reminders, exports, and history remain intact on GitHub Releases.\n" +
            "• Version 0.1.3 (20)."

    val v013Entry: ReleaseNotesEntry = ReleaseNotesEntry(
        versionName = "0.1.3",
        versionCode = 20,
        summary = "Completes the channel split for clinical assessments: the GitHub Releases build keeps PHQ-9 and GAD-7 assessments unchanged, while the Google Play build focuses strictly on journaling and mood tracking to meet Play Console Requirements.",
        sections = listOf(
            ReleaseNoteSection(
                title = "Distribution & Play Compliance",
                items = listOf(
                    ReleaseNoteItem(
                        title = "Channel-Scoped PHQ-9 & GAD-7 Isolation",
                        tag = "Compliance",
                        description = "Moved PHQ-9 & GAD-7 screening screens, questions, disclaimers, trend chart, reminder controls, automated screening exports, PDF/Markdown report rendering, AI prompt notes, and credits exclusively into the github flavor. The GitHub Releases build keeps every feature exactly as before."
                    ),
                    ReleaseNoteItem(
                        title = "Journaling & Mood-Only Google Play Build",
                        tag = "Compliance",
                        description = "The Google Play build now ships without clinical screening instruments, entry points, notifications, exports, or credits—focusing solely on daily mood check-ins, journaling, AI reflections, charts, and Crisis Resources—while keeping database schema and backup compatibility intact."
                    )
                )
            ),
            ReleaseNoteSection(
                title = "Maintenance",
                items = listOf(
                    ReleaseNoteItem(
                        title = "Version Increment & Guardrails",
                        tag = "Maintenance",
                        description = "Updated version to 0.1.3 (versionCode 20) and added assessment channel-isolation guardrails to BUILDING.md."
                    )
                )
            )
        )
    )

    const val playV010BetaDisclaimerLine: String =
        "• Disclaimers: Clear non-diagnostic notices on screenings, AI & About.\n"

    const val playV010ExportsLine: String =
        "• Separate Automated Exports: Schedule Journal & Moods and PHQ-9 & GAD-7 reports independently (PDF/Markdown, custom cadence & date range).\n"

    const val v010Summary: String =
        "Sonder graduates to Beta! Adds a calm 8-step fresh-install Onboarding wizard (re-runnable anytime from Settings → About), a subtle AI content reporting flag to email sonder.ai-reporting@gagerandall.page with exact prompt/context metadata, unintrusive non-diagnostic disclaimers across screenings and AI outputs, and patches two transitive security vulnerabilities (Apache HttpClient XSS and jose4j JWE DoS)."

    const val v010OnboardingRemindersDetail: String =
        "Reminders (Temperature Checks, End-of-Day Reflection, and PHQ-9 & GAD-7 with notification permission prompt)."

    const val v010DisclaimersDescription: String =
        "Added concise, calm reminders that Sonder is a self-reflection tool and not intended for medical diagnosis across the Today bi-weekly due banner, Insights AI Trend Analysis card, Conversational AI composer, Day Reflection Takeaway card, and About screen (in addition to existing PHQ-9, GAD-7, and PDF/Markdown notices)."

    const val v0015StyleCoverageDescription: String =
        "Unified every screen, overlay, top bar, modal dialog, bottom sheet, PIN keypad, badge pill, chart track, and nested card—spanning Today, Journal (Archive, Day Detail & Editors), Insights, Check-Ins, Assessments, Custom AI setup, App Lock, About, Resources, and Settings—so every component adapts cleanly across Material 3, OneUI, Frosted Glass, and Liquid Glass. Nested panels use a lightweight matching surface helper to keep scrolling smooth with zero double-blur overhead."

    const val v0013RetentionDescription: String =
        "Automated Journal & Moods and PHQ-9 & GAD-7 exports now default to Keep All. Automated backups default to keeping the last 7 backups."

    const val v0010SummaryExports: String =
        "Independent automated exports for Journal & Moods and PHQ-9 & GAD-7, AES-256 password-protected PDFs, Smart Local Guide removal, tappable AI engine links, and app-wide Markdown fixes."

    val v0010ExtraSections: List<ReleaseNoteSection> = listOf(
        ReleaseNoteSection(
            title = "Export Reports: PHQ-9 & GAD-7",
            items = listOf(
                ReleaseNoteItem(
                    title = "Automated Exports",
                    tag = "New Feature",
                    description = "Configure a completely separate, independent automated export schedule for PHQ-9 & GAD-7 screening reports—with its own on/off toggle, destination folder (plus a quick shortcut to reuse the Journal & Moods folder), PDF or Markdown format, frequency, lookback date window (defaults to Last 7 Days), retention pruning, optional completion alerts, and Export Now button."
                ),
                ReleaseNoteItem(
                    title = "Password-Protected PDFs",
                    tag = "New Feature",
                    description = "Protect PHQ-9 & GAD-7 PDF reports with AES-256 encryption on demand or automatically with your dedicated Saved PDF Passphrase (with a one-tap option to match your Saved Backup Passphrase and identity verification before updating or removing it)."
                )
            )
        )
    )

    const val v0010SmartLocalRemovalDescription: String =
        "Smart Local Guide has been deprecated and removed from selectable AI engines and fallbacks. AI features now default to Off unless on-device Gemini Nano is available or you have configured an API key for a selected AI service. Past messages created with Smart Local Guide keep their original historical labels, and all non-AI check-ins, journals, charts, and screenings continue working 100% offline."

    const val v0010MarkdownFixDescription: String =
        "Fixed missing Markdown rendering across Temperature Check notes, End-of-Day summaries, Day Reflection Takeaways, and Insights AI Trend Analysis (overview, patterns, factors, assessment note, and self-care bullets). Added clean plain-text stripping for Journal Archive and Day Detail previews, plus a live Write / Preview toggle in Open-Ended and Prompt-Based journal editors."

    const val v005Summary: String =
        "Multiple temperature reminders, custom PHQ-9 & GAD-7 schedules, multi-style journaling, optional AI off mode, customizable companion name, and About screen."

    val v005ExtraItems: List<ReleaseNoteItem> = listOf(
        ReleaseNoteItem(
            title = "Custom PHQ-9 & GAD-7 Check-In Schedule",
            tag = "New Feature",
            description = "Pick your preferred reminder time, choose a calendar start date, set your cadence (bi-weekly, monthly, or custom day/week intervals), and see the exact date and time of your next check-in."
        )
    )

    const val v005AiOffDescription: String =
        "Turn off all AI features completely (including Gemini Nano, Smart Local Guide, and Custom AI) in Settings → AI Reflection Engine. AI-dependent features are dimmed with a reminder to re-enable AI, while check-ins, charts, screenings, and non-AI journaling remain fully available."

    const val v004ResourcesDescription: String =
        "Added Support & Crisis Resources (also accessible directly from PHQ-9 and GAD-7 screenings) with quick actions to call or text 911, 988, and the Crisis Text Line, plus curated adult and youth support links."

    val v004ExtraBugFixItems: List<ReleaseNoteItem> = listOf(
        ReleaseNoteItem(
            title = "PHQ-9 & GAD-7 Period Accuracy",
            tag = "Fix",
            description = "Corrected PHQ-9 and GAD-7 reports to reflect the exact 14-day period prior to the date taken."
        )
    )

    const val v003Summary: String =
        "Upgraded date-range report exports, separated screening reports, BYOK submenu, encrypted key backups, stronger App Lock, and adaptive launcher icon fix."

    const val v003ExportSectionTitle: String = "Exports & Screening Reports"

    val v003ExtraExportItems: List<ReleaseNoteItem> = listOf(
        ReleaseNoteItem(
            title = "Separated PHQ-9 & GAD-7 Reports",
            tag = "New Feature",
            description = "Added a report switcher so PHQ-9 and GAD-7 wellness screenings export cleanly on their own instead of being combined with journal and mood logs."
        )
    )

    const val v002OfflineDetail: String =
        "Seamlessly analyzes your check-in history on-device—surfacing top mood lifters, energy drains, time-of-day rhythms, co-occurring mixed feelings, and PHQ-9/GAD-7 shifts—even on devices without Gemini Nano."
}
