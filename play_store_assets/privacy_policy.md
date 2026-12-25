# Privacy Policy for Sonder

**Effective Date:** December 12, 2026

Sonder ("we", "our", or "the App") is designed as a private, offline-first emotional wellness and mood journaling application. This Privacy Policy explains how your information is handled when you use Sonder.

---

## 1. Local-First Data Storage (Default Behavior)

By default, **all data you create in Sonder stays exclusively on your device** in a local SQLite database and encrypted local preferences. This includes:
- Emotional temperature checks, mood ratings, feelings, contributing factors, and notes
- End-of-day check-ins and journal entries
- Bi-weekly PHQ-9 and GAD-7 self-reflection scores
- Custom feelings and contributing factors
- Theme preferences, reminder schedules, and your 4-digit passcode (stored locally as a salted SHA-256 hash—never in plain text)

You do **not** need an account to use Sonder.

---

## 2. Optional Cloud Features (Only When You Opt In)

Sonder offers optional integrations that require signing in with your Google Account or granting explicit consent:

### a. Optional Google Sign-In
If you choose to sign in with Google, Firebase Authentication receives your basic Google profile information (name, email address, and unique account identifier) solely to authenticate your optional cloud features.

### b. Hybrid AI Journaling & Trend Analysis
- **On-Device AI (Gemini Nano):** When available on supported Android devices, prompts are processed locally on your device via Android AICore without leaving your phone.
- **Gemini Online (Optional):** If you sign in with Google and use Gemini Online, the relevant day's check-in summary, journal prompt, or selected trend window is sent securely over HTTPS via Firebase AI Logic to generate your reflection or self-care response.

### c. Optional Private Cloud Backup
If you enable Private Cloud Backup in Settings while signed in, your mood check-ins, journal summaries, custom items, and PHQ-9/GAD-7 scores are stored in a private Firebase Firestore database scoped strictly to your authenticated user ID.

### d. Optional Google Drive Export
If you choose **Save to Google Drive**, Sonder requests the minimal `https://www.googleapis.com/auth/drive.file` scope. This allows the App to create and save only the wellness report files (PDF or Markdown) that you explicitly export to your `"Sonder Wellness Reports"` folder. Sonder cannot read, modify, or delete any other files in your Google Drive.

---

## 3. Permissions Used

- **Notifications (`POST_NOTIFICATIONS`):** Optional; requested only if you enable daily temperature check, evening reflection, or bi-weekly wellness reminders.
- **Internet (`INTERNET`):** Used only when you voluntarily use optional cloud features (Google Sign-In, Gemini Online, Cloud Backup, or Google Drive export).

Sonder does **not** request access to your contacts, location, microphone, camera, SMS, call logs, or broad device storage.

---

## 4. No Advertising or Data Selling

- Sonder contains **no advertisements** and includes **no third-party advertising SDKs**.
- We **never sell, rent, or trade** your emotional logs, journal entries, or personal data.

---

## 5. Data Retention & Deletion

- **Local Data:** You may delete individual check-ins inside the App or clear all local data at any time via Android Settings → Apps → Sonder → Clear storage, or by uninstalling the App.
- **Cloud Data:** You may sign out and disable Cloud Backup at any time in Settings. To request deletion of your optional Firebase cloud backup data, contact us at the email address below.
- **Google Drive Exports:** Exported PDF and Markdown files reside in your own Google Drive and can be deleted by you directly in Google Drive at any time.

---

## 6. Medical & Wellness Disclaimer

Sonder is a personal wellness and self-reflection journal. It is not a medical device and does not provide medical advice, diagnosis, or treatment. PHQ-9 and GAD-7 questionnaires are provided strictly for personal tracking and reflection.

---

## 7. Contact

If you have questions about this Privacy Policy or wish to request deletion of cloud backup data, please contact:
- **Email:** *[Replace with your support email address before publishing]*
