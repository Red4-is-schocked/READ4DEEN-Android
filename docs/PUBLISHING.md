# Publishing Read4Deen on Google Play

## 1. Change the app id (once, before the first upload)
`app/build.gradle.kts` -> `applicationId = "com.read4deen.app"`.
Pick your own (for example `com.yourname.read4deen`). Play rejects `com.example.*`, and the id can never change after the first upload.
If you change it, also change `namespace` in the same file only if you want them equal (not required).

## 2. Get the files built by GitHub
1. Create a GitHub repo, upload this whole folder (the contents of the zip), commit to `main`.
2. Open the **Actions** tab. The "Build Android" workflow runs by itself.
3. When it is green, open the run and download **Read4Deen-debug-apk**. Unzip it, send the `.apk` to your phone and install it to test.
4. If the build is red, copy the red lines and send them to me. (This project was written without an Android compiler, so a first-build fix is possible.)

## 3. Create your upload key (once)
On any computer with Java:
```
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
Keep `upload.jks` and the passwords safe (back them up). Never commit them.

Turn the file into text: `base64 -w0 upload.jks` (Mac: `base64 -i upload.jks`).
In GitHub: **Settings -> Secrets and variables -> Actions -> New repository secret**, add:
- `ANDROID_KEYSTORE_BASE64` (the text above)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS` (`upload` if you used the command above)
- `ANDROID_KEY_PASSWORD`

Run the workflow again (Actions -> Build Android -> Run workflow). It now also produces **Read4Deen-release** with `app-release.aab`.

## 4. Play Console
1. Create a developer account (one-time fee, identity check).
2. Create app -> upload the `.aab` to a **Testing** track first. New personal accounts must run a closed test with at least 12 testers for 14 days before they can apply for production (check the current rule in Play Console).
3. Turn on **Play App Signing** (default). Your `upload.jks` is only the upload key.
4. Fill the store listing from `store-assets/listing.md` and upload `play-store-icon-512.png`, `feature-graphic-1024x500.png` and at least 2 phone screenshots (take them from your phone).
5. Privacy policy: host `docs/PRIVACY_POLICY.md` as a web page (GitHub Pages works) and paste the URL.
6. Data safety form: see the table in `store-assets/listing.md`.
7. Content rating questionnaire, target audience (13+ or all ages), ads: none.

## 5. Next releases
Raise `versionCode` (1, 2, 3...) in `app/build.gradle.kts` every upload.
