(function () {
  "use strict";

  var STORAGE_PROFILES = "noorhub_web_profiles_v1";
  var STORAGE_OLED = "noorhub_web_oled_saver";
  var STORAGE_THEME = "noorhub_web_theme_v1";
  var STORAGE_REPO_CFG = "noorhub_web_repo_cfg_v1";

  var THEMES = [
    { id: "oled_gold", name: "OLED ذهبي", sub: "أسود نقي بلمسة ذهبية", p: "#d4af6a", c: "#3f2f12", s: "#080704" },
    { id: "night_emerald", name: "زمردي ليلي", sub: "سكينة خضراء متوازنة", p: "#34d399", c: "#0c3b2a", s: "#050a08" },
    { id: "high_contrast_mono", name: "أحادي التباين", sub: "أقصى وضوح وأقل طاقة", p: "#e5e7eb", c: "#2b2b2b", s: "#080808" },
    { id: "midnight_sapphire", name: "ياقوتي ليلي", sub: "أزرق سماوي هادئ", p: "#60a5fa", c: "#112d54", s: "#06090f" },
    { id: "warm_amber", name: "عنبري دافئ", sub: "دفء مسائي مريح", p: "#f59e0b", c: "#432506", s: "#0a0703" },
    { id: "crimson_obsidian", name: "قرمزي سبجي", sub: "أحمر ياقوتي حاد", p: "#f87171", c: "#451212", s: "#0a0506" },
    { id: "royal_amethyst", name: "جمشت ملكي", sub: "بنفسجي زجاجي أنيق", p: "#a78bfa", c: "#2e1f5e", s: "#08060c" },
    { id: "arctic_cyan", name: "سماوي قطبي", sub: "إشراقة ثلجية نظيفة", p: "#22d3ee", c: "#0a3a44", s: "#040a0c" },
    { id: "sakura_night", name: "ساكورا الليل", sub: "وردي ليلي ناعم", p: "#f472b6", c: "#4c1432", s: "#0b0509" },
    { id: "desert_copper", name: "نحاسي صحراوي", sub: "توهج غروب نحاسي", p: "#fb923c", c: "#4b230b", s: "#0b0603" },
    { id: "cyber_lime", name: "ليموني رقمي", sub: "أخضر تيرمينال حاد", p: "#a3e635", c: "#284208", s: "#060a03" },
    { id: "deep_teal", name: "فيروزي عميق", sub: "هدوء بحري متوازن", p: "#2dd4bf", c: "#0b3c36", s: "#040a09" },
    { id: "cobalt_xmb", name: "كوبالت XMB", sub: "طابع PlayStation كلاسيكي", p: "#38bdf8", c: "#0c3450", s: "#05090e" },
    { id: "champagne_silk", name: "شامبانيا حريرية", sub: "رملي دافئ راقٍ", p: "#fde68a", c: "#423714", s: "#090805" },
    { id: "plum_velvet", name: "برقوقي مخملي", sub: "أرجواني عميق فاخر", p: "#e879f9", c: "#491257", s: "#0a050c" },
    { id: "slate_steel", name: "فولاذي أردوازي", sub: "رمادي معدني محترف", p: "#94a3b8", c: "#243041", s: "#06080b" },
    { id: "forest_moss", name: "طحلب الغابة", sub: "أخضر نباتي عميق", p: "#4ade80", c: "#0e3d20", s: "#040a06" },
    { id: "indigo_nebula", name: "نيلي سديمي", sub: "أزرق كوني مريح", p: "#818cf8", c: "#212966", s: "#06070d" },
    { id: "coral_horizon", name: "مرجاني الأفق", sub: "مرجاني دافئ مشرق", p: "#ff785a", c: "#4f1d10", s: "#0b0504" },
    { id: "mint_frosted", name: "نعناعي صقيعي", sub: "نعناعي بارد ومشرق", p: "#6ee7b7", c: "#113f2e", s: "#040a08" }
  ];

  var FW_MATRIX = [
    {
      fw: "5.05 / 6.72",
      tier: "ok",
      label: "مدعوم بأدوات معروفة",
      ports: "2121 / 9090 / 9020 / 9021 / 12800 / 8080",
      note: "إصدارات كلاسيكية مستقرة في طبقة أدوات الشبكة المفتوحة المصدر (FTP / Payload / websrv). لا يفعّل هذا الموقع أي شيء تلقائياً."
    },
    {
      fw: "7.55 / 9.00",
      tier: "ok",
      label: "مدعوم بأدوات معروفة",
      ports: "2121 / 9090 / 9021 / 12800 / 8080 / 9095",
      note: "توافق ممتاز مع أدوات ps4-payload-dev (ftpsrv / elfldr / websrv) ومع NoorOS Companion عند بنائه بـ SDK فعلي."
    },
    {
      fw: "10.00 – 11.00",
      tier: "ok",
      label: "مدعوم بأدوات معروفة",
      ports: "2121 / 9090 / 9021 / 12800 / 8080 / 9095",
      note: "الاعتماد على كشف المنافذ الفعلي لكل جهاز (Fat / Slim / Pro) مع حظر PKG JSON على 9090 / 9020 / 9021."
    },
    {
      fw: "11.02 – 12.02",
      tier: "warn",
      label: "دعم محدود / يختلف حسب البيئة",
      ports: "2121 / 9021 / 8080 (عند توفرها)",
      note: "تُستخدم أدوات التحكم عبر LAN فقط عند تشغيل خوادمك مسبقاً؛ لا يوجد تفعيل تلقائي من المتصفح."
    },
    {
      fw: "12.50 – 13.50",
      tier: "warn",
      label: "قيد المتابعة والتحقق",
      ports: "حسب ما يُفتح محلياً على جهازك",
      note: "تُصنّف حسب قدرات الشبكة المفتوحة فعلياً فقط دون أي ضمان أو وعود بتعديل النظام."
    },
    {
      fw: "14.00",
      tier: "danger",
      label: "غير مؤكدة / بانتظار أبحاث موثقة",
      ports: "لا تُفترض منافذ تلقائياً",
      note: "يُمنع أي ادعاء بتفعيل تلقائي أو كسر حماية من المتصفح. انتظر نتائج فحص ومراجعة مستقلة موثقة قبل تجربة أي payload."
    }
  ];

  var state = {
    os: "linux",
    qrMode: "websrv",
    lastHtml: "",
    lastCfg: "",
    lastHtmlSha: "",
    lastCfgSha: ""
  };

  function esc(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function sanitizeHost(v) {
    var s = String(v || "").trim().replace(/[^a-zA-Z0-9.\-:]/g, "");
    return s || "192.168.1.50";
  }

  function sanitizeFile(v) {
    var s = String(v || "").trim().replace(/[^a-zA-Z0-9._\-]/g, "");
    return s || "nooros_companion.bin";
  }

  function sanitizeRepo(v) {
    var s = String(v || "").trim().replace(/[^a-zA-Z0-9._\-]/g, "");
    return s || "ps4-payload-companion";
  }

  function toast(msg) {
    var el = document.getElementById("toast");
    if (!el) return;
    el.textContent = msg;
    el.classList.add("show");
    clearTimeout(toast._t);
    toast._t = setTimeout(function () { el.classList.remove("show"); }, 2400);
  }

  function copyText(text, label) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () {
        toast("تم نسخ " + (label || "النص"));
      }).catch(function () {
        fallbackCopy(text, label);
      });
    } else {
      fallbackCopy(text, label);
    }
  }

  function fallbackCopy(text, label) {
    var ta = document.createElement("textarea");
    ta.value = text;
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand("copy"); toast("تم نسخ " + (label || "النص")); }
    catch (e) { toast("تعذّر النسخ التلقائي — انسخ يدوياً"); }
    document.body.removeChild(ta);
  }

  function downloadFile(name, content, mime) {
    var blob = new Blob([content], { type: mime || "text/plain;charset=utf-8" });
    var url = URL.createObjectURL(blob);
    var a = document.createElement("a");
    a.href = url;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
  }

  // ── OLED Saver ──
  function initOledSaver() {
    var btn = document.getElementById("oledSaverBtn");
    var saved = localStorage.getItem(STORAGE_OLED) === "1";
    applyOled(saved);
    btn.addEventListener("click", function () {
      var next = !document.body.classList.contains("oled-saver");
      applyOled(next);
      localStorage.setItem(STORAGE_OLED, next ? "1" : "0");
    });
    function applyOled(on) {
      document.body.classList.toggle("oled-saver", on);
      btn.setAttribute("aria-pressed", on ? "true" : "false");
      btn.classList.toggle("active", on);
      btn.textContent = on ? "توفير OLED: مفعّل" : "توفير OLED: مطفأ";
    }
  }

  // ── Tabs ──
  function initTabs() {
    var tabs = document.querySelectorAll(".xmb-tab[data-tab]");
    var panels = document.querySelectorAll(".tab-panel");
    for (var i = 0; i < tabs.length; i++) {
      (function (tab) {
        tab.addEventListener("click", function () {
          var id = tab.getAttribute("data-tab");
          for (var j = 0; j < tabs.length; j++) {
            if (tabs[j] === tab) tabs[j].classList.add("active");
            else tabs[j].classList.remove("active");
          }
          for (var k = 0; k < panels.length; k++) {
            if (panels[k].id === "tab-" + id) panels[k].classList.add("active");
            else panels[k].classList.remove("active");
          }
        });
      })(tabs[i]);
    }
  }

  // ── Compatibility Matrix up to 14.00 ──
  function initCompat() {
    var select = document.getElementById("fwSelect");
    var tbody = document.getElementById("compatTableBody");
    var detail = document.getElementById("fwDetailBox");
    var badge = document.getElementById("selectedFwBadge");

    select.innerHTML = FW_MATRIX.map(function (item, idx) {
      return '<option value="' + idx + '"' + (idx === 2 ? " selected" : "") + ">FW " + esc(item.fw) + "</option>";
    }).join("");

    tbody.innerHTML = FW_MATRIX.map(function (item) {
      var chipCls = item.tier === "ok" ? "chip-ok" : (item.tier === "warn" ? "chip-warn" : "chip-danger");
      return "<tr>" +
        '<td class="ltr">' + esc(item.fw) + "</td>" +
        '<td><span class="chip ' + chipCls + '">' + esc(item.label) + "</span></td>" +
        '<td class="ltr">' + esc(item.ports) + "</td>" +
        "<td>" + esc(item.note) + "</td>" +
      "</tr>";
    }).join("");

    function renderSelected() {
      var item = FW_MATRIX[Number(select.value)] || FW_MATRIX[0];
      var chipCls = item.tier === "ok" ? "chip-ok" : (item.tier === "warn" ? "chip-warn" : "chip-danger");
      badge.className = "chip " + chipCls;
      badge.innerHTML = '<span class="ltr">FW ' + esc(item.fw) + "</span>";
      detail.textContent = "الحالة: " + item.label + "\nالمنافذ: " + item.ports + "\n\n" + item.note;
    }

    select.addEventListener("change", renderSelected);
    renderSelected();
  }

  // ── Triple Safety Checker + Readiness Calculator ──
  function initSafety() {
    var btn = document.getElementById("checkSafetyBtn");
    var portSel = document.getElementById("safetyPort");
    var typeSel = document.getElementById("safetyPayloadType");
    var out = document.getElementById("safetyResult");

    function evaluate() {
      var port = Number(portSel.value);
      var type = typeSel.value;
      var payloadPorts = [9090, 9020, 9021];

      if (payloadPorts.indexOf(port) >= 0 && type !== "bin_elf") {
        out.className = "result-box danger";
        out.textContent = "⛔ محظور بقفل الأمان الثلاثي: المنفذ " + port +
          " مخصّص حصراً لملفات Payload الخام (.bin / .elf). إرسال " +
          (type === "pkg_json" ? "PKG JSON" : type) + " يسبب Warning: Invalid payload format.";
      } else if (port === 12800 && type !== "pkg_json") {
        out.className = "result-box warn";
        out.textContent = "⚠ تنبيه: المنفذ 12800 مخصّص لطلبات Remote PKG API (JSON) فقط.";
      } else if (port === 9095 && type !== "status_read") {
        out.className = "result-box warn";
        out.textContent = "⚠ المنفذ 9095 مخصّص لقراءة حالة NoorOS Companion (JSON قراءة فقط).";
      } else if (port === 8080 && type !== "http_get") {
        out.className = "result-box warn";
        out.textContent = "⚠ المنفذ 8080 مخصّص لخادم الويب websrv وواجهة /noorhub/index.html.";
      } else if (port === 2121 && type === "pkg_json") {
        out.className = "result-box warn";
        out.textContent = "⚠ لا ترسل طلب JSON إلى FTP (2121) — ارفع ملف .pkg إلى /data/pkg أو استخدم 12800.";
      } else {
        out.className = "result-box ok";
        out.textContent = "✅ مطابق للأمان: المسار (" + port + ") مناسب تماماً لهذا النوع من البيانات.";
      }
    }

    btn.addEventListener("click", evaluate);
    evaluate();

    var checks = document.querySelectorAll('#readinessChecklist input[type="checkbox"]');
    var bar = document.getElementById("readinessBar");
    var scoreBadge = document.getElementById("readinessScoreBadge");
    var grade = document.getElementById("readinessGrade");

    function updateReadiness() {
      var total = 0;
      for (var i = 0; i < checks.length; i++) {
        if (checks[i].checked) total += Number(checks[i].getAttribute("data-pts") || 0);
      }
      total = Math.min(100, Math.max(0, total));
      bar.style.width = total + "%";
      scoreBadge.innerHTML = '<span class="ltr">' + total + " / 100</span>";
      grade.textContent = total >= 85 ? "التقييم: ممتاز • جاهز بالكامل" :
        total >= 60 ? "التقييم: جيد • جاهز للنقل" :
        total >= 30 ? "التقييم: جزئي • راجع المنافذ" : "التقييم: منخفض • فعّل الخدمات الأساسية";
    }

    for (var j = 0; j < checks.length; j++) {
      checks[j].addEventListener("change", updateReadiness);
    }
    updateReadiness();
  }

  // ── Linux & Windows PowerShell Command Generator ──
  function initCli() {
    var ipInput = document.getElementById("cliIp");
    var fileInput = document.getElementById("cliFile");
    var portInput = document.getElementById("cliPort");
    var list = document.getElementById("cliCommandsList");
    var osLinux = document.getElementById("osLinuxBtn");
    var osWin = document.getElementById("osWinBtn");

    function buildCommands() {
      var ip = sanitizeHost(ipInput.value);
      var file = sanitizeFile(fileInput.value);
      var port = Math.min(65535, Math.max(1024, Number(portInput.value) || 8080));

      if (state.os === "linux") {
        return [
          {
            title: "فحص منافذ TCP الأساسية (2121 / 9090 / 9020 / 9021 / 12800 / 8080 / 9095)",
            cmd: 'for p in 2121 9090 9020 9021 12800 8080 9095; do timeout 1 bash -c "</dev/tcp/' + ip + '/$p" 2>/dev/null && echo "OPEN :$p" || echo "CLOSED :$p"; done'
          },
          {
            title: "فحص بصمة SHA-256 وترويسة ELF (readelf -h)",
            cmd: "sha256sum " + file + "\nreadelf -h " + file.replace(/\.bin$/i, ".elf")
          },
          {
            title: "تشغيل خادم HTTP محلي بديل لخدمة index.html عند توقف websrv :8080",
            cmd: "python3 -m http.server " + port + " --bind 0.0.0.0"
          },
          {
            title: "قراءة حالة NoorOS Companion (9095) — قراءة فقط",
            cmd: "timeout 2 nc " + ip + " 9095"
          }
        ];
      }
      return [
        {
          title: "فحص منافذ TCP عبر PowerShell",
          cmd: '2121,9090,9020,9021,12800,8080,9095 | ForEach-Object { $r = Test-NetConnection -ComputerName "' + ip + '" -Port $_ -WarningAction SilentlyContinue; ":$_ => " + $r.TcpTestSucceeded }'
        },
        {
          title: "التحقق من بصمة SHA-256 محلياً",
          cmd: 'Get-FileHash -Algorithm SHA256 ".\\' + file + '"'
        },
        {
          title: "خادم HTTP محلي بديل لملف index.html (Python)",
          cmd: "py -3 -m http.server " + port + " --bind 0.0.0.0"
        },
        {
          title: "فحص حالة NoorOS Companion (9095)",
          cmd: '$c = New-Object Net.Sockets.TcpClient("' + ip + '", 9095); $sr = New-Object IO.StreamReader($c.GetStream()); $sr.ReadToEnd(); $c.Close()'
        }
      ];
    }

    function render() {
      var cmds = buildCommands();
      list.innerHTML = cmds.map(function (c, idx) {
        return '<div class="cmd-card">' +
          '<div class="cmd-head"><strong>' + esc(c.title) + '</strong>' +
          '<button type="button" class="pill-btn" data-copy-idx="' + idx + '">نسخ</button></div>' +
          '<pre class="cmd-pre">' + esc(c.cmd) + "</pre></div>";
      }).join("");
      var copyBtns = list.querySelectorAll("[data-copy-idx]");
      for (var ci = 0; ci < copyBtns.length; ci++) {
        copyBtns[ci].addEventListener("click", function () {
          var item = cmds[Number(this.getAttribute("data-copy-idx"))];
          if (item) copyText(item.cmd, "الأمر");
        });
      }
    }

    osLinux.addEventListener("click", function () {
      state.os = "linux";
      osLinux.classList.add("active");
      osWin.classList.remove("active");
      render();
    });
    osWin.addEventListener("click", function () {
      state.os = "windows";
      osWin.classList.add("active");
      osLinux.classList.remove("active");
      render();
    });
    [ipInput, fileInput, portInput].forEach(function (el) { el.addEventListener("input", render); });
    render();
  }

  // ── Temporary Session Builder + Local SHA-256 + Dual Offline QR ──
  function initSessionAndQr() {
    var nameEl = document.getElementById("sessName");
    var modelEl = document.getElementById("sessModel");
    var stackEl = document.getElementById("sessStack");
    var ipEl = document.getElementById("sessIp");
    var portEl = document.getElementById("sessWebPort");
    var hashesBox = document.getElementById("sessionHashes");

    var qrWrap = document.getElementById("qrSvgWrap");
    var qrUrlText = document.getElementById("qrUrlText");
    var qrHint = document.getElementById("qrHint");
    var qrWebBtn = document.getElementById("qrWebSrvBtn");
    var qrBrBtn = document.getElementById("qrBrowserBtn");

    function buildArtifacts() {
      var devName = String(nameEl.value || "PS4").trim().slice(0, 48);
      var ip = sanitizeHost(ipEl.value);
      var model = modelEl.value;
      var stack = stackEl.value;
      var webPort = Math.min(65535, Math.max(1, Number(portEl.value) || 8080));

      var cfgObj = {
        schema: "noorhub.temp.session.v1",
        appVersion: "0.1.5",
        remoteDir: "/data/noorhub",
        deviceName: devName,
        model: model,
        stack: stack,
        hostIp: ip,
        webUiPort: webPort,
        generatedAt: new Date().toISOString(),
        passwordsStored: false,
        safetyNote: "No passwords, no SceShellUI writes, remove /data/noorhub when finished"
      };
      state.lastCfg = JSON.stringify(cfgObj, null, 2);

      state.lastHtml =
        '<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"/>' +
        '<meta name="viewport" content="width=device-width,initial-scale=1"/>' +
        '<title>NoorHub • ' + esc(devName) + '</title>' +
        '<style>body{margin:0;background:#000;color:#f1f5f9;font-family:system-ui,sans-serif;padding:24px}' +
        '.box{max-width:640px;margin:0 auto;border:1px solid #1e2d44;border-radius:16px;padding:18px;background:#070b12}' +
        'h1{margin:0 0 8px;color:#38bdf8;font-size:20px}.row{padding:10px;border-bottom:1px solid #1e2d44;font-size:14px}' +
        '.ltr{direction:ltr;unicode-bidi:isolate;font-family:monospace}</style></head><body><div class="box">' +
        '<h1>NoorHub (جلسة مؤقتة — /data/noorhub/)</h1>' +
        '<div class="row">الجهاز: ' + esc(devName) + ' (<span class="ltr">' + esc(model) + '</span>)</div>' +
        '<div class="row">المكدّس: <span class="ltr">' + esc(stack) + '</span></div>' +
        '<div class="row">العنوان: <span class="ltr">' + esc(ip) + ':' + webPort + '</span></div>' +
        '<div class="row">الأمان: بدون كلمات سر وبدون تعديل /system أو SceShellUI.</div>' +
        '</div></body></html>';

      state.lastHtmlSha = window.NoorSha256(state.lastHtml);
      state.lastCfgSha = window.NoorSha256(state.lastCfg);

      hashesBox.textContent =
        "Remote Path: /data/noorhub/\n" +
        "index.html  SHA-256: " + state.lastHtmlSha + "\n" +
        "config.json SHA-256: " + state.lastCfgSha;
      renderQr();
    }

    function renderQr() {
      var ip = sanitizeHost(ipEl.value);
      var webPort = Math.min(65535, Math.max(1, Number(portEl.value) || 8080));
      var url = state.qrMode === "websrv"
        ? "http://" + ip + ":" + webPort + "/noorhub/index.html"
        : "http://" + ip + ":" + webPort + "/";
      qrHint.textContent = state.qrMode === "websrv"
        ? "رابط مباشر لصفحة الجلسة المؤقتة داخل /data/noorhub/index.html عبر websrv"
        : "رابط الصفحة الرئيسية للخادم المحلي على متصفح PS4 أو الهاتف";
      qrUrlText.textContent = url;
      qrWrap.innerHTML = window.NoorQrSvg(url);
    }

    document.getElementById("genSessionBtn").addEventListener("click", function () {
      buildArtifacts();
      toast("تم توليد الملفات وحساب بصمات SHA-256 محلياً");
    });
    document.getElementById("dlHtmlBtn").addEventListener("click", function () {
      if (!state.lastHtml) buildArtifacts();
      downloadFile("index.html", state.lastHtml, "text/html;charset=utf-8");
    });
    document.getElementById("dlCfgBtn").addEventListener("click", function () {
      if (!state.lastCfg) buildArtifacts();
      downloadFile("config.json", state.lastCfg, "application/json;charset=utf-8");
    });
    qrWebBtn.addEventListener("click", function () {
      state.qrMode = "websrv";
      qrWebBtn.classList.add("active");
      qrBrBtn.classList.remove("active");
      renderQr();
    });
    qrBrBtn.addEventListener("click", function () {
      state.qrMode = "browser";
      qrBrBtn.classList.add("active");
      qrWebBtn.classList.remove("active");
      renderQr();
    });
    document.getElementById("copyQrUrlBtn").addEventListener("click", function () {
      copyText(qrUrlText.textContent, "رابط QR");
    });

    buildArtifacts();
  }

  function sanitizeOwner(v) {
    return String(v || "").trim().replace(/[^a-zA-Z0-9\-]/g, "");
  }

  function loadRepoCfg() {
    try {
      var raw = localStorage.getItem(STORAGE_REPO_CFG);
      if (raw) {
        var obj = JSON.parse(raw);
        return {
          owner: sanitizeOwner(obj && obj.owner),
          repo: obj && obj.repo ? String(obj.repo).trim().replace(/[^a-zA-Z0-9._\-]/g, "") : ""
        };
      }
    } catch (e) {}
    return { owner: "", repo: "" };
  }

  function saveRepoCfg(owner, repo) {
    var clean = {
      owner: sanitizeOwner(owner),
      repo: String(repo || "").trim().replace(/[^a-zA-Z0-9._\-]/g, "")
    };
    try { localStorage.setItem(STORAGE_REPO_CFG, JSON.stringify(clean)); } catch (e) {}
    return clean;
  }

  function applyRepoCfgToUi(cfg) {
    var owner = cfg.owner || "";
    var repo = cfg.repo || "";
    var hasBoth = owner.length > 0 && repo.length > 0;
    var label = hasBoth ? (owner + "/" + repo) : (owner || "غير محدّد");

    var chip = document.getElementById("companionRepoChip");
    if (chip) chip.textContent = label;
    var badge = document.getElementById("settingsRepoBadge");
    if (badge) badge.textContent = hasBoth ? label : "بدون اسم ثابت";

    var ghOwnerEl = document.getElementById("ghOwnerInput");
    var repoEl = document.getElementById("repoNameInput");
    var cfgOwnerEl = document.getElementById("cfgOwnerInput");
    var cfgRepoEl = document.getElementById("cfgRepoInput");
    if (ghOwnerEl && ghOwnerEl.value !== owner) ghOwnerEl.value = owner;
    if (repoEl && repoEl.value !== repo) repoEl.value = repo;
    if (cfgOwnerEl && cfgOwnerEl.value !== owner) cfgOwnerEl.value = owner;
    if (cfgRepoEl && cfgRepoEl.value !== repo) cfgRepoEl.value = repo;

    var actionsLink = document.getElementById("actionsLink");
    var releasesLink = document.getElementById("releasesLink");
    if (actionsLink && releasesLink) {
      if (hasBoth) {
        actionsLink.href = "https://github.com/" + owner + "/" + repo + "/actions";
        releasesLink.href = "https://github.com/" + owner + "/" + repo + "/releases";
        actionsLink.classList.remove("disabled");
        releasesLink.classList.remove("disabled");
      } else {
        actionsLink.removeAttribute("href");
        releasesLink.removeAttribute("href");
        actionsLink.classList.add("disabled");
        releasesLink.classList.add("disabled");
      }
    }

    var footer = document.getElementById("footerText");
    if (footer) {
      if (hasBoth) {
        footer.innerHTML = 'NoorHub Web <span class="ltr">v0.1.5</span> • <span class="ltr">github.com/' +
          esc(owner) + "/" + esc(repo) + "</span> • بدون كسر حماية أو تتبع أو طلبات خارجية";
      } else {
        footer.innerHTML = 'NoorHub Web <span class="ltr">v0.1.5</span> • وضع محلي مستقل 100% • بدون كسر حماية أو تتبع أو طلبات خارجية';
      }
    }
  }

  // ── Companion SHA-256 Verification (Zero hardcoded owner/repo) ──
  function initCompanion() {
    var ghOwnerEl = document.getElementById("ghOwnerInput");
    var repoEl = document.getElementById("repoNameInput");
    var expectedEl = document.getElementById("expectedShaInput");
    var actualEl = document.getElementById("actualShaInput");
    var modeEl = document.getElementById("ciModeSelect");
    var out = document.getElementById("shaCompareResult");

    function syncFromCompanion() {
      var saved = saveRepoCfg(ghOwnerEl.value, repoEl.value);
      applyRepoCfgToUi(saved);
    }

    document.getElementById("verifyShaBtn").addEventListener("click", function () {
      var a = expectedEl.value.trim().toLowerCase();
      var b = actualEl.value.trim().toLowerCase();
      if (!a || !b) {
        out.className = "result-box warn";
        out.textContent = "ألصق بصمتي SHA-256 (من Artifact ومن جهازك) للمطابقة.";
        return;
      }
      if (a === b) {
        out.className = "result-box ok";
        out.textContent = "✅ البصمتان متطابقتان 100% (" + modeEl.value + ").";
      } else {
        out.className = "result-box danger";
        out.textContent = "⛔ عدم تطابق في SHA-256! لا ترسل الملف إلى الكونسول وتحقق من إعادة التحميل.";
      }
    });

    ghOwnerEl.addEventListener("input", syncFromCompanion);
    repoEl.addEventListener("input", syncFromCompanion);

    var cfgOwnerEl = document.getElementById("cfgOwnerInput");
    var cfgRepoEl = document.getElementById("cfgRepoInput");
    var saveBtn = document.getElementById("saveRepoCfgBtn");
    var clearBtn = document.getElementById("clearRepoCfgBtn");
    if (saveBtn) {
      saveBtn.addEventListener("click", function () {
        var saved = saveRepoCfg(cfgOwnerEl.value, cfgRepoEl.value);
        applyRepoCfgToUi(saved);
        toast(saved.owner && saved.repo ? "تم حفظ إعدادات المستودع محلياً" : "أدخل اسم المستخدم واسم المستودع لتفعيل الروابط");
      });
    }
    if (clearBtn) {
      clearBtn.addEventListener("click", function () {
        var cleared = saveRepoCfg("", "");
        applyRepoCfgToUi(cleared);
        toast("تم مسح اسم المستودع");
      });
    }

    applyRepoCfgToUi(loadRepoCfg());
  }

  // ── localStorage Password-Free Profiles + Diagnostics Export ──
  function initProfilesAndDiagnostics() {
    var listEl = document.getElementById("profilesList");
    var diagPre = document.getElementById("diagPreview");

    function loadProfiles() {
      try {
        var raw = localStorage.getItem(STORAGE_PROFILES);
        var arr = raw ? JSON.parse(raw) : [];
        return Array.isArray(arr) ? arr : [];
      } catch (e) { return []; }
    }

    function saveProfiles(arr) {
      localStorage.setItem(STORAGE_PROFILES, JSON.stringify(arr.slice(0, 20)));
    }

    function renderProfiles() {
      var arr = loadProfiles();
      if (!arr.length) {
        listEl.innerHTML = '<p class="muted">لا توجد بروفايلات محفوظة بعد (تُخزّن محلياً بدون كلمات سر).</p>';
        return;
      }
      listEl.innerHTML = arr.map(function (p, i) {
        return '<div class="profile-item">' +
          '<div><strong>' + esc(p.name) + '</strong> <span class="ltr muted">' +
          esc(p.ip) + " • FW " + esc(p.fw || "?") + "</span></div>" +
          '<div class="btn-row">' +
            '<button type="button" class="pill-btn" data-use-idx="' + i + '">استخدام</button>' +
            '<button type="button" class="pill-btn" data-del-idx="' + i + '">حذف</button>' +
          "</div></div>";
      }).join("");

      var useBtns = listEl.querySelectorAll("[data-use-idx]");
      for (var u = 0; u < useBtns.length; u++) {
        useBtns[u].addEventListener("click", function () {
          var p = arr[Number(this.getAttribute("data-use-idx"))];
          if (!p) return;
          document.getElementById("cliIp").value = p.ip;
          document.getElementById("sessIp").value = p.ip;
          document.getElementById("sessName").value = p.name;
          toast("تم تحميل بروفايل " + p.name);
        });
      }
      var delBtns = listEl.querySelectorAll("[data-del-idx]");
      for (var d = 0; d < delBtns.length; d++) {
        delBtns[d].addEventListener("click", function () {
          arr.splice(Number(this.getAttribute("data-del-idx")), 1);
          saveProfiles(arr);
          renderProfiles();
        });
      }
    }

    function buildDiagObject() {
      return {
        schema: "noorhub.web.diagnostics.v1",
        appVersion: "0.1.5",
        githubAccount: GITHUB_USER,
        oledSaver: document.body.classList.contains("oled-saver"),
        selectedFw: (FW_MATRIX[Number(document.getElementById("fwSelect").value)] || FW_MATRIX[0]).fw,
        consoleIp: sanitizeHost(document.getElementById("sessIp").value),
        readinessText: document.getElementById("readinessScoreBadge").textContent,
        savedProfilesCount: loadProfiles().length,
        sessionHtmlSha256: state.lastHtmlSha,
        sessionCfgSha256: state.lastCfgSha,
        generatedAt: new Date().toISOString(),
        safetyNote: "No passwords, tokens, or external telemetry included"
      };
    }

    function renderDiag() {
      var obj = buildDiagObject();
      diagPre.textContent = JSON.stringify(obj, null, 2);
      return obj;
    }

    document.getElementById("saveProfileBtn").addEventListener("click", function () {
      var name = String(document.getElementById("profName").value || "").trim();
      var ip = sanitizeHost(document.getElementById("profIp").value);
      var fw = String(document.getElementById("profFw").value || "").trim();
      if (!name || !ip) { toast("أدخل الاسم وعنوان IP"); return; }
      var arr = loadProfiles();
      arr.unshift({ name: name.slice(0, 40), ip: ip, fw: fw.slice(0, 16) });
      saveProfiles(arr);
      renderProfiles();
      renderDiag();
      toast("تم حفظ البروفايل محلياً بدون كلمات سر");
    });

    document.getElementById("clearProfilesBtn").addEventListener("click", function () {
      localStorage.removeItem(STORAGE_PROFILES);
      renderProfiles();
      renderDiag();
      toast("تم مسح البروفايلات");
    });

    document.getElementById("genDiagBtn").addEventListener("click", function () {
      renderDiag();
      toast("تم تحديث تقرير التشخيص");
    });
    document.getElementById("copyDiagTxtBtn").addEventListener("click", function () {
      var o = renderDiag();
      var txt = "=== NoorHub Web v0.1.5 Diagnostics ===\n" +
        "FW: " + o.selectedFw + "\nIP: " + o.consoleIp + "\nReadiness: " + o.readinessText +
        "\nindex.html SHA-256: " + o.sessionHtmlSha256 +
        "\nconfig.json SHA-256: " + o.sessionCfgSha256 +
        "\nSafety: 9090/9020/9021 block PKG JSON | Passwords excluded";
      copyText(txt, "تقرير TXT");
    });
    document.getElementById("dlDiagJsonBtn").addEventListener("click", function () {
      var o = renderDiag();
      downloadFile("noorhub-web-diagnostics-v0.1.5.json", JSON.stringify(o, null, 2), "application/json;charset=utf-8");
    });

    renderProfiles();
    renderDiag();
  }

  function hexToRgba(hex, alpha) {
    var clean = hex.replace("#", "");
    var r = parseInt(clean.substring(0, 2), 16);
    var g = parseInt(clean.substring(2, 4), 16);
    var b = parseInt(clean.substring(4, 6), 16);
    return "rgba(" + r + ", " + g + ", " + b + ", " + alpha + ")";
  }

  function applyTheme(themeId) {
    var chosen = THEMES[12]; // cobalt_xmb default
    for (var i = 0; i < THEMES.length; i++) {
      if (THEMES[i].id === themeId) { chosen = THEMES[i]; break; }
    }
    var root = document.documentElement.style;
    root.setProperty("--primary", chosen.p);
    root.setProperty("--primary-soft", hexToRgba(chosen.p, 0.16));
    root.setProperty("--primary-glow", hexToRgba(chosen.p, 0.14));
    root.setProperty("--surface", chosen.s);
    root.setProperty("--surface-mid", hexToRgba(chosen.c, 0.28));
    root.setProperty("--surface-high", hexToRgba(chosen.c, 0.48));
    root.setProperty("--outline", hexToRgba(chosen.p, 0.28));
    try { localStorage.setItem(STORAGE_THEME, chosen.id); } catch (e) {}

    var badge = document.getElementById("activeThemeBadge");
    if (badge) badge.textContent = chosen.name;

    var cards = document.querySelectorAll(".theme-card");
    for (var j = 0; j < cards.length; j++) {
      var active = cards[j].getAttribute("data-theme-id") === chosen.id;
      cards[j].classList.toggle("active", active);
      cards[j].setAttribute("aria-pressed", active ? "true" : "false");
    }
  }

  function initThemes() {
    var grid = document.getElementById("themeGrid");
    if (!grid) return;
    var html = [];
    for (var i = 0; i < THEMES.length; i++) {
      var t = THEMES[i];
      html.push(
        '<button type="button" class="theme-card" data-theme-id="' + esc(t.id) + '" aria-pressed="false">' +
          '<span class="theme-swatches" aria-hidden="true">' +
            '<span class="swatch-sub" style="background:' + esc(t.c) + '"></span>' +
            '<span class="swatch-main" style="background:' + esc(t.p) + '"></span>' +
          '</span>' +
          '<span class="theme-info">' +
            '<span class="theme-name">' + esc(t.name) + '</span>' +
            '<span class="theme-sub">' + esc(t.sub) + '</span>' +
          '</span>' +
        '</button>'
      );
    }
    grid.innerHTML = html.join("");

    var cards = grid.querySelectorAll(".theme-card");
    for (var k = 0; k < cards.length; k++) {
      cards[k].addEventListener("click", function () {
        var id = this.getAttribute("data-theme-id");
        applyTheme(id);
        toast("تم تطبيق المظهر: " + (this.querySelector(".theme-name").textContent || id));
      });
    }

    var saved = "cobalt_xmb";
    try { saved = localStorage.getItem(STORAGE_THEME) || "cobalt_xmb"; } catch (e) {}
    applyTheme(saved);
  }

  function initClock() {
    var el = document.getElementById("xmbClock");
    if (!el) return;
    function tick() {
      var d = new Date();
      var hh = d.getHours();
      var mm = d.getMinutes();
      el.textContent = (hh < 10 ? "0" : "") + hh + ":" + (mm < 10 ? "0" : "") + mm;
    }
    tick();
    setInterval(tick, 30000);
  }

  initClock();
  initOledSaver();
  initThemes();
  initTabs();
  initCompat();
  initSafety();
  initCli();
  initSessionAndQr();
  initCompanion();
  initProfilesAndDiagnostics();
})();
