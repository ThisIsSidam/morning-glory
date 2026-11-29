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

  // A colour is a CSS colour, or the name of a theme variable such as "--pc" (read from style.css).
  var rootStyle = getComputedStyle(document.documentElement);
  function colour(v, fallback) {
    if (!v) return fallback;
    return v.indexOf("--") === 0 ? rootStyle.getPropertyValue(v).trim() || fallback : v;
  }

  // opts: wedge, heart (colours), wedgeAlpha, heartAlpha, drift (false = still), scrollTurn (degrees per px)
  function flower(host, opts) {
    opts = opts || {};
    var id = "flowerclip" + ++uid;
    var svg = svgEl("svg", { viewBox: "-100 -100 200 200", "aria-hidden": "true", focusable: "false" });
    svg.style.cssText = "width:100%;height:100%;display:block;overflow:visible";
    var clip = svgEl("clipPath", { id: id }, svgEl("defs", {}, svg));
    var wedgeG = svgEl("g", { fill: colour(opts.wedge, "#b3c5ff"), "fill-opacity": opts.wedgeAlpha == null ? 1 : opts.wedgeAlpha }, svg);
    var wedges = [], clips = [], petals = [], i;
    for (i = 0; i < 6; i++) {
      wedges.push(svgEl("path", { d: window.MG_WEDGE }, wedgeG));
      clips.push(svgEl("path", { d: window.MG_WEDGE }, clip));
    }
    // One translucent layer for the whole heart, so overlapping petals do not get darker.
    var heartG = svgEl("g", { fill: colour(opts.heart, "#1a2e60"), opacity: opts.heartAlpha == null ? HEART_ALPHA : opts.heartAlpha },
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

  function fillFlowers(root) {
    root.querySelectorAll("[data-flower]").forEach(function (h) {
      var o = {};
      try { o = JSON.parse(h.getAttribute("data-flower") || "{}"); } catch (e) { /* defaults */ }
      flower(h, o);
    });
  }

  // The header mark
  fillFlowers(document);

  // ---- The story: one phone, real screens, driven by scroll. The hero is the first of them. ----
  var screen = document.getElementById("jscreen");
  var journey = document.getElementById("journey");
  if (screen && journey) {
    flower(document.getElementById("jbg"), { wedge: "--pc", wedgeAlpha: 0.9, heart: "--p", heartAlpha: 0.25, scrollTurn: 0.05 });

    var layers = screen.querySelectorAll(".layer"); // the real screenshots, in the order of the words
    var count = layers.length;
    var words = journey.querySelectorAll(".w");
    var dots = journey.querySelectorAll(".dots i");
    var current = -1;
    var sync = function () {
      var r = journey.getBoundingClientRect();
      var span = r.height - innerHeight;
      var p = Math.min(0.999, Math.max(0, -r.top / span));
      var i = Math.floor(p * count);
      if (i === current) return;
      current = i;
      journey.setAttribute("data-step", i);
      for (var k = 0; k < count; k++) {
        layers[k].classList.toggle("on", k === i);
        words[k].classList.toggle("on", k === i);
        dots[k].classList.toggle("on", k === i);
      }
    };
    addEventListener("scroll", sync, { passive: true });
    addEventListener("resize", sync);
    sync();
  }

  // ---- Button ripple ----------------------------------------------------------
  if (!reduce) {
    document.addEventListener("pointerdown", function (e) {
      var b = e.target.closest && e.target.closest(".btn");
      if (!b || b.disabled) return;
      var r = b.getBoundingClientRect(), size = Math.max(r.width, r.height) * 2;
      var s = document.createElement("span");
      s.className = "ripple";
      s.style.cssText = "width:" + size + "px;height:" + size + "px;left:" + (e.clientX - r.left - size / 2) + "px;top:" + (e.clientY - r.top - size / 2) + "px";
      b.appendChild(s);
      s.addEventListener("animationend", function () { s.remove(); });
    });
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
