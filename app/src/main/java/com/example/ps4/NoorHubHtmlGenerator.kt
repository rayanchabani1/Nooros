package com.example.ps4

import org.json.JSONObject

/**
 * Generates a self-contained, offline, PlayStation-Settings-styled HTML menu
 * (index.html) and password-free config.json for safe temporary deployment
 * ONLY inside /data/noorhub/ via FTP (zero /system or SceShellUI modifications).
 */
object NoorHubHtmlGenerator {

    private fun esc(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    fun buildConfigJson(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        duration: NoorHubSessionDuration,
        startedAtMs: Long
    ): String = JSONObject()
        .put("schema", "noorhub.session.v1")
        .put("mode", "temporary-safe-data-dir")
        .put("deviceName", profile.name)
        .put("model", meta.model.arabicLabel)
        .put("hostIp", profile.hostIp)
        .put("stack", meta.preferredStack.id)
        .put("ports", JSONObject()
            .put("ftp", profile.ftpPort)
            .put("rpi", profile.pkgApiPort)
            .put("binLoader", profile.binLoaderPort)
            .put("elfldr", meta.elfldrPort)
            .put("webSrv", meta.webUiPort)
            .put("companion", meta.companionPort)
        )
        .put("sessionDuration", duration.id)
        .put("startedAtMs", startedAtMs)
        .put("passwordsStored", false)
        .toString(2)

    fun buildSettingsStyledHtml(
        profile: Ps4DeviceProfile,
        meta: NoorHubDeviceMeta,
        report: NoorHubCapabilityReport?,
        duration: NoorHubSessionDuration
    ): String {
        val ip = esc(profile.hostIp)
        val name = esc(profile.name)
        val model = esc(meta.model.arabicLabel)
        val fw = esc(meta.firmwareNote.ifBlank { "غير محدد" })
        val stack = esc(meta.preferredStack.arabicLabel)
        val dur = esc(duration.arabicLabel)

        fun row(title: String, detail: String, status: String, ok: Boolean): String {
            val badgeCls = if (ok) "ok" else "off"
            return """
              <div class="row">
                <div class="meta">
                  <div class="t">${esc(title)}</div>
                  <div class="d" dir="ltr">${esc(detail)}</div>
                </div>
                <div class="badge $badgeCls">${esc(status)}</div>
              </div>
            """.trimIndent()
        }

        val ftpOk = report?.ftpOpen == true
        val binOk = report?.binLoaderOpen == true
        val elfOk = report?.elfldrOpen == true
        val rpiOk = report?.rpiOpen == true
        val webOk = report?.webSrvOpen == true
        val cmpOk = report?.companionOpen == true

        return """<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>NoorHub — قائمة الجلسة المؤقتة</title>
<style>
  body{margin:0;background:#000;color:#eef3ff;font-family:system-ui,-apple-system,Segoe UI,sans-serif;padding:24px;}
  .wrap{max-width:760px;margin:0 auto;}
  .hdr{display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #1e3254;padding-bottom:14px;margin-bottom:18px;}
  .brand{font-size:26px;font-weight:700;letter-spacing:.5px;color:#7cb8ff;}
  .sub{font-size:13px;color:#9eb5d9;margin-top:4px;}
  .pill{font-size:12px;padding:6px 12px;border-radius:999px;background:#0b1a30;border:1px solid #2b5187;color:#7cb8ff;}
  .panel{background:#090d16;border:1px solid #1b2a46;border-radius:14px;overflow:hidden;margin-bottom:16px;}
  .panel-title{padding:12px 16px;background:#0e1729;font-size:14px;font-weight:700;color:#c9dcff;border-bottom:1px solid #1b2a46;}
  .row{display:flex;align-items:center;justify-content:space-between;padding:14px 16px;border-bottom:1px solid #121d33;}
  .row:last-child{border-bottom:none;}
  .t{font-size:15px;font-weight:600;}
  .d{font-size:12px;color:#8fa6c9;font-family:monospace;margin-top:3px;}
  .badge{font-size:11px;padding:5px 10px;border-radius:8px;font-weight:700;}
  .ok{background:#0f2f24;color:#4be3a8;border:1px solid #1f7a59;}
  .off{background:#291a1d;color:#f38ba0;border:1px solid #6b2e3a;}
  .note{font-size:12px;color:#a8b8d0;line-height:1.6;padding:14px 16px;background:#0a0f1a;border:1px dashed #294574;border-radius:12px;}
  a.btn{display:inline-block;margin-top:10px;padding:9px 14px;border-radius:10px;background:#1d4ed8;color:#fff;text-decoration:none;font-size:13px;font-weight:600;}
</style>
</head>
<body>
  <div class="wrap">
    <div class="hdr">
      <div>
        <div class="brand">★ NoorHub Settings Menu</div>
        <div class="sub">$name · $model · FW: $fw · الوضع: $stack</div>
      </div>
      <div class="pill">جلسة مؤقتة آمنة · $dur</div>
    </div>

    <div class="panel">
      <div class="panel-title">الخدمات والمنافذ الحية (<span dir="ltr">$ip</span>)</div>
      ${row("خادم FTP / ftpsrv", "$ip:${profile.ftpPort} (/data/pkg)", if (ftpOk) "ONLINE" else "CHECK", ftpOk)}
      ${row("Remote PKG Installer", "$ip:${profile.pkgApiPort}/api/install", if (rpiOk) "ONLINE" else "CLOSED", rpiOk)}
      ${row("GoldHEN BinLoader (.bin/.elf)", "$ip:${profile.binLoaderPort}", if (binOk) "ONLINE" else "CLOSED", binOk)}
      ${row("Open-Source elfldr (.elf/.bin)", "$ip:${meta.elfldrPort}", if (elfOk) "ONLINE" else "CLOSED", elfOk)}
      ${row("Open-Source websrv", "http://$ip:${meta.webUiPort}", if (webOk) "ONLINE" else "CLOSED", webOk)}
      ${row("NoorOS Companion Status", "$ip:${meta.companionPort}", if (cmpOk) "ONLINE" else "CLOSED", cmpOk)}
    </div>

    <div class="panel">
      <div class="panel-title">ملاحظة الأمان والخصوصية</div>
      <div class="note">
        هذه القائمة تعمل كـ <strong>جلسة مؤقتة آمنة</strong> داخل مجلد المستخدم <span dir="ltr">/data/noorhub/</span> فقط
        دون أي تعديل على ملفات <span dir="ltr">/system</span> أو <span dir="ltr">SceShellUI</span> أو إعدادات Sony الأصلية،
        ولا تحتوي على أي كلمات سر أو مفاتيح. يمكنك حذفها فوراً من تطبيق NoorOS (زر «إنهاء الجلسة وتنظيف»).
        <br/>
        <a class="btn" href="http://$ip:${meta.webUiPort}">فتح websrv (:${meta.webUiPort})</a>
      </div>
    </div>
  </div>
</body>
</html>
""".trimIndent()
    }
}
