import { useEffect, useRef, useState, useCallback } from "react";
import { Renderer, Triangle, Program, Mesh, Texture } from "ogl";
import type { OGLRenderingContext } from "ogl";
import { gsap } from "gsap";

import "./MorphSlider.css";

export type MorphTransition = "melt" | "ripple" | "shear" | "swirl";

export interface MorphSliderItem {
  image: string;
  caption?: string;
}

const TRANSITIONS: Record<MorphTransition, number> = { melt: 0, ripple: 1, shear: 2, swirl: 3 };

const DEFAULT_ITEMS: MorphSliderItem[] = [
  {
    image:
      "https://images.unsplash.com/photo-1782977389500-dd7adad33ebe?q=80&w=1600&auto=format&fit=crop",
    caption: "One",
  },
  {
    image:
      "https://images.unsplash.com/photo-1781499455083-6ccc3beb20cd?q=80&w=1600&auto=format&fit=crop",
    caption: "Two",
  },
  {
    image:
      "https://images.unsplash.com/photo-1776394254711-4a0d7345269a?q=80&w=1600&auto=format&fit=crop",
    caption: "Three",
  },
  {
    image:
      "https://images.unsplash.com/photo-1781242629922-6f39cc3671cd?q=80&w=1600&auto=format&fit=crop",
    caption: "Four",
  },
];

const vertexShader = `
attribute vec2 position;
attribute vec2 uv;
varying vec2 vUv;
void main() {
  vUv = uv;
  gl_Position = vec4(position, 0.0, 1.0);
}
`;

const fragmentShader = `
precision highp float;

uniform sampler2D tCurrent;
uniform sampler2D tNext;
uniform vec2 uResolution;
uniform vec2 uCurrentSize;
uniform vec2 uNextSize;
uniform float uProgress;
uniform float uDir;
uniform int uMode;
uniform float uIntensity;
uniform float uScale;
uniform float uAberration;
uniform float uDrift;
uniform float uTime;
uniform float uReduce;
uniform vec2 uPointer;
uniform vec3 uOverlay;

varying vec2 vUv;

const float PI = 3.14159265359;

float hash11(float p) {
  p = fract(p * 0.1031);
  p *= p + 33.33;
  p *= p + p;
  return fract(p);
}

float hash21(vec2 p) {
  vec3 p3 = fract(vec3(p.xyx) * 0.1031);
  p3 += dot(p3, p3.yzx + 33.33);
  return fract((p3.x + p3.y) * p3.z);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  float a = hash21(i);
  float b = hash21(i + vec2(1.0, 0.0));
  float c = hash21(i + vec2(0.0, 1.0));
  float d = hash21(i + vec2(1.0, 1.0));
  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
  float v = 0.0;
  float a = 0.5;
  for (int i = 0; i < 5; i++) {
    v += a * noise(p);
    p *= 2.0;
    a *= 0.5;
  }
  return v;
}

mat2 rot(float a) {
  float s = sin(a);
  float c = cos(a);
  return mat2(c, -s, s, c);
}

vec2 coverUV(vec2 uv, vec2 res, vec2 img) {
  float rA = res.x / max(res.y, 1.0);
  float iA = img.x / max(img.y, 1.0);
  vec2 s = vec2(1.0);
  float ratio = rA / max(iA, 0.0001);
  if (ratio > 1.0) {
    s.y = 1.0 / ratio;
  } else {
    s.x = ratio;
  }
  return (uv - 0.5) * s + 0.5;
}

void main() {
  float p = clamp(uProgress, 0.0, 1.0);
  float env = sin(p * PI);

  vec2 uv = vUv;

  uv += vec2(sin(uTime * 0.25 + uv.y * 4.0), cos(uTime * 0.22 + uv.x * 4.0)) * uDrift * 0.008;
  uv = (uv - 0.5) * (1.0 - uDrift * 0.02 * sin(uTime * 0.4)) + 0.5;

  vec2 uvC = uv;
  vec2 uvN = uv;
  float m = smoothstep(0.0, 1.0, p);

  if (uReduce < 0.5) {
    if (uMode == 3) {
      vec2 c = uv - 0.5;
      float r = length(c);
      float ang = env * uIntensity * 3.5 * (1.0 - r);
      uvC = rot(ang) * c + 0.5;
      uvN = rot(-ang) * c + 0.5;
      m = smoothstep(0.0, 1.0, p);
    } else if (uMode == 1) {
      float d = distance(uv, uPointer);
      float ring = p * 1.6;
      float wave = sin((d - ring) * 30.0) * env;
      vec2 dir = normalize(uv - uPointer + 1e-4);
      vec2 disp = dir * wave * uIntensity * 0.25;
      uvC = uv + disp;
      uvN = uv + disp * 0.6;
      m = 1.0 - smoothstep(ring - 0.03, ring + 0.03, d);
    } else if (uMode == 2) {
      float slices = 14.0;
      float row = floor(uv.y * slices);
      float rnd = hash11(row);
      vec2 disp = vec2((rnd - 0.5) * env * uIntensity * 0.6, 0.0);
      uvC = uv + disp;
      uvN = uv + disp;
      float localX = uDir > 0.0 ? uv.x : 1.0 - uv.x;
      float th = p * 1.5 - 0.25 + (rnd - 0.5) * 0.25;
      m = 1.0 - smoothstep(th - 0.06, th + 0.06, localX);
    } else {
      float nn = fbm(uv * uScale + uTime * 0.03);
      float warp = fbm(uv * uScale * 1.7 - uTime * 0.02);
      vec2 g = vec2(nn, warp) - 0.5;
      uvC = uv + g * uIntensity * 0.5 * p;
      uvN = uv - g * uIntensity * 0.5 * (1.0 - p);
      m = smoothstep(nn - 0.15, nn + 0.15, p);
    }
  }

  vec2 sC = coverUV(uvC, uResolution, uCurrentSize);
  vec2 sN = coverUV(uvN, uResolution, uNextSize);

  float ca = uReduce < 0.5 ? uAberration * env * 0.03 : 0.0;

  vec3 colC = vec3(
    texture2D(tCurrent, sC + vec2(ca, 0.0)).r,
    texture2D(tCurrent, sC).g,
    texture2D(tCurrent, sC - vec2(ca, 0.0)).b
  );
  vec3 colN = vec3(
    texture2D(tNext, sN + vec2(ca, 0.0)).r,
    texture2D(tNext, sN).g,
    texture2D(tNext, sN - vec2(ca, 0.0)).b
  );

  vec3 col = mix(colC, colN, m);

  float vig = smoothstep(1.25, 0.25, length(uv - 0.5));
  col = mix(col, uOverlay, (1.0 - vig) * 0.28);

  gl_FragColor = vec4(col, 1.0);
}
`;

function makeFallbackTexture(gl: OGLRenderingContext) {
  const size = 4;
  const data = new Uint8Array(size * size * 4);
  for (let i = 0; i < size * size; i++) {
    data[i * 4] = 24;
    data[i * 4 + 1] = 24;
    data[i * 4 + 2] = 28;
    data[i * 4 + 3] = 255;
  }
  return new Texture(gl, { image: data, width: size, height: size, generateMipmaps: false });
}

function parseOverlayRgb(color: string): [number, number, number] {
  const raw = (color || "").trim();
  const rgbMatch = /^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/i.exec(raw);
  if (rgbMatch) {
    return [Number(rgbMatch[1]) / 255, Number(rgbMatch[2]) / 255, Number(rgbMatch[3]) / 255];
  }
  let h = raw.replace("#", "");
  if (h.length === 3) {
    h = h
      .split("")
      .map((c) => c + c)
      .join("");
  }
  if (!/^[0-9a-f]{6}$/i.test(h)) return [0, 0, 0];
  const n = parseInt(h, 16);
  return [((n >> 16) & 255) / 255, ((n >> 8) & 255) / 255, (n & 255) / 255];
}

interface MorphOptions {
  transition: MorphTransition;
  duration: number;
  ease: string;
  intensity: number;
  scale: number;
  aberration: number;
  drift: number;
  overlayColor: string;
  loop: boolean;
}

interface EngineArgs {
  items: MorphSliderItem[];
  startIndex: number;
  reducedMotion: boolean;
  getOptions: () => MorphOptions;
  onIndexChange: (index: number) => void;
  onTextureError?: (index: number) => void;
  /** Fired once, when the start photo's texture is on screen. */
  onReady?: () => void;
  dprCap: number;
}

class MorphEngine {
  /** Render loop runs only while something moves (see kick / loop). */
  running = false;
  /** Extra frames to draw after motion stops (lets the last state settle). */
  tailFrames = 0;
  /** Target of the in-flight transition, so a late texture can still land in it. */
  nextIndex = -1;
  loaded: boolean[] = [];
  readyFired = false;
  onReady?: () => void;
  container: HTMLElement;
  items: MorphSliderItem[];
  getOptions: () => MorphOptions;
  onIndexChange: (index: number) => void;
  onTextureError?: (index: number) => void;
  reducedMotion: boolean;
  current: number;
  animating = false;
  dragging = false;
  dragDir = 0;
  shownIndex: number;
  tween: gsap.core.Tween | null = null;
  renderer: Renderer;
  gl: OGLRenderingContext;
  canvas: HTMLCanvasElement;
  geometry: Triangle;
  textures: Texture[];
  sizes: number[][];
  program: Program;
  mesh: Mesh;
  boundContextLost: (e: Event) => void;
  resizeObserver: ResizeObserver;
  boundLoop: (t: number) => void;
  raf = 0;

  constructor(
    container: HTMLElement,
    { items, startIndex, reducedMotion, getOptions, onIndexChange, onTextureError, onReady, dprCap }: EngineArgs,
  ) {
    this.container = container;
    this.onReady = onReady;
    this.items = items;
    this.getOptions = getOptions;
    this.onIndexChange = onIndexChange;
    this.onTextureError = onTextureError;
    this.reducedMotion = reducedMotion;

    const clampedStart = items.length ? ((startIndex % items.length) + items.length) % items.length : 0;
    this.current = clampedStart;
    this.shownIndex = clampedStart;

    this.renderer = new Renderer({
      alpha: false,
      antialias: true,
      dpr: Math.min(window.devicePixelRatio || 1, dprCap),
    });
    this.gl = this.renderer.gl;
    this.gl.clearColor(0.05, 0.05, 0.06, 1);

    this.canvas = this.gl.canvas;
    this.canvas.className = "morph-slider-canvas";
    container.appendChild(this.canvas);

    this.geometry = new Triangle(this.gl);

    this.textures = this.items.map(() => makeFallbackTexture(this.gl));
    this.sizes = this.items.map(() => [1, 1]);

    const opts = this.getOptions();
    this.program = new Program(this.gl, {
      vertex: vertexShader,
      fragment: fragmentShader,
      uniforms: {
        tCurrent: { value: this.textures[this.current] },
        tNext: { value: this.textures[this.current] },
        uResolution: { value: [1, 1] },
        uCurrentSize: { value: this.sizes[this.current] },
        uNextSize: { value: this.sizes[this.current] },
        uProgress: { value: 0 },
        uDir: { value: 1 },
        uMode: { value: TRANSITIONS[opts.transition] ?? 0 },
        uIntensity: { value: opts.intensity },
        uScale: { value: opts.scale },
        uAberration: { value: opts.aberration },
        uDrift: { value: opts.drift },
        uTime: { value: 0 },
        uReduce: { value: reducedMotion ? 1 : 0 },
        uPointer: { value: [0.5, 0.5] },
        uOverlay: { value: parseOverlayRgb(opts.overlayColor) },
      },
    });

    this.mesh = new Mesh(this.gl, { geometry: this.geometry, program: this.program });

    this.boundContextLost = this.onContextLost.bind(this);
    this.canvas.addEventListener("webglcontextlost", this.boundContextLost, false);

    this.resizeObserver = new ResizeObserver(() => this.resize());
    this.resizeObserver.observe(container);
    this.resize();

    this.boundLoop = this.loop.bind(this);
    this.loadTextures();
    this.kick(2);
  }

  /**
   * Start (or extend) the render loop. Idle galleries draw nothing: the old
   * loop redrew the full-size photo at 60 fps for as long as the page was
   * open, which kept the GPU busy and made the whole listing page feel heavy.
   */
  kick(frames = 1) {
    this.tailFrames = Math.max(this.tailFrames, frames);
    if (this.running) return;
    this.running = true;
    this.raf = requestAnimationFrame(this.boundLoop);
  }

  loadTextures() {
    const n = this.items.length;
    this.loaded = this.items.map(() => false);
    // Current photo first (it is what the visitor is looking at), then the
    // neighbours a click or swipe reaches next, then the rest — two at a time,
    // so the first texture never queues behind four others.
    const order: number[] = [this.current];
    for (let step = 1; order.length < n; step += 1) {
      const fwd = this.wrap(this.current + step);
      const back = this.wrap(this.current - step);
      if (!order.includes(fwd)) order.push(fwd);
      if (order.length < n && !order.includes(back)) order.push(back);
    }
    let cursor = 0;
    let inFlight = 0;
    const pump = () => {
      while (inFlight < 2 && cursor < order.length) {
        const index = order[cursor];
        cursor += 1;
        inFlight += 1;
        this.loadTexture(index, () => {
          inFlight -= 1;
          pump();
        });
      }
    };
    pump();
  }

  loadTexture(index: number, done: () => void) {
    const item = this.items[index];
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.decoding = "async";
    img.src = item.image;
    img.onload = () => {
      if (this.destroyed) return;
      const texture = new Texture(this.gl, { generateMipmaps: false });
      texture.image = img;
      this.textures[index] = texture;
      this.loaded[index] = true;
      this.sizes[index] = [img.naturalWidth || 1, img.naturalHeight || 1];
      if (index === this.current) {
        this.program.uniforms.tCurrent.value = texture;
        this.program.uniforms.uCurrentSize.value = this.sizes[index];
      }
      // A transition that started before this photo arrived morphs into it
      // as soon as it lands, instead of finishing on the dark placeholder.
      if (index === this.nextIndex) {
        this.program.uniforms.tNext.value = texture;
        this.program.uniforms.uNextSize.value = this.sizes[index];
      }
      this.kick(2);
      if (index === this.current && !this.readyFired) {
        this.readyFired = true;
        // Wait for the frame that actually shows the texture.
        requestAnimationFrame(() => requestAnimationFrame(() => this.onReady?.()));
      }
      done();
    };
    // WebGL textures need CORS (Access-Control-Allow-Origin) from the image
    // host. Sources that don't send it (ikman, Riyasewana, …) fail here —
    // the slide stays on the dark fallback texture. Callers use this to
    // fall back to the plain <img> carousel instead of showing black.
    img.onerror = () => {
      if (!this.destroyed) this.onTextureError?.(index);
      done();
    };
  }

  resize() {
    const rect = this.container.getBoundingClientRect();
    const w = Math.max(rect.width, 1);
    const h = Math.max(rect.height, 1);
    this.renderer.setSize(w, h);
    this.program.uniforms.uResolution.value = [this.gl.canvas.width, this.gl.canvas.height];
    this.renderer.render({ scene: this.mesh });
  }

  syncOptions() {
    const opts = this.getOptions();
    this.program.uniforms.uMode.value = TRANSITIONS[opts.transition] ?? 0;
    this.program.uniforms.uIntensity.value = opts.intensity;
    this.program.uniforms.uScale.value = opts.scale;
    this.program.uniforms.uAberration.value = opts.aberration;
    this.program.uniforms.uDrift.value = opts.drift;
    this.program.uniforms.uOverlay.value = parseOverlayRgb(opts.overlayColor);
  }

  loop(t: number) {
    this.program.uniforms.uTime.value = t * 0.001;
    if (!this.dragging && !this.animating) this.syncOptions();
    this.renderer.render({ scene: this.mesh });
    // Keep drawing only while the picture can change: a transition, a drag,
    // or a drifting idle effect. Otherwise stop after the settle frames.
    const drifting = !this.reducedMotion && (this.getOptions().drift ?? 0) > 0;
    if (this.animating || this.dragging || drifting) {
      this.tailFrames = Math.max(this.tailFrames, 2);
    } else {
      this.tailFrames -= 1;
    }
    if (this.tailFrames > 0) {
      this.raf = requestAnimationFrame(this.boundLoop);
    } else {
      this.running = false;
    }
  }

  wrap(i: number) {
    const n = this.items.length;
    return ((i % n) + n) % n;
  }

  prepareNext(dir: number) {
    const target = this.wrap(this.current + dir);
    this.nextIndex = target;
    this.program.uniforms.tCurrent.value = this.textures[this.current];
    this.program.uniforms.uCurrentSize.value = this.sizes[this.current];
    this.program.uniforms.tNext.value = this.textures[target];
    this.program.uniforms.uNextSize.value = this.sizes[target];
    this.program.uniforms.uDir.value = dir;
    return target;
  }

  goTo(dir: number) {
    if (this.animating || this.dragging || this.items.length < 2) return;
    const opts = this.getOptions();
    if (!opts.loop) {
      const raw = this.current + dir;
      if (raw < 0 || raw > this.items.length - 1) return;
    }
    this.syncOptions();
    const target = this.prepareNext(dir);
    this.animating = true;
    this.kick(2);
    this.announce(target);
    const duration = this.reducedMotion ? Math.min(opts.duration, 0.4) : opts.duration;
    this.tween = gsap.fromTo(
      this.program.uniforms.uProgress,
      { value: 0 },
      {
        value: 1,
        duration,
        ease: opts.ease,
        onComplete: () => this.commit(target),
      },
    );
  }

  goToIndex(rawTarget: number) {
    if (this.dragging || this.items.length < 2) return;
    const opts = this.getOptions();
    const target = opts.loop
      ? this.wrap(rawTarget)
      : Math.max(0, Math.min(this.items.length - 1, rawTarget));
    if (target === this.current && !this.animating) {
      this.announce(target);
      return;
    }
    if (this.tween) {
      this.tween.kill();
      this.tween = null;
      this.current = this.shownIndex;
      this.program.uniforms.uProgress.value = 0;
      this.animating = false;
      if (target === this.current) {
        this.program.uniforms.tCurrent.value = this.textures[this.current];
        this.program.uniforms.uCurrentSize.value = this.sizes[this.current];
        this.kick(2);
        this.announce(target);
        return;
      }
    }
    this.syncOptions();
    const dir = target >= this.current ? 1 : -1;
    this.program.uniforms.tCurrent.value = this.textures[this.current];
    this.program.uniforms.uCurrentSize.value = this.sizes[this.current];
    this.program.uniforms.tNext.value = this.textures[target];
    this.program.uniforms.uNextSize.value = this.sizes[target];
    this.program.uniforms.uDir.value = dir;
    this.nextIndex = target;
    this.animating = true;
    this.kick(2);
    this.announce(target);
    const duration = this.reducedMotion ? Math.min(opts.duration, 0.4) : opts.duration;
    this.tween = gsap.fromTo(
      this.program.uniforms.uProgress,
      { value: 0 },
      {
        value: 1,
        duration,
        ease: opts.ease,
        onComplete: () => this.commit(target),
      },
    );
  }

  announce(index: number) {
    if (index === this.shownIndex) return;
    this.shownIndex = index;
    if (this.onIndexChange) this.onIndexChange(index);
  }

  commit(target: number) {
    this.current = target;
    this.program.uniforms.tCurrent.value = this.textures[target];
    this.program.uniforms.uCurrentSize.value = this.sizes[target];
    this.program.uniforms.uProgress.value = 0;
    this.animating = false;
    this.tween = null;
    this.nextIndex = -1;
    this.kick(2);
    this.announce(target);
  }

  next() {
    this.goTo(1);
  }

  prev() {
    this.goTo(-1);
  }

  setPointer(x: number, y: number) {
    this.program.uniforms.uPointer.value = [x, y];
    if (this.dragging) this.kick();
  }

  beginDrag() {
    if (this.animating || this.items.length < 2) return false;
    this.dragging = true;
    this.dragDir = 0;
    this.syncOptions();
    this.kick(2);
    return true;
  }

  drag(ndx: number) {
    if (!this.dragging) return;
    const opts = this.getOptions();
    const dir = ndx < 0 ? 1 : -1;
    if (!opts.loop) {
      const raw = this.current + dir;
      if (raw < 0 || raw > this.items.length - 1) {
        this.program.uniforms.uProgress.value = 0;
        return;
      }
    }
    if (dir !== this.dragDir) {
      this.dragDir = dir;
      this.prepareNext(dir);
    }
    const progress = Math.min(Math.abs(ndx), 1);
    this.program.uniforms.uProgress.value = progress;
    this.announce(progress > 0.5 ? this.wrap(this.current + dir) : this.current);
  }

  endDrag() {
    if (!this.dragging) return;
    this.dragging = false;
    const p = this.program.uniforms.uProgress.value as number;
    if (this.dragDir === 0) return;
    const target = this.wrap(this.current + this.dragDir);
    const duration = this.reducedMotion ? 0.3 : 0.5;
    this.animating = true;
    if (p > 0.4) {
      this.announce(target);
      this.tween = gsap.to(this.program.uniforms.uProgress, {
        value: 1,
        duration,
        ease: "power2.out",
        onComplete: () => this.commit(target),
      });
    } else {
      this.announce(this.current);
      this.tween = gsap.to(this.program.uniforms.uProgress, {
        value: 0,
        duration,
        ease: "power2.out",
        onComplete: () => {
          this.animating = false;
          this.tween = null;
          this.nextIndex = -1;
          this.kick(2);
        },
      });
    }
  }

  onContextLost(e: Event) {
    e.preventDefault();
    cancelAnimationFrame(this.raf);
    this.running = false;
  }

  destroyed = false;

  destroy() {
    this.destroyed = true;
    cancelAnimationFrame(this.raf);
    this.running = false;
    if (this.tween) this.tween.kill();
    this.resizeObserver.disconnect();
    this.canvas.removeEventListener("webglcontextlost", this.boundContextLost);
    this.textures.forEach((tex) => {
      if (tex && tex.texture) this.gl.deleteTexture(tex.texture);
    });
    if (this.program && this.program.program) this.gl.deleteProgram(this.program.program);
    const ext = this.gl.getExtension("WEBGL_lose_context");
    if (ext) ext.loseContext();
    if (this.canvas.parentNode) this.canvas.parentNode.removeChild(this.canvas);
  }
}

export interface MorphSliderLabels {
  region?: string;
  prev?: string;
  next?: string;
  slides?: string;
  /** Template containing `{n}` for 1-based slide index. */
  slide?: string;
}

export interface MorphSliderProps {
  items?: MorphSliderItem[];
  startIndex?: number;
  transition?: MorphTransition;
  duration?: number;
  ease?: string;
  intensity?: number;
  scale?: number;
  aberration?: number;
  drift?: number;
  autoplay?: boolean;
  autoplayDelay?: number;
  loop?: boolean;
  radius?: number;
  overlayColor?: string;
  showCaptions?: boolean;
  showControls?: boolean;
  showIndicators?: boolean;
  labels?: MorphSliderLabels;
  className?: string;
  /** Fired when the shown slide changes — lets a parent sync thumbnails, a counter or a lightbox. Not in the upstream React Bits API; additive only. */
  onIndexChange?: (index: number) => void;
  /** Fired per image that fails to load as a WebGL texture (usually missing CORS from the image host). Lets a parent fall back to a plain <img> carousel. Additive only. */
  onTextureError?: (index: number) => void;
  /** Fired once the start photo is drawn, so a parent can drop its stand-in <img>. */
  onReady?: () => void;
}

export default function MorphSlider({
  items = DEFAULT_ITEMS,
  startIndex = 0,
  transition = "melt",
  duration = 1.1,
  ease = "power2.inOut",
  intensity = 0.55,
  scale = 2.4,
  aberration = 0.35,
  drift = 0.4,
  autoplay = false,
  autoplayDelay = 4,
  loop = true,
  radius = 16,
  overlayColor = "rgb(0, 0, 0)",
  showCaptions = true,
  showControls = true,
  showIndicators = true,
  labels,
  className = "",
  onIndexChange,
  onTextureError,
  onReady,
  ...props
}: MorphSliderProps & React.HTMLAttributes<HTMLDivElement>) {
  const sliderRef = useRef<HTMLDivElement | null>(null);
  const containerRef = useRef<HTMLDivElement | null>(null);
  const engineRef = useRef<MorphEngine | null>(null);
  const [index, setIndex] = useState(startIndex);
  const [hovering, setHovering] = useState(false);

  const optsRef = useRef<MorphOptions>();
  optsRef.current = { transition, duration, ease, intensity, scale, aberration, drift, overlayColor, loop };

  const initialStartRef = useRef(startIndex);
  initialStartRef.current = startIndex;

  const indexChangeRef = useRef(onIndexChange);
  indexChangeRef.current = onIndexChange;
  const textureErrorRef = useRef(onTextureError);
  textureErrorRef.current = onTextureError;
  const readyRef = useRef(onReady);
  readyRef.current = onReady;

  useEffect(() => {
    if (!containerRef.current) return undefined;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const initialStart = initialStartRef.current;

    let engine: MorphEngine;
    try {
      engine = new MorphEngine(containerRef.current, {
        items,
        startIndex: initialStart,
        reducedMotion,
        dprCap: 2,
        getOptions: () => optsRef.current as MorphOptions,
        onIndexChange: (i) => {
          setIndex(i);
          indexChangeRef.current?.(i);
        },
        onTextureError: (i) => textureErrorRef.current?.(i),
        onReady: () => readyRef.current?.(),
      });
    } catch {
      // No WebGL on this device/browser (old phone, in-app webview, context
      // disabled): fall back to the plain carousel instead of crashing the
      // gallery. -1 marks an engine failure, not a single bad photo.
      textureErrorRef.current?.(-1);
      return undefined;
    }
    engineRef.current = engine;
    setIndex(engine.current);

    return () => {
      engine.destroy();
      engineRef.current = null;
    };
  }, [items]);

  useEffect(() => {
    const engine = engineRef.current;
    if (!engine) return;
    if (engine.current === startIndex && engine.shownIndex === startIndex && !engine.animating) {
      return;
    }
    engine.goToIndex(startIndex);
  }, [startIndex]);

  const handleNext = useCallback(() => engineRef.current?.next(), []);
  const handlePrev = useCallback(() => engineRef.current?.prev(), []);

  useEffect(() => {
    if (!autoplay || hovering) return undefined;
    const id = setTimeout(() => engineRef.current?.next(), Math.max(autoplayDelay, 1) * 1000);
    return () => clearTimeout(id);
  }, [autoplay, autoplayDelay, hovering, index]);

  useEffect(() => {
    const el = containerRef.current;
    if (!el) return undefined;
    let startX = 0;
    let width = 1;
    let active = false;

    const onDown = (e: PointerEvent) => {
      const rect = el.getBoundingClientRect();
      width = rect.width || 1;
      startX = e.clientX;
      const px = (e.clientX - rect.left) / rect.width;
      const py = (e.clientY - rect.top) / rect.height;
      engineRef.current?.setPointer(px, 1 - py);
      active = engineRef.current?.beginDrag() ?? false;
      if (active && el.setPointerCapture) {
        try {
          el.setPointerCapture(e.pointerId);
        } catch {
          /* pointer already released */
        }
      }
    };
    const onMove = (e: PointerEvent) => {
      if (!active) return;
      const ndx = (e.clientX - startX) / width;
      engineRef.current?.drag(ndx);
    };
    const onUp = () => {
      if (!active) return;
      active = false;
      engineRef.current?.endDrag();
    };

    el.addEventListener("pointerdown", onDown);
    el.addEventListener("pointermove", onMove);
    el.addEventListener("pointerup", onUp);
    el.addEventListener("pointercancel", onUp);

    return () => {
      el.removeEventListener("pointerdown", onDown);
      el.removeEventListener("pointermove", onMove);
      el.removeEventListener("pointerup", onUp);
      el.removeEventListener("pointercancel", onUp);
    };
  }, []);

  useEffect(() => {
    const root = sliderRef.current;
    if (!root) return undefined;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.defaultPrevented || e.altKey || e.ctrlKey || e.metaKey || e.shiftKey) return;
      if (e.key === "ArrowRight") {
        e.preventDefault();
        handleNext();
      } else if (e.key === "ArrowLeft") {
        e.preventDefault();
        handlePrev();
      }
    };
    root.addEventListener("keydown", onKeyDown);
    return () => root.removeEventListener("keydown", onKeyDown);
  }, [handleNext, handlePrev]);

  const hasCaptions = items.some((item) => item.caption);

  return (
    <div
      ref={sliderRef}
      role="region"
      aria-roledescription="carousel"
      aria-label={labels?.region ?? "Image morph slider"}
      className={`morph-slider ${className}`.trim()}
      style={
        {
          borderRadius: `${radius}px`,
          "--ms-swap": `${(duration * 0.66).toFixed(3)}s`,
          "--ms-dot": `${(duration * 0.45).toFixed(3)}s`,
        } as React.CSSProperties
      }
      onMouseEnter={() => setHovering(true)}
      onMouseLeave={() => setHovering(false)}
      {...props}
    >
      <div ref={containerRef} className="morph-slider-stage" />

      {showCaptions && hasCaptions && (
        <div className="morph-slider-caption" aria-live="polite">
          {items.map((item, i) =>
            item.caption ? (
              <span
                key={i}
                aria-hidden={i === index ? undefined : true}
                className={`morph-slider-caption-text ${i === index ? "is-active" : ""}`}
              >
                {item.caption}
              </span>
            ) : null,
          )}
        </div>
      )}

      {showControls && (
        <div className="morph-slider-controls">
          <button
            type="button"
            className="morph-slider-btn"
            aria-label={labels?.prev ?? "Previous slide"}
            onClick={handlePrev}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
              <path
                d="M15 5l-7 7 7 7"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </button>
          <button
            type="button"
            className="morph-slider-btn"
            aria-label={labels?.next ?? "Next slide"}
            onClick={handleNext}
          >
            <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
              <path
                d="M9 5l7 7-7 7"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </button>
        </div>
      )}

      {showIndicators && (
        <div className="morph-slider-indicators" role="tablist" aria-label={labels?.slides ?? "Slides"}>
          {items.map((_, i) => {
            const slideLabel = (labels?.slide ?? "Go to slide {n}").replace("{n}", String(i + 1));
            return (
              <button
                key={i}
                type="button"
                role="tab"
                aria-selected={i === index}
                aria-label={slideLabel}
                className={`morph-slider-dot ${i === index ? "is-active" : ""}`}
                onClick={() => engineRef.current?.goToIndex(i)}
              />
            );
          })}
        </div>
      )}
    </div>
  );
}
