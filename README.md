# ART CLUB (نادي الفن) — Android Mobile App

تطبيق إدارة ومجتمع **ART CLUB (نادي الفن)** لهواتف أندرويد (Kotlin + Jetpack Compose + Material 3 + Firebase Auth & Cloud Firestore).

## تثبيت التطبيق على الهاتف (APK) عبر GitHub Actions

1. تأكد من وجود ملف `app/google-services.json` أو إضافة سر **`GOOGLE_SERVICES_JSON`** في **Settings → Secrets and variables → Actions** بمحتوى `app/google-services.json`.
2. افتح تبويب **Actions** في مستودع GitHub.
3. اختر سير العمل **Build ART CLUB APK** (أو اضغط **Run workflow** لتشغيله يدوياً).
4. بعد اكتمال البناء، انزل إلى قسم **Artifacts** وحمّل ملف **`ART-CLUB-APK`**.
5. فك الضغط عن الملف ثم ثبّت **`ART-CLUB.apk`** على هاتفك الأندرويد.

## البناء المحلي (Android Studio / Gradle)

```bash
base64 -d debug.keystore.base64 > debug.keystore
./gradlew --no-daemon :app:assembleDebug
```

سيتم إنشاء ملف التثبيت في المسار:
`app/build/outputs/apk/debug/app-debug.apk`
