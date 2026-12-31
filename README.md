# EarnView AI

An Instagram Reels-style vertical short-video earning Android app built with **Kotlin, Jetpack Compose, Material 3, Firebase Auth (Google Sign-In), and Cloud Firestore**.

## Features
- **Google Sign-In & Profiles**: Secure authentication via Jetpack Credential Manager (`GetSignInWithGoogleOption`), editable profile, and safe logout.
- **Vertical Reels Feed**: Smooth `VerticalPager` with animated ambient motion, tap play/pause, double-tap heart burst, like/share/follow, category filters, and an anti-skip watch completion timer (`+₹10` claim upon 95%+ active duration).
- **Refer & Earn**: Unique shareable referral code (`₹50` per verified referral), one-time friend code submission, and self-referral protection.
- **Rewards Hub & Funded Pool**: Daily video earning cap and live funding pool transparency (never promises unlimited earnings).
- **Wallet & Demo Withdrawals**: Available balance, pending review rewards, total earnings, referral bonus, immutable transaction history, and payout requests (UPI, Bank Transfer, PhonePe, Paytm) with a **clear 10% withdrawal fee preview before confirmation**.
- **Masked KYC Verification**: Uses the zero-permission Android Photo Picker (`PickVisualMedia`) and stores only masked last-4 ID characters.
- **Protected Admin Command Center**: Upload live Reels, configure reward rates/daily caps/pool funds, verify or flag watch claims (with duplicate device fingerprint checks), review referrals, approve/reject KYC, simulate demo withdrawals, and block/unblock users.
- **Adaptive 6-Tab Navigation**: Bottom bar on phones (`Home`, `Videos`, `Rewards`, `Refer`, `Wallet`, `Profile`) and `NavigationRail` on wide screens/tablets.

## Database Structure (`firebase-blueprint.json` & `firestore.rules`)
- `/appConfig/rewards` — Reward rates, daily caps, withdrawal fee %, funding pool, demo mode flag.
- `/users/{userId}` — Profile and strictly locked wallet balance fields (admin/server-only writes).
- `/videos/{videoId}` & `/videos/{videoId}/likes/{userId}` — Vertical Reels catalog and likes.
- `/follows/{followerId_creatorHandle}` — Creator follow relationships.
- `/watchClaims/{userId_videoId}` — Deterministic ID prevents duplicate reward claims.
- `/referrals/{referredUserId}` — Deterministic ID guarantees 1 referral bonus per account.
- `/kycSubmissions/{userId}` — Masked KYC records (last 4 digits only).
- `/withdrawals/{withdrawalId}` — Payout requests enforcing exact 10% fee math and `SIMULATED_DEMO` labeling.
- `/transactions/{txId}` — Immutable financial ledger (admin-created only; never editable/deletable).
- `/notifications/{notificationId}` — User alert inbox.
- `/supportTickets/{ticketId}` — Customer support inquiries.

## Demo Mode & Real Payment Integration
All payouts currently run strictly in **`SIMULATED_DEMO`** mode — **no real money is transferred** and no payment provider confirmation is claimed. Before enabling real payouts:
1. Complete business registration, GST/KYC compliance, and tax (TDS) setup.
2. Partner with an approved Indian payout provider (e.g., RazorpayX, Cashfree Payouts).
3. Store API secrets only in server-side Cloud Functions / Secrets Manager (never in Android source code).
4. Execute transfers strictly from a verified server webhook/Cloud Function and update Firestore transaction status only after provider confirmation.

## Building & Testing from a Mobile Phone (Google AI Studio)
1. Open this **EarnView AI** project in Google AI Studio from your mobile browser.
2. Wait for the streaming Android emulator preview to finish compiling and launch.
3. Tap **Continue with Google** using your verified Google account.
4. To unlock the **Admin Command Center**, sign in with the configured admin email (`Profile → Admin Command Center`). Live showcase Reels and the default funded pool (`₹25,000`) automatically seed on first admin login.
5. Watch any live Reel to 100%, submit a claim, then verify it from the Admin panel to see real-time wallet balance and transaction ledger updates.
6. To install on your device, export the APK/AAB from AI Studio's settings menu or push to GitHub.

## Local Security Rules Test
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
