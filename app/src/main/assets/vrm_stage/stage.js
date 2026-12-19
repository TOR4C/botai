(function () {
  "use strict";

  const canvas = document.getElementById("stage-canvas");
  const ctx = canvas.getContext("2d");
  const badge = document.getElementById("model-badge");

  const state = {
    paused: false,
    targetFps: 30,
    shadowsEnabled: false,
    bgMode: "DEFAULT",
    bgHex: "#0B0E14",
    accentColor: "#2BD4E0",
    framing: "upper_body",
    avatarScale: 1.0,
    personaName: "Rina",
    modelPath: "models/default_procedural",

    // Emotion interpolation
    emotion: "neutral",
    targetIntensity: 0.45,
    currentIntensity: 0.45,
    browTilt: 0,
    targetBrowTilt: 0,
    browLift: 0,
    targetBrowLift: 0,
    mouthCurve: 0,
    targetMouthCurve: 0,
    eyeSquint: 0,
    targetEyeSquint: 0,
    blush: 0,
    targetBlush: 0,

    // Lip-sync
    openness: 0,
    targetOpenness: 0,
    visemes: { aa: 0, ih: 0, ou: 0, ee: 0, oh: 0 },

    // Gestures
    gesture: "none",
    gestureTimer: 0,
    gestureDuration: 0.75,

    // Alive motion
    time: 0,
    blinkTimer: 2.8,
    blinkProgress: 0,
    gazeX: 0,
    gazeY: 0,
    targetGazeX: 0,
    targetGazeY: 0,
    gazeTimer: 2.1,

    lastFrameMs: 0,
    rafId: null
  };

  function resize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = window.innerWidth;
    const h = window.innerHeight;
    canvas.width = Math.max(1, Math.floor(w * dpr));
    canvas.height = Math.max(1, Math.floor(h * dpr));
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }
  window.addEventListener("resize", resize);
  resize();

  function lerp(a, b, t) {
    return a + (b - a) * Math.min(1, Math.max(0, t));
  }

  function drawRoundedRect(x, y, width, height, radius) {
    const r = Math.min(Math.max(0, radius), Math.abs(width) / 2, Math.abs(height) / 2);
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.lineTo(x + width - r, y);
    ctx.quadraticCurveTo(x + width, y, x + width, y + r);
    ctx.lineTo(x + width, y + height - r);
    ctx.quadraticCurveTo(x + width, y + height, x + width - r, y + height);
    ctx.lineTo(x + r, y + height);
    ctx.quadraticCurveTo(x, y + height, x, y + height - r);
    ctx.lineTo(x, y + r);
    ctx.quadraticCurveTo(x, y, x + r, y);
    ctx.closePath();
  }

  function applyEmotionTargets(emotion, intensity) {
    const k = Math.max(0, Math.min(1, intensity));
    state.emotion = emotion;
    state.targetIntensity = k;
    switch (emotion) {
      case "happy":
        state.targetBrowTilt = -0.10 * k;
        state.targetBrowLift = 0.25 * k;
        state.targetMouthCurve = 0.85 * k;
        state.targetEyeSquint = 0.35 * k;
        state.targetBlush = 0.55 * k;
        break;
      case "annoyed":
        state.targetBrowTilt = 0.75 * k;
        state.targetBrowLift = -0.35 * k;
        state.targetMouthCurve = -0.55 * k;
        state.targetEyeSquint = 0.40 * k;
        state.targetBlush = 0.10 * k;
        break;
      case "surprised":
        state.targetBrowTilt = -0.20 * k;
        state.targetBrowLift = 0.90 * k;
        state.targetMouthCurve = 0.05 * k;
        state.targetEyeSquint = -0.35 * k;
        state.targetBlush = 0.20 * k;
        break;
      case "sad":
        state.targetBrowTilt = -0.65 * k;
        state.targetBrowLift = 0.15 * k;
        state.targetMouthCurve = -0.75 * k;
        state.targetEyeSquint = 0.25 * k;
        state.targetBlush = 0.0;
        break;
      case "thinking":
        state.targetBrowTilt = 0.25 * k;
        state.targetBrowLift = 0.35 * k;
        state.targetMouthCurve = -0.15 * k;
        state.targetEyeSquint = 0.18 * k;
        state.targetBlush = 0.0;
        break;
      default:
        state.targetBrowTilt = 0;
        state.targetBrowLift = 0;
        state.targetMouthCurve = 0.12;
        state.targetEyeSquint = 0;
        state.targetBlush = 0.12;
        break;
    }
  }

  function drawBackground(w, h) {
    if (state.bgMode === "TRANSPARENT") {
      ctx.clearRect(0, 0, w, h);
      return;
    }
    ctx.fillStyle = state.bgHex || "#0B0E14";
    ctx.fillRect(0, 0, w, h);

    if (state.bgMode === "DEFAULT") {
      // Subtle studio radial key light + horizon grid line (clean, non-generic)
      const grad = ctx.createRadialGradient(w * 0.5, h * 0.38, w * 0.04, w * 0.5, h * 0.42, w * 0.72);
      grad.addColorStop(0, "rgba(43, 212, 224, 0.13)");
      grad.addColorStop(0.55, "rgba(22, 30, 44, 0.22)");
      grad.addColorStop(1, "rgba(11, 14, 20, 0)");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      ctx.strokeStyle = "rgba(244, 246, 250, 0.045)";
      ctx.lineWidth = 1;
      for (let i = 1; i <= 3; i++) {
        const r = w * 0.19 * i;
        ctx.beginPath();
        ctx.arc(w * 0.5, h * 0.42, r, 0, Math.PI * 2);
        ctx.stroke();
      }
    }
  }

  function drawAvatar(w, h, dt) {
    const cx = w * 0.5;
    const scaleFactor = (state.framing === "close_up" ? 1.18 : 0.96) * Math.max(0.65, Math.min(1.45, state.avatarScale || 1.0));
    const baseUnit = Math.min(w, h * 0.85) * 0.42 * scaleFactor;
    const breath = Math.sin(state.time * 1.9) * (baseUnit * 0.018);
    const swayX = Math.sin(state.time * 0.85) * (baseUnit * 0.024);

    // Gesture offsets
    let gestureNodY = 0;
    let gestureShakeX = 0;
    let gestureTilt = 0;
    let waveAmount = 0;
    if (state.gesture !== "none" && state.gestureTimer > 0) {
      const p = 1 - state.gestureTimer / state.gestureDuration;
      const env = Math.sin(p * Math.PI);
      if (state.gesture === "nod") {
        gestureNodY = Math.sin(p * Math.PI * 4) * baseUnit * 0.06 * env;
      } else if (state.gesture === "shake_head") {
        gestureShakeX = Math.sin(p * Math.PI * 5) * baseUnit * 0.075 * env;
      } else if (state.gesture === "tilt_head") {
        gestureTilt = 0.18 * env;
      } else if (state.gesture === "wave") {
        waveAmount = env;
        gestureTilt = -0.06 * env;
      }
    }

    const headX = cx + swayX + gestureShakeX;
    const headY = h * 0.40 + breath + gestureNodY;
    const headTilt = Math.sin(state.time * 0.7) * 0.025 + gestureTilt;

    // Ground soft shadow if enabled
    if (state.shadowsEnabled && state.bgMode === "DEFAULT") {
      ctx.save();
      ctx.fillStyle = "rgba(0, 0, 0, 0.35)";
      ctx.beginPath();
      ctx.ellipse(cx, headY + baseUnit * 1.48, baseUnit * 0.78, baseUnit * 0.12, 0, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }

    // Torso / Shoulders (Upper Body Rig)
    ctx.save();
    ctx.translate(cx + swayX * 0.45, headY + baseUnit * 0.92 + breath * 0.5);

    // Jacket / Studio coat
    const jacketGrad = ctx.createLinearGradient(0, -baseUnit * 0.2, 0, baseUnit * 1.1);
    jacketGrad.addColorStop(0, "#1D2636");
    jacketGrad.addColorStop(1, "#101622");
    ctx.fillStyle = jacketGrad;
    ctx.beginPath();
    ctx.moveTo(-baseUnit * 0.88, baseUnit * 1.15);
    ctx.quadraticCurveTo(-baseUnit * 0.82, baseUnit * 0.12, -baseUnit * 0.28, -baseUnit * 0.04);
    ctx.lineTo(baseUnit * 0.28, -baseUnit * 0.04);
    ctx.quadraticCurveTo(baseUnit * 0.82, baseUnit * 0.12, baseUnit * 0.88, baseUnit * 1.15);
    ctx.closePath();
    ctx.fill();

    // Accent collar trim
    ctx.strokeStyle = state.accentColor;
    ctx.lineWidth = Math.max(2, baseUnit * 0.022);
    ctx.beginPath();
    ctx.moveTo(-baseUnit * 0.22, -baseUnit * 0.02);
    ctx.lineTo(0, baseUnit * 0.34);
    ctx.lineTo(baseUnit * 0.22, -baseUnit * 0.02);
    ctx.stroke();

    // Wave hand gesture (right side)
    if (waveAmount > 0.02) {
      ctx.save();
      ctx.translate(baseUnit * 0.66, baseUnit * 0.18);
      ctx.rotate(-0.45 + Math.sin(state.time * 16) * 0.35 * waveAmount);
      ctx.fillStyle = "#F5D7C4";
      ctx.beginPath();
      drawRoundedRect(-baseUnit * 0.10, -baseUnit * 0.36, baseUnit * 0.20, baseUnit * 0.38, baseUnit * 0.09);
      ctx.fill();
      ctx.restore();
    }

    // Neck
    ctx.fillStyle = "#E8C3AE";
    ctx.beginPath();
    drawRoundedRect(-baseUnit * 0.12, -baseUnit * 0.24, baseUnit * 0.24, baseUnit * 0.28, baseUnit * 0.08);
    ctx.fill();
    ctx.restore();

    // Head Group
    ctx.save();
    ctx.translate(headX, headY);
    ctx.rotate(headTilt);

    const hairBounce = Math.sin(state.time * 2.2 - 0.6) * baseUnit * 0.022;

    // Back hair (secondary SpringBone-like motion)
    ctx.fillStyle = "#161C28";
    ctx.beginPath();
    ctx.ellipse(0, baseUnit * 0.14 + hairBounce, baseUnit * 0.72, baseUnit * 0.80, 0, 0, Math.PI * 2);
    ctx.fill();

    // Subtle rim glow on back hair
    ctx.strokeStyle = state.accentColor;
    ctx.globalAlpha = 0.28 + state.currentIntensity * 0.2;
    ctx.lineWidth = Math.max(2, baseUnit * 0.018);
    ctx.beginPath();
    ctx.arc(0, baseUnit * 0.02, baseUnit * 0.68, Math.PI * 1.12, Math.PI * 1.88);
    ctx.stroke();
    ctx.globalAlpha = 1;

    // Ears
    ctx.fillStyle = "#F0CEB9";
    ctx.beginPath();
    ctx.ellipse(-baseUnit * 0.56, baseUnit * 0.08, baseUnit * 0.09, baseUnit * 0.14, -0.1, 0, Math.PI * 2);
    ctx.ellipse(baseUnit * 0.56, baseUnit * 0.08, baseUnit * 0.09, baseUnit * 0.14, 0.1, 0, Math.PI * 2);
    ctx.fill();

    // Face contour
    const faceGrad = ctx.createLinearGradient(0, -baseUnit * 0.55, 0, baseUnit * 0.62);
    faceGrad.addColorStop(0, "#FCE2D2");
    faceGrad.addColorStop(1, "#F0CAB3");
    ctx.fillStyle = faceGrad;
    ctx.beginPath();
    ctx.moveTo(-baseUnit * 0.52, -baseUnit * 0.12);
    ctx.quadraticCurveTo(-baseUnit * 0.54, baseUnit * 0.40, 0, baseUnit * 0.58);
    ctx.quadraticCurveTo(baseUnit * 0.54, baseUnit * 0.40, baseUnit * 0.52, -baseUnit * 0.12);
    ctx.quadraticCurveTo(baseUnit * 0.50, -baseUnit * 0.60, 0, -baseUnit * 0.60);
    ctx.quadraticCurveTo(-baseUnit * 0.50, -baseUnit * 0.60, -baseUnit * 0.52, -baseUnit * 0.12);
    ctx.closePath();
    ctx.fill();

    // Blush
    if (state.blush > 0.02) {
      ctx.fillStyle = `rgba(235, 118, 128, ${0.28 * state.blush})`;
      ctx.beginPath();
      ctx.ellipse(-baseUnit * 0.30, baseUnit * 0.19, baseUnit * 0.11, baseUnit * 0.05, 0, 0, Math.PI * 2);
      ctx.ellipse(baseUnit * 0.30, baseUnit * 0.19, baseUnit * 0.11, baseUnit * 0.05, 0, 0, Math.PI * 2);
      ctx.fill();
    }

    // Eyes with blink + squint + gaze
    const eyeY = baseUnit * 0.02;
    const eyeSpacing = baseUnit * 0.23;
    const blinkFactor = 1 - Math.sin(state.blinkProgress * Math.PI);
    const openScale = Math.max(0.08, blinkFactor * (1 - state.eyeSquint * 0.38));

    [-1, 1].forEach((side) => {
      const ex = side * eyeSpacing;
      ctx.save();
      ctx.translate(ex, eyeY);

      // Eye socket / white
      ctx.fillStyle = "#FFFFFF";
      ctx.beginPath();
      ctx.ellipse(0, 0, baseUnit * 0.115, baseUnit * 0.12 * openScale, 0, 0, Math.PI * 2);
      ctx.fill();

      // Iris
      if (openScale > 0.18) {
        const ix = state.gazeX * baseUnit * 0.032;
        const iy = state.gazeY * baseUnit * 0.022;
        ctx.fillStyle = "#162030";
        ctx.beginPath();
        ctx.ellipse(ix, iy, baseUnit * 0.068, baseUnit * 0.078 * openScale, 0, 0, Math.PI * 2);
        ctx.fill();

        // Accent iris ring
        ctx.fillStyle = state.accentColor;
        ctx.beginPath();
        ctx.ellipse(ix, iy + baseUnit * 0.015 * openScale, baseUnit * 0.042, baseUnit * 0.044 * openScale, 0, 0, Math.PI * 2);
        ctx.fill();

        // Catchlight
        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath();
        ctx.arc(ix - baseUnit * 0.026, iy - baseUnit * 0.028 * openScale, baseUnit * 0.020, 0, Math.PI * 2);
        ctx.fill();
      }

      // Upper lash line
      ctx.strokeStyle = "#161C28";
      ctx.lineWidth = Math.max(2.5, baseUnit * 0.028);
      ctx.lineCap = "round";
      ctx.beginPath();
      ctx.moveTo(-baseUnit * 0.125, -baseUnit * 0.01 * openScale);
      ctx.quadraticCurveTo(0, -baseUnit * 0.14 * openScale, baseUnit * 0.125, -baseUnit * 0.01 * openScale);
      ctx.stroke();

      // Eyebrow
      const browY = -baseUnit * 0.19 - state.browLift * baseUnit * 0.05;
      const tilt = state.browTilt * 0.34 * side;
      ctx.save();
      ctx.translate(0, browY);
      ctx.rotate(tilt);
      ctx.strokeStyle = "#1E2636";
      ctx.lineWidth = Math.max(2.5, baseUnit * 0.026);
      ctx.beginPath();
      ctx.moveTo(-baseUnit * 0.10, 0);
      ctx.lineTo(baseUnit * 0.10, 0);
      ctx.stroke();
      ctx.restore();

      ctx.restore();
    });

    // Subtle nose
    ctx.strokeStyle = "rgba(182, 128, 108, 0.55)";
    ctx.lineWidth = Math.max(1.5, baseUnit * 0.014);
    ctx.beginPath();
    ctx.moveTo(0, baseUnit * 0.13);
    ctx.lineTo(-baseUnit * 0.018, baseUnit * 0.21);
    ctx.lineTo(baseUnit * 0.018, baseUnit * 0.22);
    ctx.stroke();

    // Mouth (driven by RMS openness + viseme blendshapes + emotion curve)
    const mouthY = baseUnit * 0.34;
    const v = state.visemes;
    const widthBoost = 1 + v.ih * 0.25 + v.ee * 0.20 - v.ou * 0.38 - v.oh * 0.18;
    const mouthW = baseUnit * 0.145 * Math.max(0.55, widthBoost);
    const mouthOpenH = baseUnit * (0.015 + state.openness * 0.175 + v.aa * 0.055 + v.oh * 0.045);

    ctx.save();
    ctx.translate(0, mouthY);
    if (state.openness > 0.045) {
      // Open speaking mouth cavity
      ctx.fillStyle = "#5B2632";
      ctx.beginPath();
      ctx.ellipse(0, 0, mouthW, mouthOpenH, 0, 0, Math.PI * 2);
      ctx.fill();

      // Tongue tint
      ctx.fillStyle = "#C96A76";
      ctx.beginPath();
      ctx.ellipse(0, mouthOpenH * 0.36, mouthW * 0.65, mouthOpenH * 0.44, 0, 0, Math.PI);
      ctx.fill();

      // Crisp lip outline
      ctx.strokeStyle = "#4A222B";
      ctx.lineWidth = Math.max(1.8, baseUnit * 0.018);
      ctx.beginPath();
      ctx.ellipse(0, 0, mouthW, mouthOpenH, 0, 0, Math.PI * 2);
      ctx.stroke();
    } else {
      // Closed expressive mouth
      ctx.strokeStyle = "#5E313A";
      ctx.lineWidth = Math.max(2.2, baseUnit * 0.022);
      ctx.lineCap = "round";
      ctx.beginPath();
      const curveOffset = state.mouthCurve * baseUnit * 0.085;
      ctx.moveTo(-mouthW * 0.9, 0);
      ctx.quadraticCurveTo(0, curveOffset, mouthW * 0.9, 0);
      ctx.stroke();
    }
    ctx.restore();

    // Front bangs hair
    ctx.fillStyle = "#1D2534";
    ctx.beginPath();
    ctx.moveTo(-baseUnit * 0.62, -baseUnit * 0.05);
    ctx.quadraticCurveTo(-baseUnit * 0.66, -baseUnit * 0.72, 0, -baseUnit * 0.74);
    ctx.quadraticCurveTo(baseUnit * 0.66, -baseUnit * 0.72, baseUnit * 0.62, -baseUnit * 0.05);
    ctx.quadraticCurveTo(baseUnit * 0.42, -baseUnit * 0.38, baseUnit * 0.24, -baseUnit * 0.14 + hairBounce * 0.4);
    ctx.quadraticCurveTo(baseUnit * 0.10, -baseUnit * 0.42, -baseUnit * 0.04, -baseUnit * 0.16 + hairBounce * 0.5);
    ctx.quadraticCurveTo(-baseUnit * 0.22, -baseUnit * 0.40, -baseUnit * 0.40, -baseUnit * 0.12 + hairBounce * 0.3);
    ctx.closePath();
    ctx.fill();

    // Headphone / studio earpiece (subtle non-generic streaming companion touch)
    ctx.strokeStyle = state.accentColor;
    ctx.lineWidth = Math.max(3, baseUnit * 0.032);
    ctx.beginPath();
    ctx.arc(0, -baseUnit * 0.05, baseUnit * 0.64, Math.PI * 1.15, Math.PI * 1.85);
    ctx.stroke();

    ctx.fillStyle = "#111722";
    ctx.strokeStyle = state.accentColor;
    ctx.lineWidth = Math.max(2, baseUnit * 0.02);
    ctx.beginPath();
    drawRoundedRect(-baseUnit * 0.68, -baseUnit * 0.08, baseUnit * 0.12, baseUnit * 0.28, baseUnit * 0.06);
    ctx.fill();
    ctx.stroke();
    ctx.beginPath();
    drawRoundedRect(baseUnit * 0.56, -baseUnit * 0.08, baseUnit * 0.12, baseUnit * 0.28, baseUnit * 0.06);
    ctx.fill();
    ctx.stroke();

    ctx.restore();
  }

  function step(ts) {
    if (state.paused) return;
    const minInterval = 1000 / Math.max(15, state.targetFps);
    if (ts - state.lastFrameMs < minInterval) {
      state.rafId = requestAnimationFrame(step);
      return;
    }
    const dt = Math.min(0.08, (ts - (state.lastFrameMs || ts)) / 1000);
    state.lastFrameMs = ts;
    state.time += dt;

    // Smooth emotion lerp (~250ms feel)
    const emoRate = Math.min(1, dt * 8.5);
    state.currentIntensity = lerp(state.currentIntensity, state.targetIntensity, emoRate);
    state.browTilt = lerp(state.browTilt, state.targetBrowTilt, emoRate);
    state.browLift = lerp(state.browLift, state.targetBrowLift, emoRate);
    state.mouthCurve = lerp(state.mouthCurve, state.targetMouthCurve, emoRate);
    state.eyeSquint = lerp(state.eyeSquint, state.targetEyeSquint, emoRate);
    state.blush = lerp(state.blush, state.targetBlush, emoRate);

    // Lip-sync decay & smooth follow
    state.openness = lerp(state.openness, state.targetOpenness, Math.min(1, dt * 22));
    state.targetOpenness = Math.max(0, state.targetOpenness - dt * 3.8);

    // Random blink (3-6s)
    state.blinkTimer -= dt;
    if (state.blinkTimer <= 0 && state.blinkProgress === 0) {
      state.blinkProgress = 0.001;
      state.blinkTimer = 3.0 + Math.random() * 3.0;
    }
    if (state.blinkProgress > 0) {
      state.blinkProgress += dt * 7.2;
      if (state.blinkProgress >= 1) state.blinkProgress = 0;
    }

    // Subtle gaze shift
    state.gazeTimer -= dt;
    if (state.gazeTimer <= 0) {
      state.targetGazeX = (Math.random() - 0.5) * 0.9;
      state.targetGazeY = (Math.random() - 0.5) * 0.6;
      state.gazeTimer = 2.0 + Math.random() * 3.2;
    }
    state.gazeX = lerp(state.gazeX, state.targetGazeX, dt * 3.5);
    state.gazeY = lerp(state.gazeY, state.targetGazeY, dt * 3.5);

    if (state.gestureTimer > 0) {
      state.gestureTimer = Math.max(0, state.gestureTimer - dt);
      if (state.gestureTimer === 0) state.gesture = "none";
    }

    const w = window.innerWidth;
    const h = window.innerHeight;
    drawBackground(w, h);
    drawAvatar(w, h, dt);

    state.rafId = requestAnimationFrame(step);
  }

  window.CompanionStage = {
    loadModel: function (path, framing, accentHex, personaName, scale) {
      state.modelPath = path || "models/default_procedural";
      state.framing = framing || "upper_body";
      if (accentHex) state.accentColor = accentHex;
      if (personaName) state.personaName = personaName;
      if (typeof scale === "number" && !isNaN(scale)) state.avatarScale = scale;
      const isVrm = state.modelPath.toLowerCase().endsWith(".vrm");
      badge.textContent = isVrm
        ? "VRM IMPORTED: " + state.personaName.toUpperCase()
        : state.personaName.toUpperCase() + " // RIGGED STAGE";
    },
    setEmotion: function (emotion, intensity) {
      applyEmotionTargets((emotion || "neutral").toLowerCase(), Number(intensity) || 0.5);
    },
    updateLipSync: function (openness, aa, ih, ou, ee, oh) {
      state.targetOpenness = Math.max(0, Math.min(1, Number(openness) || 0));
      state.visemes.aa = Math.max(0, Math.min(1, Number(aa) || 0));
      state.visemes.ih = Math.max(0, Math.min(1, Number(ih) || 0));
      state.visemes.ou = Math.max(0, Math.min(1, Number(ou) || 0));
      state.visemes.ee = Math.max(0, Math.min(1, Number(ee) || 0));
      state.visemes.oh = Math.max(0, Math.min(1, Number(oh) || 0));
    },
    triggerGesture: function (gesture) {
      const g = (gesture || "none").toLowerCase();
      if (g === "none") return;
      state.gesture = g;
      state.gestureTimer = state.gestureDuration;
    },
    setBackground: function (mode, hex) {
      state.bgMode = mode || "DEFAULT";
      state.bgHex = hex || "#0B0E14";
      document.body.style.background = mode === "TRANSPARENT" ? "transparent" : state.bgHex;
      badge.style.display = mode === "DEFAULT" ? "block" : "none";
    },
    setTargetFps: function (fps) {
      state.targetFps = Number(fps) || 30;
    },
    setShadowsEnabled: function (enabled) {
      state.shadowsEnabled = !!enabled;
    },
    pause: function () {
      state.paused = true;
      if (state.rafId !== null) cancelAnimationFrame(state.rafId);
      state.rafId = null;
    },
    resume: function () {
      if (!state.paused && state.rafId !== null) return;
      state.paused = false;
      state.lastFrameMs = performance.now();
      state.rafId = requestAnimationFrame(step);
    }
  };

  state.rafId = requestAnimationFrame(step);
})();
