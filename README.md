# Mions Entraide

Application Android native (Kotlin & Jetpack Compose) de réseau social local, d'entraide et de services entre voisins à **Mions (69780)** et communes voisines.

## كيفية تحميل وتثبيت التطبيق (APK) على هاتفك عبر GitHub

1. ادفع المشروع إلى مستودع GitHub (يُنصح بجعله **Private / خاص** لحماية إعدادات المشروع).
2. بعد الدفع، افتح تبويب **Actions** في صفحة المستودع على GitHub.
3. اختر أحدث عملية تشغيل باسم **Build Android APK** وانتظر اكتمالها.
4. من قسم **Artifacts** في الأسفل، حمّل الملف **`Mions-Entraide-debug-apk`**.
5. فك الضغط على هاتفك الأندرويد، ثم افتح ملف `app-debug.apk` وقم بتثبيته (قد يطلب الهاتف السماح بالتثبيت من هذا المصدر).

> **ملاحظة:** في حال عدم ظهور البناء تلقائياً، يمكنك تشغيله يدوياً من تبويب **Actions → Build Android APK → Run workflow**.

## المتطلبات عند البناء محلياً

- **Android Studio** (إصدار حديث يدعم AGP 9.x)
- **JDK 17**
- ملف `app/google-services.json` لربط Firebase Firestore وتسجيل الدخول بحساب Google.
- **لا تحذف** ملف `debug.keystore.base64` إذا أردت الحفاظ على بصمة SHA-1 المطابقة لتسجيل الدخول بـ Google.

## الأمان

- لا ترفع ملفات `.env` أو مفاتيح التوقيع الخاصة (`*.jks`) إلى مستودع عام؛ تمت إضافتها مسبقاً إلى `.gitignore`.
- لتعديل صلاحيات البيانات السحابية، راجع `firestore.rules`.
