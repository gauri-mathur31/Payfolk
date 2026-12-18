# My Team — Android Attendance, Salary & Payout App

A mobile app for small-business owners to manage daily team attendance, per-day monthly salary calculations, PhonePe UPI payouts, scannable UPI QR codes, WhatsApp receipts, and 3-tab `.xlsx` Excel payroll reports.

---

## Download & Install on Android (from GitHub)

Every push to `main` / `master` automatically builds **`MyTeam.apk`** via GitHub Actions and publishes it to **Releases**.

1. Open the **[Releases](../../releases/latest)** tab on this GitHub repository (or tap **Releases** in the right sidebar).
2. Under **Assets**, tap **`MyTeam.apk`** to download it to your Android phone.
3. Open the downloaded **`MyTeam.apk`** file from your browser or **Files / Downloads** app.
4. If Android asks, tap **Settings** and turn on **Allow from this source** once, then tap **Install**.

*(You can also run the build manually anytime from the **Actions** tab → **Build and Release Android APK** → **Run workflow**.)*

---

## Host the Download Page on Netlify

This repository includes a ready-to-deploy mobile download page in `netlify-site/` and `netlify.toml`.

### Option A: Connect GitHub to Netlify (No extra setup)
1. Sign in to [Netlify](https://app.netlify.com/) and click **Add new site → Import an existing project**.
2. Choose **GitHub** and select this repository.
3. Leave the build settings as detected (`netlify.toml` automatically sets `command = "sh build-netlify.sh"` and `publish = "netlify-site"`), then click **Deploy site**.
4. Share your Netlify link (`https://your-site.netlify.app`) with anyone so they can tap **Download My Team (.apk)** straight from their phone.

### Option B: Auto-push `MyTeam.apk` directly onto Netlify after every build
To host `MyTeam.apk` directly on Netlify's CDN every time GitHub Actions builds a new APK:
1. Create a site on Netlify and copy its **Site ID** (from *Site configuration → General*) and a **Personal access token** (from *User settings → Applications*).
2. In this GitHub repository, go to **Settings → Secrets and variables → Actions** and add:
   - `NETLIFY_SITE_ID`
   - `NETLIFY_AUTH_TOKEN`
3. Run the **Build and Release Android APK** workflow (or push a commit). Your Netlify site will immediately serve `https://your-site.netlify.app/MyTeam.apk`.
