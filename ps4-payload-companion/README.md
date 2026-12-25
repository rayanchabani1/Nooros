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

## 2. التحقق السريع بعد البناء في GitHub Actions (v0.1.3)

1. افتح تبويب **Actions** في GitHub واختر **Build PS4 Companion Payload (v0.1.3)**.
2. يعمل السير تلقائياً عند الدفع على `main` أو `test-payload` (أو يدوياً عبر **Run workflow** مع خيار `sdk_mode`).
3. راجع جدول الملخص (**Job Summary**) وتأكد من:
   - ظهور **SDK Mode** (`PS4_PAYLOAD_SDK` أو `OO_PS4_TOOLCHAIN` أو `smoke-test`).
   - نجاح فحص **`readelf -h`** ووجود `readelf_summary.txt` داخل الحزمة.
   - أن حجم `build/nooros_companion.bin` أكبر من `0` بايت (يفشل البناء تلقائياً إن كان فارغاً).
   - حفظ بصمة **`BIN SHA-256`** من `nooros_companion.bin.sha256` لمطابقتها قبل الإرسال.
4. من أسفل صفحة التشغيل، حمّل الـ Artifact المسمّى **`ps4-payload-bin`**.

---

## 3. الإرسال إلى `9090` أو `9021` من تطبيق NoorOS 0.1.3

1. فك الضغط عن `ps4-payload-bin` واحفظ ملف **`nooros_companion.bin`** في هاتفك.
2. فعّل **PayLoader / BinLoader (`9090`)** في GoldHEN أو **`elfldr` (`9021/9020`)** في المكدّس المفتوح.
3. افتح **NoorOS** → **`/noorhub`** أو **`/ps4`** → تبويب **PKG وPayload**.
4. اختر ملف `.bin` واضغط **إرسال** إلى المنفذ المناسب، ثم استخدم **مراقب 9095 الحي** داخل `/noorhub` بعد تشغيل نسخة مبنية بـ SDK فعلي.

> **تحذير أمان ثلاثي:** لا تُرسل أبداً ملفات أو طلبات **JSON الخاصة بـ Remote PKG Installer** إلى المنافذ **`9090` أو `9020` أو `9021`**؛ هذا يؤدي إلى `Warning: Invalid payload format`، وتطبيق NoorOS يحظر ذلك تلقائياً. كما لا يغيّر هذا المشروع إعدادات Sony الأصلية (`SceShellUI`) ولا يحتوي على أي offsets وهمية.
