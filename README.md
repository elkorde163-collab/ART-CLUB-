# ART CLUB — Android Mobile App

تطبيق إدارة ومجتمع **ART CLUB** لهواتف أندرويد (Kotlin + Jetpack Compose + Firebase Auth & Firestore).

## تثبيت التطبيق على الهاتف (APK) عبر GitHub

1. تأكد من إضافة سر **`GOOGLE_SERVICES_JSON`** في **Settings → Secrets and variables → Actions** بمحتوى ملف `app/google-services.json` ليعمل Firebase وتسجيل الدخول على الهاتف.
2. افتح تبويب **Actions** في مستودع GitHub.
3. اختر سير العمل **Build ART CLUB APK** (أو اضغط **Run workflow** لتشغيله يدوياً).
4. بعد اكتمال البناء، انزل إلى قسم **Artifacts** وحمّل ملف **`art-club-android-apk`**.
5. فك الضغط عن الملف ثم ثبّت **`ART-CLUB.apk`** على هاتفك الأندرويد.

## البناء المحلي (Android Studio / Gradle)

```bash
base64 -d debug.keystore.base64 > debug.keystore
./gradlew :app:assembleDebug
```

سيتم إنشاء ملف التثبيت في المسار:
`app/build/outputs/apk/debug/app-debug.apk`
