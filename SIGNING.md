# Android APK Signing Guide (`caaplin/notify_app`)

This project is pre-configured so GitHub Actions builds and signs `notifi-release.apk` automatically using a **standard developer signature** out of the box, while letting you switch to **your own private release signature** at any time without editing code or causing merge conflicts.

---

## 1. How Signing Works Currently (No Conflicts)

In `app/build.gradle`:
- When `ANDROID_KEYSTORE_PATH` is **not** set, `buildTypes.release` falls back to Android's standard developer debug signing config (`signingConfigs.debug`).
- When you add your own keystore via GitHub Actions Secrets, `.github/workflows/build-and-deploy.yml` decodes it to a temporary runner file (`/tmp/release.keystore`) and sets `ANDROID_KEYSTORE_PATH`. `app/build.gradle` automatically switches to `signingConfigs.releaseCustom` with **zero changes to tracked git files**.

---

## 2. Create Your Own Release Keystore

Run this once on your machine (requires Java `keytool`):

```bash
keytool -genkeypair -v \
  -keystore notifi-release.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias notifi
```

Keep `notifi-release.jks` and the passwords backed up safely offline. **Never commit `.jks` or `.keystore` files to git** (`.gitignore` already ignores them).

---

## 3. Encode the Keystore as Base64

- **Linux:**
  ```bash
  base64 -w 0 notifi-release.jks
  ```
- **macOS:**
  ```bash
  base64 -i notifi-release.jks | tr -d '\n'
  ```
- **Windows PowerShell:**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("notifi-release.jks"))
  ```

---

## 4. Add GitHub Actions Secrets

In your GitHub repository (`https://github.com/caaplin/notify_app`):

1. Go to **Settings → Secrets and variables → Actions**.
2. Click **New repository secret** and add these **4 exact secrets**:

| Secret Name | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 output from Step 3 |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password you entered in Step 2 |
| `ANDROID_KEY_ALIAS` | `notifi` (or the `-alias` you used) |
| `ANDROID_KEY_PASSWORD` | Key password (usually same as keystore password) |

3. Trigger a new build: go to **Actions → Build, Release & Deploy Pages → Run workflow** (or push a new commit/tag).

---

## 5. Avoiding Signature Conflicts on Android Devices

Android enforces strict signing consistency per `applicationId` (`com.notifi.app`):

- **Switching from the standard developer signature to your own signature:**
  1. On your Android device, **uninstall** the existing Notifi app signed with the standard developer key first.
  2. Install the newly built APK signed with your own keystore.
  *(If you do not uninstall first, Android rejects the update with "App not installed as package appears to be invalid" because the certificates differ.)*
- **Future updates once using your own signature:**
  - As long as you keep the same 4 secrets in GitHub, every new release APK will upgrade in-place cleanly while keeping all your saved tasks and `notify_every` settings.
- **Do not mix local debug builds and CI release builds** on the same phone unless you uninstall in between (or only install CI release APKs from GitHub Pages/Releases).
