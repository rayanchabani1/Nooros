# NoorOS PS4 Companion Payload (تجريبي وآمن)

إضافة/Payload تجريبية خفيفة جداً لـ **PS4 Slim (GoldHEN)** تعمل بجانب تطبيق **NoorOS** من دون أي مخاطر على الكونسول:
- لا تحتوي على أي **kernel patches**.
- لا تحتوي على أي أرقام **offsets** غير موثّقة أو مخترعة.
- تفتح فقط منفذ فحص حالة قراءة فقط (`TCP 9095`) يُرجع استجابة JSON بسيطة (`{"status":"ok"}`) ثم تتوقف تلقائياً بعد 16 فحصاً.

> **تنبيه الصدق التقني:**
> ملف `Makefile` و`build.yml` يبنيان حالياً نسخة فحص أولي (`smoke-test-host`) للتحقق من صحة الكود وتحويل `.elf -> .bin` وتغليف الـ Artifact عند عدم وجود SDK مثبّت. **لا ترسل نسخة `smoke-test-host` إلى PS4 فعلياً** قبل ربط `ps4-payload-dev/sdk` أو `OpenOrbis/OpenOrbis-PS4-Toolchain` في الأماكن المعلّمة داخل `Makefile` و`.github/workflows/build.yml`.

---

## بنية المستودع

```text
.
├── src/
│   └── main.c
├── Makefile
├── .github/
│   └── workflows/
│       └── build.yml
└── README.md
```

---

## 1. الرفع من الجوال إلى فرع تجريبي (`test-payload`)

### الطريقة الأولى: عبر GitHub Web (الأسهل)
1. افتح مستودعك داخل حساب **`rayanchabani1`** في المتصفح (أو أنشئ مستودعاً منفصلاً مثل `nooros-ps4-companion`).
2. اضغط على اسم الفرع (`main`) واكتب **`test-payload`** ثم اضغط **Create branch: test-payload from main** لإبقاء الفرع الرئيسي آمناً.
3. داخل الفرع `test-payload`، اضغط **Add file → Create new file** وأنشئ الملفات الأربعة بالمسارات الدقيقة:
   - `src/main.c`
   - `Makefile`
   - `.github/workflows/build.yml`
   - `README.md`
4. اضغط **Commit changes** لكل ملف على الفرع `test-payload`.

### الطريقة الثانية: عبر تطبيق Acode / Termux (أوامر Git مختصرة)
```bash
git clone https://github.com/rayanchabani1/<repo-name>.git
cd <repo-name>
git checkout -b test-payload
# ضع ملفات الحزمة هنا ثم:
git add src/main.c Makefile .github/workflows/build.yml README.md
git commit -m "Add safe experimental PS4 companion payload"
git push -u origin test-payload
```

---

## 2. التحقق من نجاح البناء والـ Artifact

1. افتح تبويب **Actions** في GitHub واختر **Build PS4 Companion Payload**.
2. يعمل السير تلقائياً عند الدفع على `main` أو `test-payload` (أو يدوياً عبر **Run workflow**).
3. تأكد أن خطوة **Verify .bin exists and is non-empty** انتهت بعلامة خضراء وأن حجم `build/nooros_companion.bin` أكبر من `0` بايت (سيفشل البناء تلقائياً إن كان فارغاً).
4. من أسفل صفحة التشغيل، حمّل الـ Artifact المسمّى **`ps4-payload-bin`**.

---

## 3. الإرسال إلى المنفذ `9090` من تطبيق NoorOS

1. فك الضغط عن `ps4-payload-bin` واحفظ ملف **`nooros_companion.bin`** في هاتفك.
2. فعّل **PayLoader / BinLoader Server** من إعدادات GoldHEN على PS4 Slim (`9090`).
3. افتح **NoorOS** → ادخل إلى **`/ps4`** → تبويب **PKG وPayload**.
4. في قسم **إرسال Payload** اختر ملف `.bin` واضغط **إرسال** إلى المنفذ **`9090`**.
5. *(بعد الربط بـ SDK فعلي)* يمكنك فحص الحالة على المنفذ `9095` من أي عميل TCP على نفس الشبكة المحلية.

> **تحذير مهم:** لا تُرسل أبداً طلبات أو ملفات **JSON الخاصة بـ Remote PKG Installer** إلى المنفذ **`9090`**؛ هذا المنفذ مخصّص حصراً لملفات البايلود الخام (`.bin` / `.elf`) وإرسال JSON إليه يؤدي إلى `Warning: Invalid payload format` داخل GoldHEN (تطبيق NoorOS يحظر ذلك تلقائياً في الإصدار `0.1.0+`).
