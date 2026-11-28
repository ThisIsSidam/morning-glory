(function () {
  "use strict";

  var NS = "http://www.w3.org/2000/svg";
  var reduce = matchMedia("(prefers-reduced-motion: reduce)").matches;

  // ---- The flower ----------------------------------------------------------
  // The app's own numbers (FlowerGeometry / LogoGeometry): the wedges drift one turn every two
  // minutes while the heart inside turns the other way. window.MG_WEDGE is one wedge's outline.
  var REST = 14, TURN_MS = 120000, INNER = 0.52, HEART_R = 0.99, HEART_ALPHA = 0.30;
  var OUT = { d: 0.521, a: 0.479, b: 0.281 };
  var flowers = [], uid = 0;

  function svgEl(name, attrs, parent) {
    var n = document.createElementNS(NS, name);
    for (var k in attrs) n.setAttribute(k, attrs[k]);
    if (parent) parent.appendChild(n);
    return n;
  }

  // opts: wedge, heart (colours), wedgeAlpha, heartAlpha, drift (false = still), scrollTurn (degrees per px)
  function flower(host, opts) {
    opts = opts || {};
    var id = "flowerclip" + ++uid;
    var svg = svgEl("svg", { viewBox: "-100 -100 200 200", "aria-hidden": "true", focusable: "false" });
    svg.style.cssText = "width:100%;height:100%;display:block;overflow:visible";
    var clip = svgEl("clipPath", { id: id }, svgEl("defs", {}, svg));
    var wedgeG = svgEl("g", { fill: opts.wedge || "#246488", "fill-opacity": opts.wedgeAlpha == null ? 1 : opts.wedgeAlpha }, svg);
    var wedges = [], clips = [], petals = [], i;
    for (i = 0; i < 6; i++) {
      wedges.push(svgEl("path", { d: window.MG_WEDGE }, wedgeG));
      clips.push(svgEl("path", { d: window.MG_WEDGE }, clip));
    }
    // One translucent layer for the whole heart, so overlapping petals do not get darker.
    var heartG = svgEl("g", { fill: opts.heart || "#fff", opacity: opts.heartAlpha == null ? HEART_ALPHA : opts.heartAlpha },
      svgEl("g", { "clip-path": "url(#" + id + ")" }, svg));
    var k = INNER * HEART_R * 100;
    for (i = 0; i < 6; i++) petals.push(svgEl("ellipse", { cx: 0, cy: -OUT.d * k, rx: OUT.b * k, ry: OUT.a * k }, heartG));
    host.appendChild(svg);

    var f = { t0: performance.now() };
    f.draw = function (now) {
      var slow = opts.drift === false || reduce ? 0 : (((now - f.t0) % TURN_MS) * 360) / TURN_MS;
      var s = opts.scrollTurn ? window.scrollY * opts.scrollTurn : 0;
      var rot = REST + slow + s;
      for (var j = 0; j < 6; j++) {
        var a = "rotate(" + (rot + j * 60) + ")";
        wedges[j].setAttribute("transform", a);
        clips[j].setAttribute("transform", a);
        petals[j].setAttribute("transform", "rotate(" + (j * 60 - slow - s) + ")");
      }
    };
    f.draw(performance.now());
    flowers.push(f);
    return f;
  }

  function frame(now) {
    for (var i = 0; i < flowers.length; i++) flowers[i].draw(now);
    requestAnimationFrame(frame);
  }
  if (!reduce) requestAnimationFrame(frame);
  else addEventListener("scroll", function () { flowers.forEach(function (f) { f.draw(0); }); }, { passive: true });

  // ---- Illustrated app screens (drawn, not screenshots) --------------------
  var rows = ["1111111.1.1.1111111", "1.....1.11..1.....1", "1.111.1..1..1.111.1", "1.111.1.1.1.1.111.1", "1.111.1.11..1.111.1", "1.....1..1.11.....1", "1111111.1.1.1111111", ".........11........", "1.11.11.1.11.1.11.1", ".11..1..11.1.1.1..1", "1..11.1111.11.111..", "..1.1.1..11..1.1.11", "11.1.11.11.1.11..1.", "........1.1..1.1.1.", "1111111..11.1.1.111", "1.....1.1.1.11.1...", "1.111.1.11.1..1.111", "1.111.1..1.11.11..1", "1.....1.1.1.1.1.1.1"];
  var glyph = "<svg viewBox='0 0 19 19' class='qrg' fill='currentColor' shape-rendering='crispEdges'>";
  rows.forEach(function (r, y) { for (var x = 0; x < r.length; x++) if (r[x] === "1") glyph += "<rect x='" + x + "' y='" + y + "' width='1.02' height='1.02'/>"; });
  glyph += "</svg>";

  function prints(n) {
    var h = "";
    for (var i = 0; i < n; i++) {
      h += "<span class='fp' style='left:" + (i % 2 === 0 ? 36 : 54) + "%;top:" + (7 + i * 11) + "%;opacity:" + (0.3 + i * 0.17).toFixed(2) + "'></span>";
    }
    return h;
  }

  var SCREENS = {
    sleep:
      "<div class='sc sc-sleep'><div class='bar'><b>Morning Glory</b></div>" +
      "<div class='tabs'><span class='on'>Sleep</span><span>Nap</span></div>" +
      "<div class='shero'><div class='h1'>Sleep</div><div class='h2'>Alarm at 7:00</div></div>" +
      "<div class='wheel'><div><i>6</i><i class='sel'>7</i><i>8</i></div><em>:</em><div><i>59</i><i class='sel'>00</i><i>01</i></div></div>" +
      "<div class='cta'>Set alarm</div></div>",
    ring:
      "<div class='sc sc-ring'><div class='brand'>Morning Glory</div><div class='stime'>07:00</div>" +
      "<div class='pills'><span>Stop</span><span class='q'>Snooze</span></div></div>",
    scan:
      "<div class='sc sc-scan'><div class='vf'><u></u><u></u><u></u><u></u>" + glyph + "</div>" +
      "<div class='round'><span><svg viewBox='0 0 24 24'><path d='M6 6l12 12M18 6L6 18' stroke='currentColor' stroke-width='2.4' stroke-linecap='round'/></svg></span>" +
      "<span><svg viewBox='0 0 24 24'><path d='M13 3L5 13.5h5.5L9.5 21 19 9.5h-6z' fill='currentColor'/></svg></span></div></div>",
    walk:
      "<div class='sc sc-walk'><div class='trail'>" + prints(5) + "</div><div class='count'>42<small>/ 50</small></div></div>",
    up:
      "<div class='sc sc-up'><div class='fl' data-flower='{}'></div><div class='gm'>Good morning</div></div>"
  };

  function fillFlowers(root) {
    root.querySelectorAll("[data-flower]").forEach(function (h) {
      var o = {};
      try { o = JSON.parse(h.getAttribute("data-flower") || "{}"); } catch (e) { /* defaults */ }
      flower(h, o);
    });
  }

  // Hero phone and header mark
  document.querySelectorAll("[data-phone]").forEach(function (h) {
    h.classList.add("ph");
    h.innerHTML = "<div class='ph-screen'>" + SCREENS[h.getAttribute("data-phone")] + "</div>";
  });
  fillFlowers(document);

  // ---- The journey: one phone, five screens, driven by scroll ----------------
  var names = ["sleep", "ring", "scan", "walk", "up"];
  var screen = document.getElementById("jscreen");
  var journey = document.getElementById("journey");
  if (screen && journey) {
    names.forEach(function (n) {
      var d = document.createElement("div");
      d.className = "layer";
      d.innerHTML = SCREENS[n];
      screen.appendChild(d);
      fillFlowers(d);
    });
    flower(document.getElementById("jbg"), { wedge: "#c8e6ff", wedgeAlpha: 0.8, heart: "#246488", scrollTurn: 0.05 });

    var layers = screen.querySelectorAll(".layer");
    var words = journey.querySelectorAll(".w");
    var dots = journey.querySelectorAll(".dots i");
    var current = -1;
    var sync = function () {
      var r = journey.getBoundingClientRect();
      var span = r.height - innerHeight;
      var p = Math.min(0.999, Math.max(0, -r.top / span));
      var i = Math.floor(p * names.length);
      if (i === current) return;
      current = i;
      for (var k = 0; k < names.length; k++) {
        layers[k].classList.toggle("on", k === i);
        words[k].classList.toggle("on", k === i);
        dots[k].classList.toggle("on", k === i);
      }
    };
    addEventListener("scroll", sync, { passive: true });
    addEventListener("resize", sync);
    sync();
  }

  // ---- Toast ----------------------------------------------------------------
  var toast = document.getElementById("toast");
  var toastTimer;
  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.classList.remove("show"); }, 3200);
  }
  // The Play listing does not exist yet. When it does, turn these buttons into links to it.
  document.querySelectorAll("[data-play]").forEach(function (b) {
    b.addEventListener("click", function () { showToast("Not on Google Play yet. Coming soon!"); });
  });

  // ---- QR code ----------------------------------------------------------------
  // Always points at the published page (the canonical URL), so a copy opened from a preview or a
  // mirror still prints a code that leads to the real site.
  var INK = "#0b2a3c"; // dark enough to scan reliably, a little softer than pure black
  var QUIET = 4;       // modules of white border, the minimum the QR standard asks for
  var canonical = document.querySelector('link[rel="canonical"]');
  var pageUrl = canonical && canonical.href ? canonical.href : location.href.split("#")[0];
  var shortUrl = pageUrl.replace(/^https?:\/\//, "").replace(/\/$/, "");
  var canvas = document.getElementById("qr-canvas");
  var pngBtn = document.getElementById("qr-png");
  var svgBtn = document.getElementById("qr-svg");

  var qr = null;
  try { qr = qrcode(0, "M"); qr.addData(pageUrl); qr.make(); } catch (e) { qr = null; }

  function drawModules(ctx, scale, offset) {
    var n = qr.getModuleCount();
    ctx.fillStyle = INK;
    for (var r = 0; r < n; r++) {
      for (var c = 0; c < n; c++) {
        if (qr.isDark(r, c)) ctx.fillRect(offset + c * scale, offset + r * scale, scale, scale);
      }
    }
  }

  function save(blob, name) {
    var a = document.createElement("a");
    var href = URL.createObjectURL(blob);
    a.href = href;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function () { URL.revokeObjectURL(href); }, 4000);
  }

  // A print-ready sheet: the code at whole-pixel module sizes (so it stays crisp) and a caption.
  async function downloadPng() {
    var total = qr.getModuleCount() + QUIET * 2;
    var scale = Math.max(2, Math.floor(1000 / total));
    var codePx = total * scale, pad = 100, caption = 190;
    var w = codePx + pad * 2, h = codePx + pad + caption;
    try { await document.fonts.load('600 56px "Josefin Sans"'); } catch (e) { /* system font fallback */ }
    var sheet = document.createElement("canvas");
    sheet.width = w;
    sheet.height = h;
    var ctx = sheet.getContext("2d");
    ctx.fillStyle = "#fff";
    ctx.fillRect(0, 0, w, h);
    drawModules(ctx, scale, pad + QUIET * scale); // the code's white border sits inside the padding
    ctx.textAlign = "center";
    ctx.fillStyle = INK;
    ctx.font = '600 56px "Josefin Sans", system-ui, sans-serif';
    ctx.fillText("Morning Glory", w / 2, pad + codePx + 20);
    ctx.fillStyle = "#54616b";
    ctx.font = '400 34px "Josefin Sans", system-ui, sans-serif';
    ctx.fillText(shortUrl, w / 2, pad + codePx + 80);
    sheet.toBlob(function (blob) { if (blob) save(blob, "morning-glory-qr.png"); }, "image/png");
  }

  function downloadSvg() {
    var n = qr.getModuleCount(), total = n + QUIET * 2, d = "";
    for (var r = 0; r < n; r++) {
      var c = 0;
      while (c < n) {
        if (!qr.isDark(r, c)) { c++; continue; }
        var start = c;
        while (c < n && qr.isDark(r, c)) c++;
        d += "M" + (start + QUIET) + " " + (r + QUIET) + "h" + (c - start) + "v1h-" + (c - start) + "z";
      }
    }
    var title = pageUrl.replace(/&/g, "&amp;").replace(/</g, "&lt;");
    var svg = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + total + " " + total + '" shape-rendering="crispEdges">' +
      "<title>QR code for " + title + "</title>" +
      '<rect width="' + total + '" height="' + total + '" fill="#fff"/><path d="' + d + '" fill="' + INK + '"/></svg>';
    save(new Blob([svg], { type: "image/svg+xml" }), "morning-glory-qr.svg");
  }

  if (qr && canvas) {
    var total = qr.getModuleCount() + QUIET * 2, px = Math.ceil(528 / total); // drawn large, shown at about half size
    canvas.width = canvas.height = total * px;
    var cx = canvas.getContext("2d");
    cx.fillStyle = "#fff";
    cx.fillRect(0, 0, canvas.width, canvas.height);
    drawModules(cx, px, QUIET * px);
    canvas.setAttribute("aria-label", "QR code that opens " + pageUrl);
    pngBtn.addEventListener("click", downloadPng);
    svgBtn.addEventListener("click", downloadSvg);
  } else {
    pngBtn.disabled = svgBtn.disabled = true;
  }
})();
