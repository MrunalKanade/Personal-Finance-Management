# WealthVault Web

React + TypeScript + Vite + Tailwind CSS + Recharts + Firebase Web version of **WealthVault**.

It connects to the **exact same Firebase project and Cloud Firestore database** (`ai-studio-android-wealthva-5c0bb891-54dd-4a9d-917b-e64496a931ba`) as your WealthVault Android app so records stay synced in real time across laptop and mobile.

## Run Locally

```bash
cd web
cp .env.example .env.local   # optionally fill VITE_FIREBASE_APP_ID
npm install
npm run dev
```

Open `http://localhost:5173`.

## Production Build

```bash
cd web
npm run build
```

Deploy the generated `web/dist/` folder to Firebase Hosting, Vercel, or Netlify.

## One-Time Firebase Console Setup

In **Firebase Console → Project `gen-lang-client-0109010447` → Authentication → Settings → Authorized domains**, add `localhost` (for local dev) and your deployed web domain so Google Sign-In works seamlessly.

## Security Notes

- Access is gated behind **Google Sign-In** and owner-isolated `/users/{uid}/...` Cloud Firestore rules (`../firestore.rules`).
- **Two-Factor Authentication (TOTP)** is implemented using Web Crypto RFC 6238 (`HmacSHA1`, 6-digit, 30s period, ±1 window, replay protection, exponential lockout, 8 single-use SHA-256 recovery codes). Secrets stay local in the browser and are never written to Firestore or JSON exports. If you enrolled 2FA on Android, unlock this browser with a single-use recovery code.
- Document files and local profile photos stay on your device; metadata syncs via Firestore.
