# Saniya Inter College — School Management Portal & Public Website (Android)

Official mobile-first Android application (Kotlin + Jetpack Compose + Cloud Firestore + Google Sign-In) for **Saniya Inter College (Classes 6 to 12)**.

## Architecture & Tech Stack
- **UI & Design System**: Jetpack Compose + Material 3, Inter bundled font, Navy (`#0F2557`), Royal Blue (`#2563EB`), Emerald (`#059669`), Gold (`#D97706`), Light & Dark Mode, and Hindi/English (`EN`/`हिं`) bilingual toggle persisted with Jetpack DataStore.
- **Database & Auth**: Cloud Firestore (provisioned named enterprise database) with Zero-Trust `firestore.rules` + Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`).
- **PDF & CSV Generation**: On-device `android.graphics.pdf.PdfDocument` generator for Fee Receipts, Report Cards, Student ID Cards, Bonafide / TC / Character Certificates, Salary Slips, and CSV/Excel student bulk import/export via `FileProvider`.
- **Payments & Notifications**: Razorpay Test Mode checkout (`BuildConfig.RAZORPAY_KEY_ID`) + provider-agnostic SMS/WhatsApp/Email dispatch layer and native WhatsApp deep-links.

## Environment Variables (AI Studio Secrets Panel)
Configure optional third-party keys in the **Secrets panel in AI Studio** (matching `.env.example`):
- `RAZORPAY_KEY_ID` — Razorpay Test/Live Key ID (defaults to `rzp_test_saniyaintercollege`)
- `SMS_PROVIDER_API_KEY` — Optional SMS gateway API key (MSG91 / Twilio)
- `WHATSAPP_API_TOKEN` — Optional WhatsApp Cloud API token
- `SMTP_WEBHOOK_URL` — Optional email webhook endpoint
- `GA_MEASUREMENT_ID` — Optional analytics ID

## Admin Quick Guide
1. **Sign In**: Tap **Admin** on the Public Website and complete Google Sign-In.
2. **Load / Remove Demo Data**: On the Admin Dashboard, tap **Load Demo Data** to populate 1 Admin, 5 Staff (varied permissions), 40 Students across Classes 6–12 (including parent mobile `9876543210` with 2 children: Aarav Verma 10-A & Ananya Verma 8-B), 3 months of attendance & fees, and 2 exams. Tap **Remove All Demo Data (1-Click)** before going live.
3. **Students & Class Captains**: Open **Students** to add/edit/delete students, assign the gold **Class Captain** badge, promote a class, bulk import/export CSV, or print ID cards & certificates.
4. **Staff & Permissions**: Open **Staff** to assign Classes 6–12, toggle the 6 module permissions (`Attendance`, `Notices`, `Students`, `Results`, `Fees`, `Full Class Data`), approve leave requests, and download salary slips.
5. **Fees & Dues**: Open **Fees** to edit class fee structures, record Cash/UPI/Bank/Online payments with concessions and fee slip photos, share PDF receipts, and send WhatsApp reminders.
6. **Website CMS, Admissions, Certificates & Audit Logs**: Open **More** to edit live public website leadership/events/gallery/toppers/downloads, broadcast notices, convert admission applications to students, build timetables, and inspect immutable audit logs.
