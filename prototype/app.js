const FRAME_W = 3840
const FRAME_H = 2160

const els = {
  frame: document.getElementById("frame"),
  canvasPanel: document.getElementById("canvasPanel"),
  gridCanvas: document.getElementById("gridCanvas"),
  drawCanvas: document.getElementById("drawCanvas"),
  confirmFab: document.getElementById("confirmFab"),
  statusToast: document.getElementById("statusToast"),
  materialImage: document.getElementById("materialImage"),
  materialName: document.getElementById("materialName"),
  materialDifficultyTag: document.getElementById("materialDifficultyTag"),
  prevMaterial: document.getElementById("prevMaterial"),
  nextMaterial: document.getElementById("nextMaterial"),
  difficultySeg: document.getElementById("difficultySeg"),
  toolbar: document.getElementById("toolbar"),
  colorBtn: document.getElementById("colorBtn"),
  colorPopover: document.getElementById("colorPopover"),
  colorSwatches: document.getElementById("colorSwatches"),
  eraserBtn: document.getElementById("eraserBtn"),
  eraserPopover: document.getElementById("eraserPopover"),
  eraserSizes: document.getElementById("eraserSizes"),
  clearBtn: document.getElementById("clearBtn"),
  exitBtn: document.getElementById("exitBtn"),
  settingsBtn: document.getElementById("settingsBtn"),
  modalBackdrop: document.getElementById("modalBackdrop"),
  exitModal: document.getElementById("exitModal"),
  cancelExit: document.getElementById("cancelExit"),
  confirmExit: document.getElementById("confirmExit"),
  settingsDrawer: document.getElementById("settingsDrawer"),
  closeSettings: document.getElementById("closeSettings"),
  soundToggle: document.getElementById("soundToggle"),
  hapticToggle: document.getElementById("hapticToggle"),
  gridToggle: document.getElementById("gridToggle"),
  drawerClearBtn: document.getElementById("drawerClearBtn"),
  scoreOverlay: document.getElementById("scoreOverlay"),
  scoreOverlayPanel: document.getElementById("scoreOverlayPanel"),
  scoreOverlayScore: document.getElementById("scoreOverlayScore"),
  scoreOverlayText: document.getElementById("scoreOverlayText"),
  closeScoreOverlay: document.getElementById("closeScoreOverlay"),
  scoreIconConfetti: document.getElementById("scoreIconConfetti"),
  scoreIconCry: document.getElementById("scoreIconCry"),
  confettiCanvas: document.getElementById("confettiCanvas"),
  cryLayer: document.getElementById("cryLayer"),
}

const palette = [
  "#111827",
  "#FF5A7A",
  "#45D6FF",
  "#22C55E",
  "#F59E0B",
  "#A855F7",
  "#FFFFFF",
  "#94A3B8",
  "#0EA5E9",
  "#EF4444",
]

const materials = {
  easy: [
    { name: "小房子", tag: "简单", src: "./assets/doodles/house.svg" },
    { name: "小猫", tag: "简单", src: "./assets/doodles/cat.svg" },
  ],
  normal: [
    { name: "火箭", tag: "中等", src: "./assets/doodles/rocket.svg" },
    { name: "小房子", tag: "中等", src: "./assets/doodles/house.svg" },
  ],
  hard: [
    { name: "小猫", tag: "困难", src: "./assets/doodles/cat.svg" },
    { name: "火箭", tag: "困难", src: "./assets/doodles/rocket.svg" },
  ],
}

const state = {
  scale: 1,
  difficulty: "easy",
  materialIndex: 0,
  mode: "draw",
  brush: {
    color: palette[0],
    size: 12,
  },
  eraser: {
    size: 32,
  },
  tool: "pen",
  gridEnabled: false,
  hasInk: false,
  drawing: {
    active: false,
    lastX: 0,
    lastY: 0,
    pointerId: null,
  },
}

const cache = {
  images: new Map(),
}

const fx = {
  confetti: {
    active: false,
    rafId: null,
    particles: [],
    endsAt: 0,
    resolve: null,
  },
  cry: {
    timeoutId: null,
    resolve: null,
  },
}

function setFrameScale() {
  const scale = Math.min(window.innerWidth / FRAME_W, window.innerHeight / FRAME_H)
  state.scale = Number.isFinite(scale) ? scale : 1
  els.frame.style.transform = `scale(${state.scale})`
  resizeCanvases()
}

function resizeCanvases() {
  const rect = els.canvasPanel.getBoundingClientRect()
  const dpr = window.devicePixelRatio || 1
  const w = Math.max(1, Math.floor(rect.width * dpr))
  const h = Math.max(1, Math.floor(rect.height * dpr))

  for (const canvas of [els.gridCanvas, els.drawCanvas]) {
    if (canvas.width !== w) canvas.width = w
    if (canvas.height !== h) canvas.height = h
  }

  drawGrid()
  resizeConfetti()
}

function setConfirmEnabled() {
  els.confirmFab.disabled = !state.hasInk || state.mode !== "draw"
}

function drawGrid() {
  const ctx = els.gridCanvas.getContext("2d")
  if (!ctx) return
  ctx.clearRect(0, 0, els.gridCanvas.width, els.gridCanvas.height)
  if (!state.gridEnabled) return

  const step = Math.round(80 * (window.devicePixelRatio || 1))
  ctx.strokeStyle = "rgba(15,23,42,0.06)"
  ctx.lineWidth = Math.max(1, Math.round(2 * (window.devicePixelRatio || 1)))

  for (let x = 0; x <= els.gridCanvas.width; x += step) {
    ctx.beginPath()
    ctx.moveTo(x + 0.5, 0)
    ctx.lineTo(x + 0.5, els.gridCanvas.height)
    ctx.stroke()
  }
  for (let y = 0; y <= els.gridCanvas.height; y += step) {
    ctx.beginPath()
    ctx.moveTo(0, y + 0.5)
    ctx.lineTo(els.gridCanvas.width, y + 0.5)
    ctx.stroke()
  }
}

function clearDrawing() {
  const ctx = els.drawCanvas.getContext("2d")
  if (!ctx) return
  ctx.clearRect(0, 0, els.drawCanvas.width, els.drawCanvas.height)
  state.hasInk = false
  setConfirmEnabled()
}

function setMode(mode) {
  state.mode = mode
  els.statusToast.classList.toggle("hidden", mode !== "scoring")
  setConfirmEnabled()
}

function stopAllFx() {
  stopConfetti()
  hideCry()
}

function showScoreOverlay(score) {
  els.scoreOverlayScore.textContent = String(Math.round(score))
  els.scoreOverlayText.textContent = score >= 80 ? "太像了！" : "再试一次"
  els.scoreOverlay.classList.toggle("isGood", score >= 80)
  els.scoreOverlay.classList.toggle("isBad", score < 80)
  els.scoreIconConfetti.classList.toggle("hidden", score < 80)
  els.scoreIconCry.classList.toggle("hidden", score >= 80)
  els.scoreOverlay.classList.remove("hidden")
}

function hideScoreOverlay() {
  els.scoreOverlay.classList.add("hidden")
  els.scoreOverlay.classList.remove("isGood", "isBad")
}

function showExitModal() {
  els.exitModal.classList.remove("hidden")
  els.modalBackdrop.classList.remove("hidden")
}

function hideExitModal() {
  els.exitModal.classList.add("hidden")
  if (els.scoreOverlay.classList.contains("hidden") && els.settingsDrawer.classList.contains("hidden")) {
    els.modalBackdrop.classList.add("hidden")
  }
}

function showSettings() {
  els.settingsDrawer.classList.remove("hidden")
  els.modalBackdrop.classList.remove("hidden")
}

function hideSettings() {
  els.settingsDrawer.classList.add("hidden")
  if (els.scoreOverlay.classList.contains("hidden") && els.exitModal.classList.contains("hidden")) {
    els.modalBackdrop.classList.add("hidden")
  }
}

function resizeConfetti() {
  const rect = els.frame.getBoundingClientRect()
  const dpr = window.devicePixelRatio || 1
  const w = Math.max(1, Math.floor(rect.width * dpr))
  const h = Math.max(1, Math.floor(rect.height * dpr))
  if (els.confettiCanvas.width !== w) els.confettiCanvas.width = w
  if (els.confettiCanvas.height !== h) els.confettiCanvas.height = h
}

function spawnConfettiBurst() {
  const colors = ["#FF5A7A", "#45D6FF", "#22C55E", "#F59E0B", "#A855F7", "#FFFFFF"]
  const dpr = window.devicePixelRatio || 1
  const w = els.confettiCanvas.width
  const h = els.confettiCanvas.height
  const centerX = w * 0.5
  const originY = h * 0.1
  const count = 520
  fx.confetti.particles = []
  for (let i = 0; i < count; i++) {
    const angle = Math.random() * Math.PI * 2
    const speed = (6 + Math.random() * 12) * dpr
    fx.confetti.particles.push({
      x: centerX + (Math.random() - 0.5) * 240 * dpr,
      y: originY + (Math.random() - 0.5) * 60 * dpr,
      vx: Math.cos(angle) * speed,
      vy: Math.sin(angle) * speed + 8 * dpr,
      w: (10 + Math.random() * 18) * dpr,
      h: (6 + Math.random() * 12) * dpr,
      rot: Math.random() * Math.PI,
      vr: (Math.random() - 0.5) * 0.26,
      color: colors[Math.floor(Math.random() * colors.length)],
      alpha: 1,
    })
  }
}

function startConfetti(durationMs = 2200) {
  stopConfetti()
  return new Promise((resolve) => {
    fx.confetti.resolve = resolve
  resizeConfetti()
  spawnConfettiBurst()
  fx.confetti.active = true
  fx.confetti.endsAt = performance.now() + durationMs
  els.confettiCanvas.classList.remove("hidden")

  const ctx = els.confettiCanvas.getContext("2d")
  if (!ctx) {
    stopConfetti()
    return
  }
  const gravity = 0.48 * (window.devicePixelRatio || 1)
  const drag = 0.988

  const tick = () => {
    if (!fx.confetti.active) return
    const now = performance.now()
    const t = Math.max(0, (fx.confetti.endsAt - now) / durationMs)
    ctx.clearRect(0, 0, els.confettiCanvas.width, els.confettiCanvas.height)
    for (const p of fx.confetti.particles) {
      p.vx *= drag
      p.vy = p.vy * drag + gravity
      p.x += p.vx
      p.y += p.vy
      p.rot += p.vr
      p.alpha = Math.min(p.alpha, t + 0.08)

      ctx.save()
      ctx.translate(p.x, p.y)
      ctx.rotate(p.rot)
      ctx.globalAlpha = p.alpha
      ctx.fillStyle = p.color
      ctx.fillRect(-p.w / 2, -p.h / 2, p.w, p.h)
      ctx.restore()
    }
    ctx.globalAlpha = 1
    if (now >= fx.confetti.endsAt) {
      stopConfetti()
      return
    }
    fx.confetti.rafId = requestAnimationFrame(tick)
  }
  fx.confetti.rafId = requestAnimationFrame(tick)
  })
}

function stopConfetti() {
  fx.confetti.active = false
  if (fx.confetti.rafId) cancelAnimationFrame(fx.confetti.rafId)
  fx.confetti.rafId = null
  const ctx = els.confettiCanvas.getContext("2d")
  if (ctx) ctx.clearRect(0, 0, els.confettiCanvas.width, els.confettiCanvas.height)
  els.confettiCanvas.classList.add("hidden")
  if (fx.confetti.resolve) fx.confetti.resolve()
  fx.confetti.resolve = null
}

function showCry(durationMs = 1900) {
  hideCry()
  return new Promise((resolve) => {
    fx.cry.resolve = resolve
    els.cryLayer.classList.remove("hidden")
    fx.cry.timeoutId = window.setTimeout(() => hideCry(), durationMs)
  })
}

function hideCry() {
  if (fx.cry.timeoutId) window.clearTimeout(fx.cry.timeoutId)
  fx.cry.timeoutId = null
  els.cryLayer.classList.add("hidden")
  if (fx.cry.resolve) fx.cry.resolve()
  fx.cry.resolve = null
}

function getCanvasPoint(e) {
  const rect = els.drawCanvas.getBoundingClientRect()
  const dpr = window.devicePixelRatio || 1
  const x = (e.clientX - rect.left) * dpr
  const y = (e.clientY - rect.top) * dpr
  return { x, y }
}

function applyToolButtonStates() {
  els.eraserBtn.classList.toggle("isActive", state.tool === "eraser")
  els.colorBtn.classList.toggle("isActive", state.tool === "pen")
}

function setTool(tool) {
  state.tool = tool
  applyToolButtonStates()
}

function drawSegment(x1, y1, x2, y2) {
  const ctx = els.drawCanvas.getContext("2d")
  if (!ctx) return
  const dpr = window.devicePixelRatio || 1
  ctx.lineCap = "round"
  ctx.lineJoin = "round"
  ctx.beginPath()
  ctx.moveTo(x1, y1)
  ctx.lineTo(x2, y2)

  if (state.tool === "eraser") {
    ctx.globalCompositeOperation = "destination-out"
    ctx.strokeStyle = "rgba(0,0,0,1)"
    ctx.lineWidth = Math.max(1, state.eraser.size * dpr)
  } else {
    ctx.globalCompositeOperation = "source-over"
    ctx.strokeStyle = state.brush.color
    ctx.lineWidth = Math.max(1, state.brush.size * dpr)
  }
  ctx.stroke()
  ctx.globalCompositeOperation = "source-over"
}

function onPointerDown(e) {
  if (state.mode !== "draw") return
  if (!(e.target instanceof HTMLCanvasElement)) return
  els.drawCanvas.setPointerCapture(e.pointerId)
  state.drawing.active = true
  state.drawing.pointerId = e.pointerId
  const { x, y } = getCanvasPoint(e)
  state.drawing.lastX = x
  state.drawing.lastY = y
  drawSegment(x, y, x + 0.01, y + 0.01)
  state.hasInk = true
  setConfirmEnabled()
}

function onPointerMove(e) {
  if (!state.drawing.active) return
  if (state.drawing.pointerId !== e.pointerId) return
  const { x, y } = getCanvasPoint(e)
  const lx = state.drawing.lastX
  const ly = state.drawing.lastY
  drawSegment(lx, ly, x, y)
  state.drawing.lastX = x
  state.drawing.lastY = y
}

function endPointer(e) {
  if (!state.drawing.active) return
  if (state.drawing.pointerId !== e.pointerId) return
  state.drawing.active = false
  state.drawing.pointerId = null
}

async function loadImage(src) {
  if (cache.images.has(src)) return cache.images.get(src)
  const img = new Image()
  img.decoding = "async"
  img.src = src
  await img.decode()
  cache.images.set(src, img)
  return img
}

function getMaterial() {
  const list = materials[state.difficulty] || materials.easy
  return list[state.materialIndex]
}

function computeAlphaBBox(imgData, step) {
  const { width, height, data } = imgData
  let minX = width
  let minY = height
  let maxX = -1
  let maxY = -1
  for (let y = 0; y < height; y += step) {
    for (let x = 0; x < width; x += step) {
      const a = data[(y * width + x) * 4 + 3]
      if (a > 0) {
        if (x < minX) minX = x
        if (y < minY) minY = y
        if (x > maxX) maxX = x
        if (y > maxY) maxY = y
      }
    }
  }
  if (maxX < 0) return null
  return { minX, minY, maxX, maxY }
}

function overlapScore(userData, refData, step) {
  const { width, height, data: u } = userData
  const { data: r } = refData
  let userCount = 0
  let refCount = 0
  let overlap = 0
  for (let y = 0; y < height; y += step) {
    for (let x = 0; x < width; x += step) {
      const idx = (y * width + x) * 4 + 3
      const ua = u[idx] > 0
      const ra = r[idx] > 0
      if (ua) userCount++
      if (ra) refCount++
      if (ua && ra) overlap++
    }
  }
  if (userCount === 0 || refCount === 0) return 0
  const precision = overlap / userCount
  const recall = overlap / refCount
  const f1 = (2 * precision * recall) / (precision + recall)
  return Math.max(0, Math.min(100, f1 * 100))
}

async function computeSimilarityScore() {
  const w = els.drawCanvas.width
  const h = els.drawCanvas.height
  const dpr = window.devicePixelRatio || 1
  const step = Math.max(2, Math.round(6 * dpr))

  const drawCtx = els.drawCanvas.getContext("2d")
  if (!drawCtx) return 0
  const userData = drawCtx.getImageData(0, 0, w, h)
  const userBBox = computeAlphaBBox(userData, step)
  if (!userBBox) return 0

  const userCenterX = (userBBox.minX + userBBox.maxX) / 2
  const userCenterY = (userBBox.minY + userBBox.maxY) / 2
  const userBoxW = Math.max(1, userBBox.maxX - userBBox.minX)
  const userBoxH = Math.max(1, userBBox.maxY - userBBox.minY)

  const mat = getMaterial()
  const img = await loadImage(mat.src)
  const refCanvas = document.createElement("canvas")
  refCanvas.width = w
  refCanvas.height = h
  const refCtx = refCanvas.getContext("2d")
  if (!refCtx) return 0

  refCtx.clearRect(0, 0, w, h)
  const base = 0.6 * Math.min(w, h)
  const baseScale = base / 512
  const baseW = 512 * baseScale
  const baseH = 512 * baseScale
  const scaleToUser = 0.92 * Math.min(userBoxW / baseW, userBoxH / baseH)
  const drawW = baseW * scaleToUser
  const drawH = baseH * scaleToUser
  const dx = userCenterX - drawW / 2
  const dy = userCenterY - drawH / 2
  refCtx.drawImage(img, dx, dy, drawW, drawH)

  const refData = refCtx.getImageData(0, 0, w, h)
  return overlapScore(userData, refData, step)
}

function setDifficulty(level) {
  state.difficulty = level
  state.materialIndex = 0
  const buttons = Array.from(els.difficultySeg.querySelectorAll(".segItem"))
  for (const btn of buttons) btn.classList.toggle("isActive", btn.dataset.level === level)
  setMaterial(0)
}

function setMaterial(index) {
  const list = materials[state.difficulty] || materials.easy
  state.materialIndex = ((index % list.length) + list.length) % list.length
  const current = list[state.materialIndex]
  els.materialImage.src = current.src
  els.materialName.textContent = current.name
  els.materialDifficultyTag.textContent = current.tag
  clearDrawing()
}

function togglePopover(popover, shouldShow) {
  const isHidden = popover.classList.contains("hidden")
  const show = typeof shouldShow === "boolean" ? shouldShow : isHidden
  popover.classList.toggle("hidden", !show)
}

function closeAllPopovers() {
  els.colorPopover.classList.add("hidden")
  els.eraserPopover.classList.add("hidden")
}

function initPalette() {
  els.colorSwatches.innerHTML = ""
  for (const color of palette) {
    const sw = document.createElement("button")
    sw.type = "button"
    sw.className = "swatch"
    sw.style.background = color
    sw.setAttribute("aria-label", `选择颜色 ${color}`)
    sw.addEventListener("click", () => {
      state.brush.color = color
      setTool("pen")
      for (const node of els.colorSwatches.querySelectorAll(".swatch")) node.classList.remove("isSelected")
      sw.classList.add("isSelected")
      togglePopover(els.colorPopover, false)
    })
    if (color.toLowerCase() === state.brush.color.toLowerCase()) sw.classList.add("isSelected")
    els.colorSwatches.appendChild(sw)
  }
}

function initLayoutEvents() {
  window.addEventListener("resize", setFrameScale)

  document.addEventListener("pointerdown", (e) => {
    const target = e.target
    if (!(target instanceof HTMLElement)) return
    if (target.closest(".popover")) return
    if (target.closest("#colorBtn")) return
    if (target.closest("#eraserBtn")) return
    closeAllPopovers()
  })

  document.addEventListener("keydown", (e) => {
    if (e.key !== "Escape") return
    closeAllPopovers()
    hideExitModal()
    hideSettings()
    hideScoreOverlay()
    stopAllFx()
    if (state.mode !== "draw") setMode("draw")
  })

  els.prevMaterial.addEventListener("click", () => setMaterial(state.materialIndex - 1))
  els.nextMaterial.addEventListener("click", () => setMaterial(state.materialIndex + 1))

  els.difficultySeg.addEventListener("click", (e) => {
    const target = e.target
    if (!(target instanceof HTMLElement)) return
    const level = target.dataset.level
    if (!level) return
    setDifficulty(level)
  })

  els.colorBtn.addEventListener("click", () => {
    togglePopover(els.colorPopover)
    els.eraserPopover.classList.add("hidden")
    setTool("pen")
  })

  els.eraserBtn.addEventListener("click", () => {
    togglePopover(els.eraserPopover)
    els.colorPopover.classList.add("hidden")
    setTool("eraser")
  })

  els.eraserSizes.addEventListener("click", (e) => {
    const target = e.target
    if (!(target instanceof HTMLElement)) return
    const size = Number(target.dataset.size)
    if (!Number.isFinite(size)) return
    state.eraser.size = size
    for (const node of els.eraserSizes.querySelectorAll(".segItem")) node.classList.remove("isActive")
    target.classList.add("isActive")
  })

  els.clearBtn.addEventListener("click", () => {
    clearDrawing()
    togglePopover(els.eraserPopover, false)
  })

  els.drawerClearBtn.addEventListener("click", () => {
    clearDrawing()
  })

  els.gridToggle.addEventListener("change", () => {
    state.gridEnabled = els.gridToggle.checked
    drawGrid()
  })

  els.drawCanvas.addEventListener("pointerdown", onPointerDown)
  els.drawCanvas.addEventListener("pointermove", onPointerMove)
  els.drawCanvas.addEventListener("pointerup", endPointer)
  els.drawCanvas.addEventListener("pointercancel", endPointer)

  els.settingsBtn.addEventListener("click", () => {
    closeAllPopovers()
    hideExitModal()
    hideScoreOverlay()
    stopAllFx()
    showSettings()
  })

  els.closeSettings.addEventListener("click", () => {
    hideSettings()
  })

  els.exitBtn.addEventListener("click", () => {
    closeAllPopovers()
    hideSettings()
    hideScoreOverlay()
    stopAllFx()
    showExitModal()
  })

  els.cancelExit.addEventListener("click", () => hideExitModal())
  els.confirmExit.addEventListener("click", () => {
    hideExitModal()
    hideSettings()
    hideScoreOverlay()
    stopAllFx()
    clearDrawing()
    setMode("draw")
    els.statusToast.textContent = "已退出练习"
    els.statusToast.classList.remove("hidden")
    window.setTimeout(() => {
      if (state.mode === "draw") els.statusToast.classList.add("hidden")
      els.statusToast.textContent = "正在评分…"
    }, 900)
  })

  els.modalBackdrop.addEventListener("click", () => {
    hideExitModal()
    hideSettings()
    hideScoreOverlay()
    stopAllFx()
    if (state.mode !== "draw") setMode("draw")
  })

  els.closeScoreOverlay.addEventListener("click", (e) => {
    e.stopPropagation()
    console.log('aaa')
    hideScoreOverlay()
    stopAllFx()
    setMode("draw")
  })

  els.scoreOverlay.addEventListener("click", (e) => {
    // 只有点击蒙层背景才关闭，点击内容区域不关闭
    if (e.target !== els.scoreOverlay) return
    hideScoreOverlay()
    stopAllFx()
    setMode("draw")
  })

  els.confirmFab.addEventListener("click", async () => {
    if (els.confirmFab.disabled) return
    closeAllPopovers()
    hideExitModal()
    hideSettings()
    hideScoreOverlay()
    stopAllFx()
    setMode("scoring")
    await new Promise((r) => setTimeout(r, 280))
    const score = await computeSimilarityScore()
    setMode("result")
    if (score >= 80) await startConfetti()
    else await showCry()
    showScoreOverlay(score)
    window.__lastScore = score
  })
}

function bootstrap() {
  initPalette()
  initLayoutEvents()
  setDifficulty("easy")
  setFrameScale()
  setTool("pen")
  setConfirmEnabled()
}

bootstrap()
