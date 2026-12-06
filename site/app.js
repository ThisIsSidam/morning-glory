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

  // The start-up bloom, the same numbers as core/splash/BloomMotion.kt: each wedge springs out of the
  // centre and swirls into place one after another, then the heart turns open inside them.
  var BLOOM_MS = 1450;
  function clamp(v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
  function easeOutCubic(t) { return 1 - Math.pow(1 - t, 3); }
  function easeOutBack(t, s) { return 1 + (s + 1) * Math.pow(t - 1, 3) + s * Math.pow(t - 1, 2); }
  function wedgeAt(i, ms) {
    var p = clamp((ms - (100 + 85 * i)) / 560);
    return { deg: 60 * i - 55 * (1 - easeOutCubic(p)), scale: Math.max(0, easeOutBack(p, 1.9)), alpha: clamp(p * 5) };
  }
  function heartAt(ms) {
    var p = clamp((ms - 760) / 650);
    return { alpha: easeOutCubic(p), scale: 0.5 + 0.5 * easeOutBack(p, 1.6), deg: 90 * (1 - easeOutCubic(p)) };
  }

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
  // The returned flower can bloom() again from nothing, or hide() to wait for that.
  function flower(host, opts) {
    opts = opts || {};
    var id = "flowerclip" + ++uid;
    var heartAlpha = opts.heartAlpha == null ? HEART_ALPHA : opts.heartAlpha;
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
    var heartG = svgEl("g", { fill: colour(opts.heart, "#1a2e60"), opacity: heartAlpha },
      svgEl("g", { "clip-path": "url(#" + id + ")" }, svg));
    var k = INNER * HEART_R * 100;
    for (i = 0; i < 6; i++) petals.push(svgEl("ellipse", { cx: 0, cy: -OUT.d * k, rx: OUT.b * k, ry: OUT.a * k }, heartG));
    host.appendChild(svg);

    var f = { t0: performance.now(), bloomStart: null, wasBlooming: false };
    f.bloom = function () { if (!reduce) f.bloomStart = performance.now(); };
    f.hide = function () { if (!reduce) f.bloomStart = performance.now() + 1e9; };
    f.draw = function (now) {
      var slow = opts.drift === false || reduce ? 0 : (((now - f.t0) % TURN_MS) * 360) / TURN_MS;
      var s = opts.scrollTurn ? window.scrollY * opts.scrollTurn : 0;
      var rot = REST + slow + s;
      var ms = f.bloomStart == null ? BLOOM_MS : now - f.bloomStart;
      if (ms >= BLOOM_MS) { f.bloomStart = null; ms = BLOOM_MS; }
      var blooming = ms < BLOOM_MS, j;
      if (blooming || f.wasBlooming) {
        var h = heartAt(ms);
        heartG.setAttribute("opacity", blooming ? heartAlpha * h.alpha : heartAlpha);
        heartG.setAttribute("transform", blooming ? "rotate(" + h.deg + ") scale(" + h.scale + ")" : "");
        for (j = 0; j < 6; j++) wedges[j].setAttribute("opacity", blooming ? wedgeAt(j, ms).alpha : 1);
        f.wasBlooming = blooming;
      }
      for (j = 0; j < 6; j++) {
        var a;
        if (blooming) { var w = wedgeAt(j, ms); a = "rotate(" + (rot + w.deg) + ") scale(" + w.scale + ")"; }
        else a = "rotate(" + (rot + j * 60) + ")";
        wedges[j].setAttribute("transform", a);
        clips[j].setAttribute("transform", a);
        petals[j].setAttribute("transform", "rotate(" + (j * 60 - slow - s) + ")");
      }
    };
    f.draw(performance.now());
    flowers.push(f);
    host._flower = f;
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

  // The marks (header and badge) and the "Get it" flower
  fillFlowers(document);

  // ---- The story: one phone, real recordings, driven by scroll. The hero is the first of them. ----
  var screen = document.getElementById("jscreen");
  var journey = document.getElementById("journey");
  var progress = document.getElementById("progress");
  var getSection = document.getElementById("get");

  // The "Get it" flower blooms each time the section comes into view, like the app's splash.
  var getFlower = document.querySelector(".getbg") && document.querySelector(".getbg")._flower;
  if (getFlower && "IntersectionObserver" in window && !reduce) {
    new IntersectionObserver(function (entries) {
      entries.forEach(function (e) { if (e.isIntersecting) getFlower.bloom(); else getFlower.hide(); });
    }, { threshold: 0.3 }).observe(getSection);
  }

  // The page-long progress line is independent of the story
  function updateProgress() {
    if (!progress) return;
    var max = document.documentElement.scrollHeight - innerHeight;
    progress.style.transform = "scaleX(" + (max > 0 ? Math.min(1, scrollY / max) : 0) + ")";
  }
  addEventListener("scroll", updateProgress, { passive: true });
  addEventListener("resize", updateProgress);
  updateProgress();

  if (screen && journey) {
    flower(document.getElementById("jbg"), { wedge: "--pc", wedgeAlpha: 0.9, heart: "--p", heartAlpha: 0.25, scrollTurn: 0.05 });
    var splash = flower(document.getElementById("splash-flower"), {});

    var phonewrap = document.getElementById("phonewrap");
    var rise = document.getElementById("rise");
    var layers = screen.querySelectorAll(".layer"); // the splash, then one screen per beat, in the order of the words
    var count = layers.length;
    var words = journey.querySelectorAll(".w");
    var sides = journey.querySelectorAll(".s");
    var ticks = document.querySelectorAll("#rail button"); // one per beat, plus the download
    var current = -1, tick = -1, introRunning = false, introTimers = [];

    // ---- The demos --------------------------------------------------------------------------
    // Each beat after the splash holds a still image and a short recording of the real app. The page
    // will not scroll past a beat until its recording has played to the end. The way out is always
    // there: the Image switch, or the download links. Reduced motion shows stills and never locks.
    var player = document.getElementById("player");
    var pp = document.getElementById("pp");
    var hint = document.getElementById("hint");
    var fill = document.getElementById("fill");
    var mVideo = document.getElementById("m-video");
    var mImage = document.getElementById("m-image");
    var vids = [], done = [], mode = reduce ? "image" : "video";
    var lockOn = !reduce, skipAll = location.hash === "#get", viewHeld = false, nudgeTimer = 0, lastFill = -1;

    layers.forEach(function (layer, k) {
      var v = layer.querySelector("video");
      vids[k] = v;
      done[k] = !v; // the splash has nothing to watch
      if (!v) return;
      v.addEventListener("loadeddata", function () { v.classList.add("ready"); });
      if (v.readyState >= 2) v.classList.add("ready");
      v.addEventListener("ended", function () { done[k] = true; ui(); markLocked(); });
      v.addEventListener("play", ui);
      v.addEventListener("pause", ui);
    });

    function play(v, k) {
      var p = v.play();
      // If the browser refuses to autoplay (or cannot play the file), nobody is held back by it.
      if (p && p.catch) p.catch(function (e) { if (e && e.name === "AbortError") return; done[k] = true; ui(); markLocked(); });
    }

    // The first beat whose demo has not been seen, or -1 when nothing is locked
    function firstUnseen() {
      if (skipAll || !lockOn) return -1;
      for (var k = 1; k < count; k++) if (!done[k]) return k;
      return -1;
    }
    // The furthest scroll position the page allows: the end of that beat
    function limitY() {
      var s = firstUnseen();
      if (s < 0) return Infinity;
      var top = journey.getBoundingClientRect().top + scrollY;
      return top + ((s + 1) / count) * (journey.offsetHeight - innerHeight) - 2;
    }
    function markLocked() {
      var s = firstUnseen();
      for (var q = 0; q < ticks.length; q++) ticks[q].classList.toggle("locked", s >= 0 && q > s);
    }
    function nudge() {
      clearTimeout(nudgeTimer);
      if (!player.classList.contains("nudge")) player.classList.add("nudge");
      nudgeTimer = setTimeout(function () { player.classList.remove("nudge"); }, 600);
    }

    function ui() {
      var v = vids[current];
      var locked = !!v && lockOn && !skipAll && !done[current];
      var st = !v ? "off" : mode === "image" ? "image" : v.ended ? "ended" : v.paused ? "paused" : "playing";
      player.setAttribute("data-state", st);
      player.classList.toggle("locked", locked);
      pp.disabled = st === "image" || st === "off";
      pp.setAttribute("aria-label", st === "playing" ? "Pause the demo" : st === "ended" ? "Replay the demo" : "Play the demo");
      hint.textContent = locked ? (st === "paused" ? "Play to continue" : "Watch to continue") : "Scroll to continue";
    }

    function enter(k) {
      var v = vids[k];
      if (v) {
        if (mode === "image") { done[k] = true; v.pause(); }
        else { v.currentTime = 0; play(v, k); }
      }
      ui();
      markLocked();
    }

    function setMode(m) {
      mode = m;
      journey.setAttribute("data-mode", m);
      mVideo.setAttribute("aria-pressed", m === "video");
      mImage.setAttribute("aria-pressed", m === "image");
      var v = vids[current];
      if (v && current >= 0) {
        if (m === "image") { v.pause(); done[current] = true; }
        else { v.currentTime = 0; play(v, current); }
      }
      ui();
      markLocked();
    }
    mVideo.addEventListener("click", function () { if (mode !== "video") setMode("video"); });
    mImage.addEventListener("click", function () { if (mode !== "image") setMode("image"); });
    setMode(mode);

    pp.addEventListener("click", function () {
      var v = vids[current];
      if (!v || mode === "image") return;
      if (v.ended) { v.currentTime = 0; play(v, current); }
      else if (v.paused) play(v, current);
      else v.pause();
    });

    // The bar under the phone fills as the recording plays
    (function loop() {
      var v = vids[current], f = v && mode === "video" && v.duration ? Math.min(1, v.currentTime / v.duration) : 0;
      if (f !== lastFill) { lastFill = f; fill.style.transform = "scaleX(" + f + ")"; }
      requestAnimationFrame(loop);
    })();

    // A recording rests while the tab or the stage is out of sight, and carries on when it is back
    function hold(away) {
      var v = vids[current];
      if (!v) return;
      if (away) { if (!v.paused) { v.pause(); viewHeld = true; } }
      else if (viewHeld) { viewHeld = false; if (!v.ended && mode === "video") play(v, current); }
    }
    document.addEventListener("visibilitychange", function () { hold(document.hidden); });

    // The lock: wheel, keys and touch stop at the end of the beat; anything else (a scrollbar drag,
    // a restored position) is put back by sync().
    addEventListener("wheel", function (e) {
      if (e.ctrlKey || e.deltaY <= 0) return;
      var lim = limitY();
      if (lim === Infinity) return;
      var dy = e.deltaMode === 1 ? e.deltaY * 16 : e.deltaMode === 2 ? e.deltaY * innerHeight : e.deltaY;
      if (scrollY + dy >= lim) {
        e.preventDefault();
        if (scrollY < lim - 1) scrollTo({ top: lim, behavior: "instant" });
        nudge();
      }
    }, { passive: false });
    addEventListener("keydown", function (e) {
      if (e.defaultPrevented || e.altKey || e.ctrlKey || e.metaKey) return;
      var t = e.target;
      if (t && t.closest && t.closest("a, button, input, select, textarea, [contenteditable]")) return;
      if (!(e.key === "PageDown" || e.key === "ArrowDown" || e.key === "End" || (e.key === " " && !e.shiftKey))) return;
      var lim = limitY();
      if (lim !== Infinity && scrollY >= lim - 1) { e.preventDefault(); nudge(); }
    });
    // The download links are the way out of the whole thing
    document.addEventListener("click", function (e) {
      var a = e.target.closest && e.target.closest('a[href="#get"]');
      if (a) { skipAll = true; ui(); markLocked(); }
    });

    // The height of the headline now showing; the app mark sits just above it (see .badge in style.css)
    var left = journey.querySelector(".left");
    function measure() {
      var w = words[current];
      if (w && left) left.style.setProperty("--wh", w.offsetHeight + "px");
    }
    addEventListener("resize", measure);
    if (document.fonts && document.fonts.ready) document.fonts.ready.then(measure);

    var sync = function () {
      var lim = limitY();
      if (scrollY > lim + 1) { scrollTo({ top: lim, behavior: "instant" }); nudge(); }
      var r = journey.getBoundingClientRect();
      var span = r.height - innerHeight;
      var p = Math.min(0.999, Math.max(0, -r.top / span));
      var i = Math.floor(p * count);
      var t = getSection.getBoundingClientRect().top < innerHeight * 0.5 ? count : i;
      if (t !== tick) {
        tick = t;
        for (var q = 0; q < ticks.length; q++) ticks[q].classList.toggle("on", q === t);
      }
      hold(r.bottom < innerHeight * 0.55 || document.hidden);
      if (i === current) return;
      var was = current;
      current = i;
      journey.setAttribute("data-step", i);
      measure();
      for (var k = 0; k < count; k++) {
        var on = k === i;
        layers[k].classList.toggle("on", on);
        words[k].classList.toggle("on", on);
        if (sides[k]) sides[k].classList.toggle("on", on);
        if (!on && vids[k]) vids[k].pause();
      }
      viewHeld = false;
      enter(i); // its recording starts from the beginning each time
      phonewrap.classList.toggle("ringing", i === 3); // the phone buzzes while the alarm rings
      if (i === 0 && was > 0 && !introRunning) splash.bloom(); // back at the start: the logo blooms again
    };
    addEventListener("scroll", sync, { passive: true });
    addEventListener("resize", sync);

    // The rail: click a tick to go to that beat. Later beats wait for the demos before them; the last tick is the download.
    ticks.forEach(function (b) {
      b.addEventListener("click", function () {
        var i = +b.getAttribute("data-i");
        var behavior = reduce ? "auto" : "smooth";
        if (i >= count) { skipAll = true; ui(); markLocked(); getSection.scrollIntoView({ behavior: behavior }); return; }
        var s = firstUnseen();
        if (s >= 0 && i > s) { i = s; nudge(); }
        var top = journey.getBoundingClientRect().top + scrollY;
        var span = journey.offsetHeight - innerHeight;
        scrollTo({ top: i === 0 ? 0 : top + ((i + 0.5) / count) * span, behavior: behavior });
      });
    });

    // The intro: the phone rises from below, the logo blooms on its screen, then the words arrive.
    function intro() {
      if (reduce) return;
      introTimers.forEach(clearTimeout);
      introRunning = true;
      journey.classList.add("intro");
      splash.hide();
      if (rise.animate) rise.animate([{ transform: "translateY(72vh)", opacity: 0 }, { transform: "none", opacity: 1 }], { duration: 1400, easing: "cubic-bezier(.16, 1, .3, 1)" });
      introTimers = [
        setTimeout(function () { splash.bloom(); }, 650),
        setTimeout(function () { journey.classList.remove("intro"); introRunning = false; }, 650 + BLOOM_MS - 250)
      ];
    }
    sync();
    if (scrollY < 200) intro(); // not when a reload lands part-way down the page

    var replay = document.getElementById("replay");
    if (replay) replay.addEventListener("click", function () {
      journey.classList.add("snap"); // jump back with no crossfade from the beat we were on
      scrollTo({ top: 0, behavior: "instant" });
      sync();
      intro();
      requestAnimationFrame(function () { requestAnimationFrame(function () { journey.classList.remove("snap"); }); });
    });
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
