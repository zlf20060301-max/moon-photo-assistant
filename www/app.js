// LunaShot - Moon Photography Assistant UI & Simulation Logic

const $ = (id) => document.getElementById(id);

const SHUTTER_SPEEDS = [
  1 / 4000, 1 / 3200, 1 / 2500, 1 / 2000, 1 / 1600, 1 / 1250, 1 / 1000,
  1 / 800, 1 / 640, 1 / 500, 1 / 400, 1 / 320, 1 / 250, 1 / 200, 1 / 160,
  1 / 125, 1 / 100, 1 / 80, 1 / 60, 1 / 50, 1 / 40, 1 / 30, 1 / 25, 1 / 20,
  1 / 15, 1 / 13, 1 / 10, 1 / 8, 1 / 6, 1 / 5, 1 / 4, 0.3, 0.4, 0.5, 0.6,
  0.8, 1, 1.3, 1.6, 2, 2.5, 3.2, 4, 5, 6, 8, 10, 13, 15, 20, 25, 30
];

function formatShutter(sec) {
  let closest = SHUTTER_SPEEDS[0];
  let minDiff = Math.abs(Math.log2(sec) - Math.log2(closest));
  for (const s of SHUTTER_SPEEDS) {
    const diff = Math.abs(Math.log2(sec) - Math.log2(s));
    if (diff < minDiff) {
      minDiff = diff;
      closest = s;
    }
  }
  if (closest < 0.3) {
    return `1/${Math.round(1 / closest)} s`;
  }
  return `${closest} s`;
}

function formatTime(d) {
  if (!d) return "--:--";
  return d.toTimeString().slice(0, 5);
}

function getSelectedDateTime() {
  const dateStr = $("dateInput").value;
  const timeStr = $("timeInput").value || "20:00";
  return new Date(`${dateStr}T${timeStr}:00`);
}

function getCoords() {
  const val = $("citySelect").value;
  if (val === "custom") {
    return {
      lat: parseFloat($("latInput").value) || 39.9,
      lon: parseFloat($("lonInput").value) || 116.4,
    };
  }
  const [lat, lon] = val.split(",").map(Number);
  return { lat, lon };
}

// Procedural photorealistic lunar surface texture (cached offscreen)
let _moonTextureCanvas = null;
function getMoonTextureCanvas(size = 256) {
  if (_moonTextureCanvas) return _moonTextureCanvas;
  const c = document.createElement("canvas");
  c.width = size;
  c.height = size;
  const ctx = c.getContext("2d");
  const cx = size / 2;
  const cy = size / 2;
  const r = size / 2;

  // Base lunar regolith gradient with subtle limb darkening
  const baseGrad = ctx.createRadialGradient(cx * 0.85, cy * 0.82, r * 0.1, cx, cy, r);
  baseGrad.addColorStop(0, "#fdf6e3");
  baseGrad.addColorStop(0.55, "#e6dcc3");
  baseGrad.addColorStop(0.88, "#c2b69b");
  baseGrad.addColorStop(1, "#8c826d");
  ctx.fillStyle = baseGrad;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.fill();

  // Lunar Maria (dark basaltic plains)
  const maria = [
    { x: 0.36, y: 0.38, rx: 0.18, ry: 0.14, rot: -0.3, a: 0.22 },
    { x: 0.56, y: 0.34, rx: 0.15, ry: 0.12, rot: 0.2, a: 0.20 },
    { x: 0.64, y: 0.48, rx: 0.16, ry: 0.15, rot: 0.4, a: 0.24 },
    { x: 0.42, y: 0.54, rx: 0.14, ry: 0.11, rot: -0.2, a: 0.16 },
    { x: 0.30, y: 0.56, rx: 0.12, ry: 0.16, rot: 0.1, a: 0.19 },
    { x: 0.72, y: 0.36, rx: 0.08, ry: 0.07, rot: 0, a: 0.22 },
  ];
  maria.forEach((m) => {
    ctx.save();
    ctx.translate(m.x * size, m.y * size);
    ctx.rotate(m.rot);
    const g = ctx.createRadialGradient(0, 0, 0, 0, 0, m.rx * size);
    g.addColorStop(0, `rgba(62, 66, 82, ${m.a})`);
    g.addColorStop(0.7, `rgba(62, 66, 82, ${m.a * 0.5})`);
    g.addColorStop(1, "rgba(62, 66, 82, 0)");
    ctx.fillStyle = g;
    ctx.scale(1, m.ry / m.rx);
    ctx.beginPath();
    ctx.arc(0, 0, m.rx * size, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();
  });

  // Subtle craters (deterministic pseudo-random)
  let seed = 42;
  const rand = () => {
    seed = (seed * 1664525 + 1013904223) % 4294967296;
    return seed / 4294967296;
  };
  for (let i = 0; i < 45; i++) {
    const angle = rand() * Math.PI * 2;
    const dist = Math.sqrt(rand()) * r * 0.86;
    const x = cx + Math.cos(angle) * dist;
    const y = cy + Math.sin(angle) * dist;
    const cr = 1.5 + rand() * (size * 0.025);
    ctx.fillStyle = `rgba(80, 76, 68, ${0.08 + rand() * 0.12})`;
    ctx.beginPath();
    ctx.arc(x, y, cr, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = `rgba(255, 250, 235, ${0.12 + rand() * 0.12})`;
    ctx.lineWidth = 0.8;
    ctx.beginPath();
    ctx.arc(x - cr * 0.15, y - cr * 0.15, cr * 0.9, 0, Math.PI * 2);
    ctx.stroke();
  }

  _moonTextureCanvas = c;
  return c;
}

function drawLitMoonDisc(ctx, cx, cy, r, phase) {
  // Dark side (earthshine subtle blue-navy)
  ctx.fillStyle = "#101628";
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.fill();

  // Lit side using terminator ellipse + photorealistic lunar texture
  ctx.save();
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.clip();

  const waxing = phase <= 0.5;
  const k = Math.cos(phase * 2 * Math.PI); // 1 at new, 0 at quarter, -1 at full

  ctx.beginPath();
  if (waxing) {
    ctx.arc(cx, cy, r, -Math.PI / 2, Math.PI / 2, false);
    ctx.ellipse(cx, cy, Math.abs(k) * r, r, 0, Math.PI / 2, -Math.PI / 2, k > 0);
  } else {
    ctx.arc(cx, cy, r, Math.PI / 2, -Math.PI / 2, false);
    ctx.ellipse(cx, cy, Math.abs(k) * r, r, 0, -Math.PI / 2, Math.PI / 2, k > 0);
  }
  ctx.closePath();
  ctx.clip();

  const tex = getMoonTextureCanvas(256);
  ctx.drawImage(tex, cx - r, cy - r, r * 2, r * 2);
  ctx.restore();
}

function drawMoonPhase(canvas, phase) {
  const ctx = canvas.getContext("2d");
  const w = canvas.width;
  const h = canvas.height;
  const r = w * 0.42;
  const cx = w / 2;
  const cy = h / 2;

  ctx.clearRect(0, 0, w, h);

  // Subtle glow
  const grad = ctx.createRadialGradient(cx, cy, r * 0.8, cx, cy, r * 1.25);
  grad.addColorStop(0, "rgba(245, 196, 81, 0.22)");
  grad.addColorStop(1, "rgba(245, 196, 81, 0)");
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.arc(cx, cy, r * 1.25, 0, Math.PI * 2);
  ctx.fill();

  drawLitMoonDisc(ctx, cx, cy, r, phase);
}

function drawViewfinder(angularDiamArcmin, phase) {
  const canvas = $("viewfinderCanvas");
  const ctx = canvas.getContext("2d");
  const w = canvas.width;
  const h = canvas.height;

  const [sw, sh, crop] = $("sensorSelect").value.split(",").map(Number);
  const focal = Number($("focalSlider").value);
  const eqFocal = Math.round(focal * crop);

  $("focalVal").textContent = `${focal} mm`;
  $("eqFocalVal").textContent = `(等效 ${eqFocal}mm)`;

  const fovH = 2 * Math.atan(sw / (2 * focal)) * (180 / Math.PI);
  const fovV = 2 * Math.atan(sh / (2 * focal)) * (180 / Math.PI);
  $("fovSummary").textContent = `视角: ${fovH.toFixed(1)}° × ${fovV.toFixed(1)}°`;

  const moonDeg = angularDiamArcmin / 60;
  const moonHeightRatio = moonDeg / fovV;
  const moonPct = Math.min(100, moonHeightRatio * 100);
  $("moonFillPct").textContent = `${moonPct.toFixed(1)}%`;

  if (moonPct < 3) {
    $("compositionTip").textContent = "适合：大场景地景 / 银河悬月";
  } else if (moonPct < 15) {
    $("compositionTip").textContent = "适合：城市建筑 / 山峦悬月";
  } else if (moonPct < 55) {
    $("compositionTip").textContent = "适合：月亮特写 + 剪影";
  } else {
    $("compositionTip").textContent = "适合：环形山极限特写";
  }

  // Draw night sky background
  ctx.fillStyle = "#060914";
  ctx.fillRect(0, 0, w, h);

  // Rule of thirds grid
  ctx.strokeStyle = "rgba(255,255,255,0.12)";
  ctx.lineWidth = 1;
  for (let i = 1; i <= 2; i++) {
    ctx.beginPath();
    ctx.moveTo((w * i) / 3, 0);
    ctx.lineTo((w * i) / 3, h);
    ctx.stroke();

    ctx.beginPath();
    ctx.moveTo(0, (h * i) / 3);
    ctx.lineTo(w, (h * i) / 3);
    ctx.stroke();
  }

  // Draw Moon at true angular scale AND actual selected-time phase
  const moonRadiusPx = Math.max(3, (moonHeightRatio * h) / 2);
  drawLitMoonDisc(ctx, w / 2, h / 2, moonRadiusPx, phase);

  // Nikon Z-series EVF HUD overlay
  ctx.strokeStyle = "rgba(245, 196, 81, 0.78)";
  ctx.lineWidth = 1.8;
  const b = 14;
  ctx.beginPath();
  ctx.moveTo(12, 12 + b); ctx.lineTo(12, 12); ctx.lineTo(12 + b, 12);
  ctx.moveTo(w - 12 - b, 12); ctx.lineTo(w - 12, 12); ctx.lineTo(w - 12, 12 + b);
  ctx.moveTo(12, h - 12 - b); ctx.lineTo(12, h - 12); ctx.lineTo(12 + b, h - 12);
  ctx.moveTo(w - 12 - b, h - 12); ctx.lineTo(w - 12, h - 12); ctx.lineTo(w - 12, h - 12 - b);
  ctx.stroke();

  // Center AF/MF reticle
  ctx.strokeStyle = "rgba(245, 196, 81, 0.45)";
  ctx.lineWidth = 1;
  ctx.strokeRect(w / 2 - 18, h / 2 - 18, 36, 36);

  // EVF bottom telemetry bar
  ctx.fillStyle = "rgba(5, 8, 17, 0.72)";
  ctx.fillRect(0, h - 24, w, 24);
  ctx.fillStyle = "#e2e8f0";
  ctx.font = "600 11px Inter, sans-serif";
  const ap = $("apertureSelect").value;
  const iso = $("isoSelect").value;
  const sh = $("recShutterVal").textContent;
  ctx.fillText(`NIKON Z  |  MF  |  ${focal}mm  |  f/${ap}  ${sh}  ISO ${iso}`, 12, h - 8);
}

function updateExposure(illuminationFraction) {
  const aperture = parseFloat($("apertureSelect").value);
  const iso = parseFloat($("isoSelect").value);
  const mode = $("sceneModeSelect").value;
  const [, , crop] = $("sensorSelect").value.split(",").map(Number);
  const eqFocal = Number($("focalSlider").value) * crop;

  // Looney 11 baseline: f/11, shutter = 1/ISO
  let evComp = 0;
  if (mode === "auto") {
    if (illuminationFraction > 0.85) evComp = 0;
    else if (illuminationFraction > 0.45) evComp = 1.5;
    else if (illuminationFraction > 0.15) evComp = 2.5;
    else evComp = 4;
  } else if (mode === "full") {
    evComp = 0;
  } else if (mode === "eclipse") {
    evComp = 6;
  } else if (mode === "earthshine") {
    evComp = 8;
  }

  $("evCompBadge").textContent = `补偿: +${evComp.toFixed(1)} EV`;

  // Shutter = (1/ISO) * (aperture/11)^2 * 2^evComp
  const shutterSec = (1 / iso) * Math.pow(aperture / 11, 2) * Math.pow(2, evComp);
  $("recShutterVal").textContent = formatShutter(shutterSec);

  // Moon moves ~15 deg/hour; rule of thumb to avoid motion blur at telephoto: ~ 1 / (eqFocal * 0.5)
  const maxSafeSec = Math.min(2, 1 / (eqFocal * 0.4));
  $("maxShutterVal").textContent = formatShutter(maxSafeSec);

  const warnEl = $("motionWarning");
  if (shutterSec <= maxSafeSec) {
    warnEl.textContent = "✓ 画面清晰无拖影";
    warnEl.className = "status-ok";
  } else {
    warnEl.textContent = "⚠ 快门偏慢，建议提高 ISO 或开大光圈";
    warnEl.className = "status-warn";
  }
}

function drawTrajectory(date, lat, lon) {
  const canvas = $("trajectoryCanvas");
  const ctx = canvas.getContext("2d");
  const w = canvas.width;
  const h = canvas.height;

  ctx.clearRect(0, 0, w, h);

  const start = new Date(date.getFullYear(), date.getMonth(), date.getDate(), 0, 0, 0);
  const points = [];
  for (let hr = 0; hr <= 24; hr += 0.5) {
    const t = new Date(start.getTime() + hr * 3600000);
    const pos = window.LunarAstro.getMoonPosition(t, lat, lon);
    points.push({ hr, alt: pos.altitude });
  }

  const padL = 34;
  const padR = 24;
  const padT = 16;
  const padB = 24;
  const plotW = w - padL - padR;
  const plotH = h - padT - padB;

  const yForAlt = (alt) => padT + ((90 - alt) / 180) * plotH;
  const xForHr = (hr) => padL + (hr / 24) * plotW;

  // Horizon line (0 deg)
  const y0 = yForAlt(0);
  ctx.strokeStyle = "rgba(255,255,255,0.22)";
  ctx.setLineDash([4, 4]);
  ctx.beginPath();
  ctx.moveTo(padL, y0);
  ctx.lineTo(w - padR, y0);
  ctx.stroke();
  ctx.setLineDash([]);

  ctx.fillStyle = "#94a3b8";
  ctx.font = "11px sans-serif";
  ctx.fillText("0°", 8, y0 + 4);
  ctx.fillText("90°", 4, padT + 8);

  // Altitude curve
  ctx.strokeStyle = "#f5c451";
  ctx.lineWidth = 2.2;
  ctx.beginPath();
  points.forEach((p, idx) => {
    const x = xForHr(p.hr);
    const y = yForAlt(p.alt);
    if (idx === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  });
  ctx.stroke();

  // Current selected time marker
  const curHr = date.getHours() + date.getMinutes() / 60;
  const curPos = window.LunarAstro.getMoonPosition(date, lat, lon);
  const cx = xForHr(curHr);
  const cy = yForAlt(curPos.altitude);

  ctx.fillStyle = "#60a5fa";
  ctx.beginPath();
  ctx.arc(cx, cy, 5, 0, Math.PI * 2);
  ctx.fill();

  // Time labels
  ctx.fillStyle = "#94a3b8";
  [0, 6, 12, 18, 24].forEach((hr) => {
    ctx.fillText(`${hr}:00`, xForHr(hr) - 12, h - 6);
  });

  if (curPos.altitude > 10 && curPos.altitude < 35) {
    $("shootingWindowBadge").textContent = "黄金地景高度 (10°~35°)";
  } else if (curPos.altitude >= 35) {
    $("shootingWindowBadge").textContent = "高空清晰窗口 (>35°)";
  } else if (curPos.altitude > 0) {
    $("shootingWindowBadge").textContent = "低空大气较厚 (<10°)";
  } else {
    $("shootingWindowBadge").textContent = "月亮在地平线以下";
  }
}

function renderAll() {
  const date = getSelectedDateTime();
  const { lat, lon } = getCoords();

  const pos = window.LunarAstro.getMoonPosition(date, lat, lon);
  const illum = window.LunarAstro.getMoonIllumination(date);
  const times = window.LunarAstro.getMoonTimes(date, lat, lon);

  $("phaseName").textContent = window.LunarAstro.getPhaseName(illum.phase);
  $("illuminationVal").textContent = `${(illum.fraction * 100).toFixed(1)}%`;
  $("lunarAgeVal").textContent = `${illum.lunarAge.toFixed(1)} 天`;
  $("azimuthVal").textContent = `${pos.azimuth.toFixed(1)}°`;
  $("altitudeVal").textContent = `${pos.altitude.toFixed(1)}°`;
  $("distanceVal").textContent = `${Math.round(pos.distance).toLocaleString()} km`;
  $("angularSizeVal").textContent = `${pos.angularDiameterArcmin.toFixed(1)}′`;

  $("supermoonBadge").hidden = pos.distance > 362000;

  $("moonriseVal").textContent = formatTime(times.rise);
  $("transitVal").textContent = formatTime(times.transit);
  $("moonsetVal").textContent = formatTime(times.set);

  drawMoonPhase($("moonPhaseCanvas"), illum.phase);
  drawViewfinder(pos.angularDiameterArcmin, illum.phase);
  updateExposure(illum.fraction);
  drawTrajectory(date, lat, lon);
}

function setNow() {
  const now = new Date();
  const yyyy = now.getFullYear();
  const mm = String(now.getMonth() + 1).padStart(2, "0");
  const dd = String(now.getDate()).padStart(2, "0");
  const hh = String(now.getHours()).padStart(2, "0");
  const min = String(now.getMinutes()).padStart(2, "0");

  $("dateInput").value = `${yyyy}-${mm}-${dd}`;
  $("timeInput").value = `${hh}:${min}`;
  renderAll();
}

function init() {
  // Splash screen auto-dismiss (or tap to skip)
  const splash = $("splashScreen");
  if (splash) {
    const hideSplash = () => splash.classList.add("hide");
    setTimeout(hideSplash, 1500);
    splash.addEventListener("click", hideSplash);
  }

  // Bottom navigation page switching
  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".nav-item").forEach((b) => b.classList.remove("active"));
      document.querySelectorAll(".page").forEach((p) => p.classList.remove("active"));
      btn.classList.add("active");
      $(btn.dataset.target).classList.add("active");
    });
  });

  setNow();

  $("citySelect").addEventListener("change", () => {
    $("customCoordsGroup").hidden = $("citySelect").value !== "custom";
    renderAll();
  });

  ["latInput", "lonInput", "dateInput", "timeInput", "sensorSelect", "focalSlider", "apertureSelect", "isoSelect", "sceneModeSelect"].forEach((id) => {
    $(id).addEventListener("input", renderAll);
  });

  document.querySelectorAll(".chip").forEach((chip) => {
    chip.addEventListener("click", () => {
      document.querySelectorAll(".chip").forEach((c) => c.classList.remove("active"));
      chip.classList.add("active");
      $("focalSlider").value = chip.dataset.focal;
      renderAll();
    });
  });

  $("nowBtn").addEventListener("click", setNow);

  $("geoBtn").addEventListener("click", () => {
    if (!navigator.geolocation) {
      alert("当前设备不支持地理定位");
      return;
    }
    const btn = $("geoBtn");
    btn.disabled = true;
    btn.textContent = "📍 定位中...";
    navigator.geolocation.getCurrentPosition(
      (p) => {
        $("citySelect").value = "custom";
        $("customCoordsGroup").hidden = false;
        $("latInput").value = p.coords.latitude.toFixed(6);
        $("lonInput").value = p.coords.longitude.toFixed(6);
        btn.disabled = false;
        btn.textContent = `📍 ±${Math.round(p.coords.accuracy)}m`;
        renderAll();
      },
      (err) => {
        btn.disabled = false;
        btn.textContent = "📍 定位";
        alert(`无法获取精准定位 (${err.message})，请检查 GPS/定位权限或手动输入经纬度`);
      },
      {
        enableHighAccuracy: true,
        timeout: 15000,
        maximumAge: 0,
      }
    );
  });
}

init();
