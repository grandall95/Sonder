# Sonder — Google Play Store Listing & Upload Package

All graphic assets in this folder are formatted to Google Play Console's exact upload specifications and match the app's bundled adaptive launcher icon.

---

## 1. Included Graphic Assets

| Play Console Field | File | Format & Dimensions | Status |
| :--- | :--- | :--- | :--- |
| **App icon** | `play_store_assets/app_icon_512x512.png` | 512 × 512 px · 32-bit PNG · Full-bleed square (< 1 MB) | Ready to upload |
| **Feature graphic** | `play_store_assets/feature_graphic_1024x500.png` | 1024 × 500 px · 24-bit PNG (no alpha, < 15 MB) | Ready to upload |
| **Phone screenshot 1 (Today)** | `play_store_assets/screenshots/01_today_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |
| **Phone screenshot 2 (Journal)** | `play_store_assets/screenshots/02_journal_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |
| **Phone screenshot 3 (Insights)** | `play_store_assets/screenshots/03_insights_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |
| **Phone screenshot 4 (Account & AI)** | `play_store_assets/screenshots/04_settings_ai_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |
| **Phone screenshot 5 (Export & Themes)** | `play_store_assets/screenshots/05_export_themes_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |
| **Phone screenshot 6 (Reminders & Lock)** | `play_store_assets/screenshots/06_reminders_passcode_1080x1920.png` | 1080 × 1920 px (9:16) · 24-bit PNG | Ready to upload |

*Note: Your original 1080×2400 (20:9) captures exceed Google Play Console's maximum 2:1 aspect ratio limit, so they have been cleanly framed into exact 9:16 (`1080×1920`) PNG24 files without cropping any UI. Untouched originals are also preserved in `play_store_assets/screenshots/raw/`.*

---

## 2. Main Store Listing Copy

### App Name (Max 30 characters)
```
Sonder
```
*(6 / 30 characters — matches the Android launcher label. Optional alternative: `Sonder: Mood & Mindful Journal` — 30 / 30 characters.)*

### Short Description (Max 80 characters)
```
Offline-first mood check-ins, 850+ feelings, AI journaling & clean PDF reports
```
*(78 / 80 characters)*

### Full Description (Max 4,000 characters)
```
Human emotions are rarely just one word. You can feel grateful and exhausted, hopeful and anxious, or calm yet restless all in the same afternoon.

Sonder is a clean, minimalist, offline-first mood tracker and reflection journal designed to honor emotional complexity without clutter, accounts, or distractions.

CHECK IN THROUGHOUT THE DAY
• Five Minimalist Mood Faces: Quickly capture your emotional state at a glance from Low to Radiant.
• Emotional Temperature Checks: Gauge how intense a moment feels on a 1–10 scale whenever your mood shifts.
• 850+ Feelings with Definitions: Pick any number of feelings across a comprehensive emotional lexicon complete with cultural origins and definitions—or add your own custom feelings and moods.
• Contributing Factors: Tag what is shaping your day (Work, Health, Sleep, Relationships, Weather, Rest, Nature, and more) plus custom factors.

END-OF-DAY REFLECTION & HYBRID AI JOURNALING
• Unwind at the end of the day by reviewing your temperature checks, selecting your overall mood, and seamlessly transitioning into a guided journaling conversation.
• Offline-First On-Device AI: Supports local on-device Gemini Nano on compatible Android devices so reflections can stay completely private and offline.
• Optional Gemini Online: Sign in with Google whenever you choose to unlock cloud Gemini for deeper multi-turn conversations and multi-week trend analysis.
• Prefer writing solo? Save offline manual journal notes anytime without AI.

TRENDS, SELF-CARE & BI-WEEKLY CHECK-INS
• Visual Mood & Intensity Charts: Spot patterns across 7, 14, or 30 days alongside your most frequent feelings and top contributing factors.
• Personalized Self-Care Guidance: Generate grounded, non-judgmental reflections and practical self-care suggestions tailored to your recent logs.
• Bi-Weekly PHQ-9 & GAD-7 Screenings: Optional every-14-day self-reflection questionnaires with clear score history and severity bands to help you track longer-term wellbeing over time.

CLEAN PDF EXPORTS & PRIVACY BY DESIGN
• Export Print-Ready PDF Reports (or Markdown): Generate clean, structured reports containing your daily temperature checks, end-of-day moods, journal conversations, takeaways, and PHQ-9/GAD-7 history.
• Save Anywhere: Export directly to your device, share via your device's share sheet, or upload straight to a dedicated "Sonder Wellness Reports" folder in Google Drive.
• Built for Privacy: Works 100% offline locally on your device by default, with optional 4-digit passcode lock, optional private cloud backup, dark mode, five calming color themes, and customizable daily and bi-weekly reminders.

WELLNESS DISCLAIMER
Sonder is a personal emotional wellness and self-reflection journal. PHQ-9, GAD-7, and AI-assisted reflections are intended for personal awareness only and do not provide medical advice, clinical diagnosis, or mental health treatment. If you are experiencing severe distress or thoughts of self-harm, please reach out to a qualified healthcare professional or contact 988 (US & Canada) or your local emergency services.
```

---

## 3. Categorization & Store Metadata Suggestions

- **App Category:** Health & Fitness *(or Lifestyle)*
- **Tags:** Journaling, Mental health, Mood tracker, Mindfulness, Self-care
- **Release Notes (v0.0.7 — Google Play, 479 / 500 chars):**
  > What's New in Sonder 0.0.7:
  > • Recent Feelings & Factors: Quickly pick from up to 8 recently used feelings and factors in Temperature & End-of-Day check-ins.
  > • Live Markdown in AI Chats: Rich formatting for headings, bold, italics, lists, code, quotes, and links.
  > • PDF Markdown Support: Markdown in any journal type renders cleanly in exported PDFs.
  > • BYOK Update: Updated Gemini preset to Gemini 4 Helium.
  > • Release Notes: First-launch popup, About section row, and tappable Settings footer.
- **Release Notes (v1.0):**
  > Initial release of Sonder — offline-first mood temperature checks, 850+ feelings with definitions, end-of-day AI journaling (on-device Gemini Nano & optional Gemini Online), bi-weekly PHQ-9/GAD-7 self-reflection check-ins, dark mode & 5 color themes, passcode lock, reminders, and PDF export to device or Google Drive.

---

## 4. Play Console Declarations Reference

### Data Safety Form
- **Does your app collect or share user data?** Yes *(only if the user voluntarily opts in to Google Sign-In, Cloud Backup, Gemini Online, or Google Drive export; core local journaling stays strictly on-device).*
- **Data types (all optional, user-initiated):**
  - *Personal info (Name, Email address, User ID)* — Account management (optional Google Sign-In).
  - *Health & fitness / User-generated content (Mood check-ins, journal text, PHQ-9/GAD-7 scores)* — App functionality (only transmitted when user enables optional Cloud Backup or uses Gemini Online).
  - *Files & docs* — App functionality (only when user exports a report to Google Drive via `drive.file` scope).
- **Is data encrypted in transit?** Yes (HTTPS/TLS via Firebase & Google APIs).
- **Can users request data deletion?** Yes (users can clear local data via uninstall/app storage, disable cloud backup, and request cloud data deletion).
- **Ads / Third-party ad SDKs:** None.

### Health Apps Declaration
- Select **Mental and behavioral health** / **Health & wellness tracking** as applicable, and clarify that Sonder is a **personal wellness and self-reflection journal** (non-diagnostic; not a medical device).

### Privacy Policy URL
- Host `play_store_assets/privacy_policy.md` (as a webpage, GitHub Pages site, or Google Site) and paste that public URL into Play Console under **App content → Privacy policy**.
