# NoorHub Web (`v0.1.4`) — واجهة PlayStation XMB OLED

موقع ويب ثابت وخفيف جداً (**HTML/CSS/JS نقي بدون أي مكتبات أو طلبات خارجية**) مصمّم للعمل من:
1. **GitHub Pages** (عبر ملف الجذر `.github/workflows/pages.yml` تحت حساب `rayanchabani1`).
2. **هاتف Android مباشرةً من داخل تطبيق NoorOS (`0.1.4`)** عبر `WebView` مدمج وخادم **Wi-Fi محلي** مع رمز **QR** لفتحه في متصفح PS4.

## هيكلة المجلدات

```text
noorhub-web/
├── .github/workflows/deploy.yml   # للنشر إذا رُفع مجلد noorhub-web كمستودع مستقل
├── .gitignore
├── .nojekyll                      # لمنع Jekyll من تجاهل الملفات
├── README.md
├── index.html
├── styles.css
├── sha256.js
├── qr.js
└── app.js
```

## إصلاح مشكلة `deploy.yml` أو خطأ `404` على GitHub Pages

1. إذا رفعت **مستودع التطبيق كاملاً** على GitHub:
   - تم الآن وضع ملف النشر في الجذر: `.github/workflows/pages.yml` (لأن GitHub Actions يقرأ فقط المجلد `.github/workflows/` في جذر المستودع).
2. اذهب إلى إعدادات المستودع في GitHub:
   - **Settings → Pages → Build and deployment → Source: `GitHub Actions`**.
3. افتح تبويب **Actions** وشغّل **`Deploy NoorHub Web (GitHub Pages)`** يدوياً عبر **Run workflow** (أو ادفع أي تعديل داخل `noorhub-web/` على فرع `main` أو `master`).
4. بعد نجاح التشغيل سيظهر رابط الموقع المباشر في صفحة الإجراء:
   - مثال: `https://rayanchabani1.github.io/<repo-name>/`

> ملاحظة: إذا كان اسم المستودع `noorhub-web` فقط ورفعت محتويات المجلد مباشرةً إلى الجذر، فاستخدم `deploy.yml` الموجود داخل `noorhub-web/.github/workflows/`.
