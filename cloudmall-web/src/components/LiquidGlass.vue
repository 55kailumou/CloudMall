<template>
  <component
    :is="tag"
    ref="rootRef"
    class="liquid-glass"
    :class="{ 'is-hovered': isHovered, 'is-pressed': isPressed }"
    :style="rootStyle"
    @pointermove="handlePointerMove"
    @pointerleave="handlePointerLeave"
    @pointerdown="handlePointerDown"
    @pointerup="handlePointerUp"
    @pointercancel="handlePointerUp"
  >
    <svg
      class="liquid-glass__svg"
      width="0"
      height="0"
      aria-hidden="true"
      focusable="false"
    >
      <defs>
        <filter
          :id="filterId"
          x="0%"
          y="0%"
          width="100%"
          height="100%"
          color-interpolation-filters="sRGB"
        >
          <feImage
            v-if="mapDataUrl"
            :href="mapDataUrl"
            x="0"
            y="0"
            width="100%"
            height="100%"
            preserveAspectRatio="none"
            result="map"
          />

          <!-- Red channel refraction -->
          <feDisplacementMap
            in="SourceGraphic"
            in2="map"
            :scale="redScale"
            xChannelSelector="R"
            yChannelSelector="G"
            result="dispRed"
          />
          <feColorMatrix
            in="dispRed"
            type="matrix"
            values="1 0 0 0 0
                    0 0 0 0 0
                    0 0 0 0 0
                    0 0 0 1 0"
            result="red"
          />

          <!-- Green channel refraction (subtle optical chromatic dispersion) -->
          <feDisplacementMap
            in="SourceGraphic"
            in2="map"
            :scale="greenScale"
            xChannelSelector="R"
            yChannelSelector="G"
            result="dispGreen"
          />
          <feColorMatrix
            in="dispGreen"
            type="matrix"
            values="0 0 0 0 0
                    0 1 0 0 0
                    0 0 0 0 0
                    0 0 0 1 0"
            result="green"
          />

          <!-- Blue channel refraction -->
          <feDisplacementMap
            in="SourceGraphic"
            in2="map"
            :scale="blueScale"
            xChannelSelector="R"
            yChannelSelector="G"
            result="dispBlue"
          />
          <feColorMatrix
            in="dispBlue"
            type="matrix"
            values="0 0 0 0 0
                    0 0 0 0 0
                    0 0 1 0 0
                    0 0 0 1 0"
            result="blue"
          />

          <!-- Recombine RGB channels via additive screen blend -->
          <feBlend in="red" in2="green" mode="screen" result="rg" />
          <feBlend in="rg" in2="blue" mode="screen" result="recombined" />
        </filter>
      </defs>
    </svg>

    <div
      class="liquid-glass__backdrop"
      :style="backdropStyle"
      aria-hidden="true"
    />
    <div class="liquid-glass__tint" aria-hidden="true" />
    <div class="liquid-glass__specular" aria-hidden="true" />
    <div class="liquid-glass__rim" aria-hidden="true" />

    <div class="liquid-glass__content">
      <slot />
    </div>
  </component>
</template>

<script>
let instanceCounter = 0
</script>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  cornerRadius: {
    type: Number,
    default: 24
  },
  displacementScale: {
    type: Number,
    default: 52
  },
  aberrationIntensity: {
    type: Number,
    default: 1.6
  },
  blurAmount: {
    type: Number,
    default: 2.5
  },
  elasticity: {
    type: Number,
    default: 0.12
  },
  hoverScale: {
    type: Number,
    default: 1.012
  },
  tag: {
    type: String,
    default: 'div'
  }
})

instanceCounter += 1
const filterId = `liquid-glass-filter-${instanceCounter}`

const rootRef = ref(null)
const mapDataUrl = ref('')
const isHovered = ref(false)
const isPressed = ref(false)
const pointerX = ref(50)
const pointerY = ref(0)
const elasticX = ref(0)
const elasticY = ref(0)
const prefersReducedMotion = ref(false)

let resizeObserver = null
let rafId = 0
let lastRenderedWidth = 0
let lastRenderedHeight = 0
let lastRenderedRadius = -1
let motionMediaQuery = null

const redScale = computed(() => props.displacementScale)
const greenScale = computed(
  () => props.displacementScale * (1 - props.aberrationIntensity * 0.04)
)
const blueScale = computed(
  () => props.displacementScale * (1 - props.aberrationIntensity * 0.08)
)

const resolvedRadius = computed(() => {
  if (props.cornerRadius >= 999) {
    return '9999px'
  }
  return `${Math.max(0, props.cornerRadius)}px`
})

const rootStyle = computed(() => {
  const style = {
    '--lg-radius': resolvedRadius.value,
    '--mx': `${pointerX.value.toFixed(1)}%`,
    '--my': `${pointerY.value.toFixed(1)}%`
  }

  if (!prefersReducedMotion.value) {
    if (isPressed.value) {
      style.transform = `translate3d(${(elasticX.value * 0.4).toFixed(2)}px, ${(elasticY.value * 0.4).toFixed(2)}px, 0) scale(0.99)`
    } else if (isHovered.value && (props.elasticity > 0 || props.hoverScale !== 1)) {
      const targetScale = Number.isFinite(props.hoverScale) && props.hoverScale > 0 ? props.hoverScale : 1.012
      style.transform = `translate3d(${elasticX.value.toFixed(2)}px, ${elasticY.value.toFixed(2)}px, 0) scale(${targetScale.toFixed(4)})`
    }
  }

  return style
})

const backdropStyle = computed(() => {
  const blurPx = Math.max(0, props.blurAmount)
  if (!mapDataUrl.value) {
    const fallback = `blur(${Math.max(blurPx, 3)}px) saturate(165%) brightness(1.05)`
    return {
      WebkitBackdropFilter: fallback,
      backdropFilter: fallback
    }
  }

  const opticalFilter = `url(#${filterId}) blur(${blurPx}px) saturate(165%) brightness(1.05)`
  return {
    WebkitBackdropFilter: opticalFilter,
    backdropFilter: opticalFilter
  }
})

/**
 * Signed distance function for a centered rounded rectangle.
 * Returns <= 0 inside the shape, 0 on the boundary, > 0 outside.
 */
function roundedRectSdf(px, py, halfW, halfH, radius) {
  const qx = Math.abs(px) - (halfW - radius)
  const qy = Math.abs(py) - (halfH - radius)
  const ox = Math.max(qx, 0)
  const oy = Math.max(qy, 0)
  return Math.hypot(ox, oy) + Math.min(Math.max(qx, qy), 0) - radius
}

/**
 * Generates an Apple Liquid Glass style rounded-rectangle bezel lens displacement map.
 * - Center flat optical region is pure neutral rgb(128, 128, 0) so inner text stays razor-sharp.
 * - Beveled perimeter encodes smooth inward/outward normal slope in R (X) and G (Y) channels,
 *   producing realistic optical curvature & magnification as content scrolls beneath the rim.
 */
function generateDisplacementMap(containerWidth, containerHeight) {
  if (typeof document === 'undefined') return

  const width = Math.max(32, Math.round(containerWidth))
  const height = Math.max(24, Math.round(containerHeight))

  // Cap offscreen canvas resolution for instant resize updates while preserving exact aspect ratio
  const maxDim = 512
  const scaleRatio = Math.min(1, maxDim / Math.max(width, height))
  const canvasW = Math.max(24, Math.round(width * scaleRatio))
  const canvasH = Math.max(16, Math.round(height * scaleRatio))

  const effectiveRadius = Math.min(
    Math.max(0, props.cornerRadius),
    width / 2,
    height / 2
  )
  const scaledRadius = Math.min(
    effectiveRadius * scaleRatio,
    canvasW / 2,
    canvasH / 2
  )

  // Optical bezel thickness scaled to canvas coordinates
  const realBezel = Math.min(
    Math.max(16, effectiveRadius * 0.76),
    Math.min(width, height) * 0.36,
    30
  )
  const bezel = Math.max(3, realBezel * scaleRatio)

  const canvas = document.createElement('canvas')
  canvas.width = canvasW
  canvas.height = canvasH
  const ctx = canvas.getContext('2d')
  if (!ctx) return

  const imageData = ctx.createImageData(canvasW, canvasH)
  const data = imageData.data
  const halfW = canvasW / 2
  const halfH = canvasH / 2
  const eps = 1.0

  for (let y = 0; y < canvasH; y += 1) {
    const py = y + 0.5 - halfH
    for (let x = 0; x < canvasW; x += 1) {
      const px = x + 0.5 - halfW
      const idx = (y * canvasW + x) * 4

      const sdf = roundedRectSdf(px, py, halfW, halfH, scaledRadius)
      const distFromEdge = -sdf

      if (distFromEdge >= bezel) {
        // Flat central optical plateau: exact neutral rgb(128, 128, 0)
        data[idx] = 128
        data[idx + 1] = 128
        data[idx + 2] = 0
        data[idx + 3] = 255
        continue
      }

      // Smooth C1 gradient of SDF for artifact-free corner normals
      const gx =
        roundedRectSdf(px + eps, py, halfW, halfH, scaledRadius) -
        roundedRectSdf(px - eps, py, halfW, halfH, scaledRadius)
      const gy =
        roundedRectSdf(px, py + eps, halfW, halfH, scaledRadius) -
        roundedRectSdf(px, py - eps, halfW, halfH, scaledRadius)
      const gLen = Math.hypot(gx, gy) || 1
      const nx = gx / gLen
      const ny = gy / gLen

      // Normalized distance from outer rim (0 at rim -> 1 at flat interior start)
      const t = Math.max(0, Math.min(1, distFromEdge / bezel))
      // Smooth convex squircle bezel slope (zero derivative at interior seam t=1)
      const u = 1 - t
      const smoothProfile = u * u * (2.4 - 1.4 * u)
      const magnitude = Math.min(1, smoothProfile)

      // Refract inward along bezel normal for convex glass lens magnification
      const dx = -nx * magnitude
      const dy = -ny * magnitude

      data[idx] = Math.max(0, Math.min(255, Math.round(128 + dx * 127)))
      data[idx + 1] = Math.max(0, Math.min(255, Math.round(128 + dy * 127)))
      data[idx + 2] = 0
      data[idx + 3] = 255
    }
  }

  ctx.putImageData(imageData, 0, 0)
  mapDataUrl.value = canvas.toDataURL('image/png')
}

function scheduleMapUpdate(force = false) {
  if (rafId) {
    cancelAnimationFrame(rafId)
  }
  rafId = requestAnimationFrame(() => {
    rafId = 0
    const el = rootRef.value
    if (!el) return
    const rect = el.getBoundingClientRect()
    const w = Math.round(rect.width) || 320
    const h = Math.round(rect.height) || 80
    if (
      !force &&
      Math.abs(w - lastRenderedWidth) < 2 &&
      Math.abs(h - lastRenderedHeight) < 2 &&
      lastRenderedRadius === props.cornerRadius
    ) {
      return
    }
    lastRenderedWidth = w
    lastRenderedHeight = h
    lastRenderedRadius = props.cornerRadius
    generateDisplacementMap(w, h)
  })
}

function handlePointerMove(event) {
  if (prefersReducedMotion.value) return
  const el = rootRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  if (rect.width <= 0 || rect.height <= 0) return

  const relX = (event.clientX - rect.left) / rect.width
  const relY = (event.clientY - rect.top) / rect.height
  pointerX.value = Math.max(0, Math.min(100, relX * 100))
  pointerY.value = Math.max(0, Math.min(100, relY * 100))

  const strength = Math.min(Math.max(props.elasticity, 0), 0.25)
  elasticX.value = (relX - 0.5) * strength * 24
  elasticY.value = (relY - 0.5) * strength * 16
  isHovered.value = true
}

function handlePointerLeave() {
  isHovered.value = false
  isPressed.value = false
  elasticX.value = 0
  elasticY.value = 0
}

function handlePointerDown(event) {
  if (prefersReducedMotion.value) return
  if (event.target && event.target.closest?.('input, textarea, select')) return
  isPressed.value = true
}

function handlePointerUp() {
  isPressed.value = false
}

function handleMotionChange(event) {
  prefersReducedMotion.value = event.matches
  if (event.matches) {
    isHovered.value = false
    isPressed.value = false
    elasticX.value = 0
    elasticY.value = 0
  }
}

watch(
  () => props.cornerRadius,
  () => {
    scheduleMapUpdate(true)
  }
)

onMounted(() => {
  if (typeof window !== 'undefined' && window.matchMedia) {
    motionMediaQuery = window.matchMedia('(prefers-reduced-motion: reduce)')
    prefersReducedMotion.value = motionMediaQuery.matches
    motionMediaQuery.addEventListener?.('change', handleMotionChange)
  }

  const el = rootRef.value
  if (el) {
    const rect = el.getBoundingClientRect()
    const w = Math.round(rect.width) || 320
    const h = Math.round(rect.height) || 80
    lastRenderedWidth = w
    lastRenderedHeight = h
    lastRenderedRadius = props.cornerRadius
    generateDisplacementMap(w, h)

    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(() => {
        scheduleMapUpdate(false)
      })
      resizeObserver.observe(el)
    }
  }
})

onBeforeUnmount(() => {
  if (rafId) {
    cancelAnimationFrame(rafId)
  }
  resizeObserver?.disconnect()
  motionMediaQuery?.removeEventListener?.('change', handleMotionChange)
})
</script>

<style scoped>
.liquid-glass {
  position: relative;
  border-radius: var(--lg-radius, 24px);
  isolation: isolate;
  transition: transform 340ms cubic-bezier(0.22, 1, 0.36, 1);
}

.liquid-glass:active {
  transform: scale(0.99);
}

.liquid-glass__svg {
  position: absolute;
  width: 0;
  height: 0;
  pointer-events: none;
  overflow: hidden;
}

/* Layer 0: Optical SVG Displacement Refraction + Crystal Low-Blur Backdrop */
.liquid-glass__backdrop {
  position: absolute;
  inset: 0;
  z-index: 0;
  border-radius: inherit;
  pointer-events: none;
  overflow: hidden;
  -webkit-backdrop-filter: blur(3px) saturate(165%) brightness(1.05);
  backdrop-filter: blur(3px) saturate(165%) brightness(1.05);
}

/* Layer 1: Ultra-Transparent Crystal Glass Specular Sheen + Physical Edge Thickness */
.liquid-glass__tint {
  position: absolute;
  inset: 0;
  z-index: 1;
  border-radius: inherit;
  pointer-events: none;
  background: linear-gradient(
    135deg,
    rgba(255, 255, 255, 0.30) 0%,
    rgba(255, 255, 255, 0.06) 46%,
    rgba(255, 255, 255, 0.14) 100%
  );
  box-shadow:
    inset 0 2px 3px 0 rgba(255, 255, 255, 0.95),
    inset 1.5px 1.5px 2px 0 rgba(255, 255, 255, 0.78),
    inset -1.5px -2px 4px 0 rgba(15, 23, 42, 0.10),
    0 14px 36px -10px rgba(15, 23, 42, 0.14),
    0 2px 8px rgba(15, 23, 42, 0.05);
  transition:
    box-shadow 340ms cubic-bezier(0.22, 1, 0.36, 1),
    background 340ms cubic-bezier(0.22, 1, 0.36, 1);
}

.liquid-glass.is-hovered .liquid-glass__tint {
  background: linear-gradient(
    135deg,
    rgba(255, 255, 255, 0.36) 0%,
    rgba(255, 255, 255, 0.09) 46%,
    rgba(255, 255, 255, 0.18) 100%
  );
  box-shadow:
    inset 0 2.5px 4px 0 rgba(255, 255, 255, 1),
    inset 2px 2px 3px 0 rgba(255, 255, 255, 0.90),
    inset -1.5px -2px 4px 0 rgba(15, 23, 42, 0.12),
    0 18px 44px -10px rgba(15, 23, 42, 0.18),
    0 3px 10px rgba(15, 23, 42, 0.06);
}

/* Layer 1.5: Pointer-Following Liquid Specular Flow + Top Edge Reflection Boost */
.liquid-glass__specular {
  position: absolute;
  inset: 0;
  z-index: 1;
  border-radius: inherit;
  pointer-events: none;
  opacity: 0;
  background:
    linear-gradient(
      180deg,
      rgba(255, 255, 255, 0.44) 0%,
      rgba(255, 255, 255, 0.08) 24%,
      transparent 52%
    ),
    radial-gradient(
      300px circle at var(--mx, 50%) var(--my, 0%),
      rgba(255, 255, 255, 0.94) 0%,
      rgba(255, 255, 255, 0.32) 40%,
      transparent 72%
    );
  transition: opacity 340ms cubic-bezier(0.22, 1, 0.36, 1);
}

.liquid-glass.is-hovered .liquid-glass__specular {
  opacity: 0.62;
}

/* Layer 2: Directional Curved Refraction Gradient Rim (Mask-Composite Exclude) */
.liquid-glass__rim {
  position: absolute;
  inset: 0;
  z-index: 2;
  border-radius: inherit;
  padding: 1.5px;
  pointer-events: none;
  background: linear-gradient(
    135deg,
    rgba(255, 255, 255, 0.98) 0%,
    rgba(255, 255, 255, 0.72) 22%,
    rgba(15, 23, 42, 0.04) 48%,
    rgba(15, 23, 42, 0.16) 80%,
    rgba(255, 255, 255, 0.52) 100%
  );
  -webkit-mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  -webkit-mask-composite: xor;
  mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  mask-composite: exclude;
  transition: filter 340ms cubic-bezier(0.22, 1, 0.36, 1), opacity 340ms cubic-bezier(0.22, 1, 0.36, 1);
}

.liquid-glass.is-hovered .liquid-glass__rim {
  filter: brightness(1.12);
}

/* Layer 3: Crisp Foreground Content Layer */
.liquid-glass__content {
  position: relative;
  z-index: 3;
  width: 100%;
}

@media (prefers-reduced-motion: reduce) {
  .liquid-glass {
    transform: none !important;
    transition: none !important;
  }

  .liquid-glass__specular {
    display: none;
  }
}

@supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
  .liquid-glass__tint {
    background: rgba(255, 255, 255, 0.92);
  }
}
</style>
