<script lang="ts">
  import type { Vertex } from "../lib/types";
  import { compact } from "../lib/format";
  import { statusColor as flinkStatusColor } from "../lib/status";
  import { series } from "../lib/history.svelte";
  import { settings } from "../lib/settings.svelte";
  import Sparkline from "./Sparkline.svelte";

  let {
    vertices,
    jobId,
    selected = null,
    onselect,
  }: { vertices: Vertex[]; jobId: string; selected?: string | null; onselect?: (id: string) => void } = $props();

  const COL_W = 232;
  const NODE_W = 184;
  const NODE_H = 108;
  const ROW_GAP = 26;
  const MARGIN = 22;

  const base = $derived.by(() => {
    const n = vertices.length;
    const layer = new Array(n).fill(0);
    for (let pass = 0; pass < n; pass++) {
      let changed = false;
      for (let i = 0; i < n; i++)
        for (const dn of vertices[i].downstream)
          if (layer[dn] < layer[i] + 1) {
            layer[dn] = layer[i] + 1;
            changed = true;
          }
      if (!changed) break;
    }
    const byLayer = new Map<number, number[]>();
    for (let i = 0; i < n; i++) {
      if (!byLayer.has(layer[i])) byLayer.set(layer[i], []);
      byLayer.get(layer[i])!.push(i);
    }
    const maxRows = Math.max(...[...byLayer.values()].map((v) => v.length));
    const height = MARGIN * 2 + maxRows * NODE_H + (maxRows - 1) * ROW_GAP;
    const layers = Math.max(...layer) + 1;
    const width = MARGIN * 2 + (layers - 1) * COL_W + NODE_W;
    const pos = new Array(n);
    for (const [l, idxs] of byLayer) {
      const colH = idxs.length * NODE_H + (idxs.length - 1) * ROW_GAP;
      const startY = (height - colH) / 2;
      idxs.forEach((i, k) => {
        pos[i] = { x: MARGIN + l * COL_W, y: startY + k * (NODE_H + ROW_GAP) };
      });
    }
    const maxVol = Math.max(1, ...vertices.map((v) => v.recordsOutPerSec));
    return { pos, width, height, maxVol };
  });

  // Interactive transform + per-node drag offsets
  let cw = $state(0);
  let ch = $state(0);
  let zoom = $state(1);
  let panX = $state(0);
  let panY = $state(0);
  let offsets = $state<Record<number, { dx: number; dy: number }>>({});
  let drag = $state<null | { kind: "pan" | "node"; i?: number; sx: number; sy: number; ox: number; oy: number; moved: boolean }>(null);

  function eff(i: number) {
    const o = offsets[i];
    return { x: base.pos[i].x + (o?.dx ?? 0), y: base.pos[i].y + (o?.dy ?? 0) };
  }

  function fit() {
    if (!cw || !ch) return;
    const pad = 48;
    const z = Math.max(0.45, Math.min((cw - pad) / base.width, (ch - pad) / base.height, 1.5));
    zoom = z;
    panX = (cw - base.width * z) / 2;
    panY = (ch - base.height * z) / 2;
    offsets = {};
  }

  // Fit exactly once per distinct job. Metric polls reassign `vertices` (same job) every couple of
  // seconds — guarding on jobId here is what stops those polls from resetting pan/zoom/drags.
  let lastFitJobId = $state("");
  $effect(() => {
    if (jobId !== lastFitJobId && cw > 0 && ch > 0) {
      lastFitJobId = jobId;
      fit();
    }
  });

  function zoomBy(factor: number, cx = cw / 2, cy = ch / 2) {
    const z2 = Math.max(0.4, Math.min(2.4, zoom * factor));
    const wx = (cx - panX) / zoom;
    const wy = (cy - panY) / zoom;
    zoom = z2;
    panX = cx - wx * z2;
    panY = cy - wy * z2;
  }
  // Whole-app `zoom` (settings.scale) makes pointer coords visual; divide by it to get layout/SVG units.
  function onwheel(e: WheelEvent) {
    e.preventDefault();
    const rect = (e.currentTarget as HTMLElement).getBoundingClientRect();
    const s = settings.scale;
    zoomBy(e.deltaY < 0 ? 1.12 : 1 / 1.12, (e.clientX - rect.left) / s, (e.clientY - rect.top) / s);
  }
  function startPan(e: PointerEvent) {
    if (e.button !== 0) return;
    drag = { kind: "pan", sx: e.clientX, sy: e.clientY, ox: panX, oy: panY, moved: false };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  }
  function startNode(e: PointerEvent, i: number) {
    e.stopPropagation();
    const o = offsets[i] ?? { dx: 0, dy: 0 };
    drag = { kind: "node", i, sx: e.clientX, sy: e.clientY, ox: o.dx, oy: o.dy, moved: false };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  }
  function onmove(e: PointerEvent) {
    if (!drag) return;
    // Convert the visual (zoomed) cursor delta to layout/SVG units so panning + node drags track 1:1.
    const dx = (e.clientX - drag.sx) / settings.scale;
    const dy = (e.clientY - drag.sy) / settings.scale;
    // A few pixels of slop separates a click (select) from a drag (move/pan).
    if (!drag.moved && Math.abs(dx) + Math.abs(dy) > 4) drag.moved = true;
    if (drag.kind === "pan") {
      panX = drag.ox + dx;
      panY = drag.oy + dy;
    } else if (drag.i !== undefined) {
      offsets = { ...offsets, [drag.i]: { dx: drag.ox + dx / zoom, dy: drag.oy + dy / zoom } };
    }
  }
  function onup() {
    // A node press that didn't turn into a drag is a click → select that operator in the list.
    if (drag?.kind === "node" && !drag.moved && drag.i !== undefined) onselect?.(vertices[drag.i].id);
    drag = null;
  }

  function statusColor(status: string): string {
    return flinkStatusColor(status);
  }
  // Two channels. The ACCENT (top bar + sparkline + flowing dots) is GREEN while the operator is
  // RUNNING — it reads as "alive/healthy". The card BACKGROUND carries the LOAD: it stays the theme
  // surface when idle and tints toward RED as the operator gets BUSY (the bottleneck) or toward GRAY as
  // it gets BACKPRESSURED (stalled by something downstream). The dots feeding a vertex pick up its load,
  // so data piling into a hot operator reddens too. Dot speed + width carry THROUGHPUT.
  const GREEN = "#52c41a"; // running — accent / healthy flow
  const RED = "#f5222d"; // busy — background reddens
  const GRAY = "#6f6f6f"; // backpressured — background grays

  function hexToRgb(h: string): number[] {
    const n = parseInt(h.slice(1), 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }
  function rgb(a: number[]): string {
    return `rgb(${a[0]}, ${a[1]}, ${a[2]})`;
  }
  const clamp01 = (x: number): number => Math.min(1, Math.max(0, x));
  function lerp(a: number[], b: number[], p: number): number[] {
    const q = clamp01(p);
    return [0, 1, 2].map((k) => Math.round(b[k] * q + a[k] * (1 - q)));
  }

  /** How loaded a running vertex is (0 idle → 1 maxed). */
  function loadAmount(v: Vertex): number {
    return v.status === "RUNNING" ? clamp01(Math.max(v.busy, v.backpressure)) : 0;
  }
  /** Which problem dominates: red for busy, gray for backpressure (status color when not running). */
  function loadHue(v: Vertex): number[] {
    if (v.status !== "RUNNING") return hexToRgb(statusColor(v.status));
    const busy = clamp01(v.busy);
    const bp = clamp01(v.backpressure);
    return lerp(hexToRgb(RED), hexToRgb(GRAY), bp / (busy + bp || 1));
  }
  /** Card background: neutral surface, tinted toward the load hue (kept ≤55% so text stays legible). */
  function nodeBg(v: Vertex): string {
    if (v.status !== "RUNNING") {
      return `color-mix(in srgb, ${statusColor(v.status)} 16%, var(--surface))`;
    }
    return `color-mix(in srgb, ${rgb(loadHue(v))} ${Math.round(loadAmount(v) * 55)}%, var(--surface))`;
  }
  /** Accent bar + sparkline: green while RUNNING (alive), else the status color. */
  function accentColor(v: Vertex): string {
    return v.status === "RUNNING" ? GREEN : statusColor(v.status);
  }
  /** Dots feeding a vertex: green flow, reddening/graying toward the target vertex's load. */
  function flowColor(v: Vertex): string {
    if (v.status !== "RUNNING") return statusColor(v.status);
    return rgb(lerp(hexToRgb(GREEN), loadHue(v), loadAmount(v)));
  }
  /** Dot speed by THROUGHPUT ratio (0..1): idle ≈ 2.6s/cycle, peak flow ≈ 0.5s. More records → faster. */
  function flowDur(ratio: number): number {
    return 2.6 - Math.min(1, Math.max(0, ratio)) * 2.1;
  }

  function edgePath(a: { x: number; y: number }, b: { x: number; y: number }): string {
    const x1 = a.x + NODE_W;
    const y1 = a.y + NODE_H / 2;
    const x2 = b.x;
    const y2 = b.y + NODE_H / 2;
    const mx = (x1 + x2) / 2;
    return `M ${x1} ${y1} C ${mx} ${y1}, ${mx} ${y2}, ${x2} ${y2}`;
  }

  const grid = $derived(22 * zoom);
</script>

<div
  class="canvas"
  class:panning={drag?.kind === "pan"}
  bind:clientWidth={cw}
  bind:clientHeight={ch}
  style="background-size: {grid}px {grid}px; background-position: {panX}px {panY}px;"
  role="application"
  aria-label="Job dataflow graph. Drag to pan, scroll to zoom, drag a node to move it."
  onpointerdown={startPan}
  onpointermove={onmove}
  onpointerup={onup}
  onpointercancel={onup}
  {onwheel}
>
  <svg width="100%" height="100%">
    <defs>
      <!-- Rounded-rect mask shared by every node, so the selection ring is clipped to the node's
           interior — it can't bleed above the accent bar (which is painted on top of it). -->
      <clipPath id="dag-node-clip"><rect width={NODE_W} height={NODE_H} rx="10" /></clipPath>
    </defs>
    <g transform="translate({panX} {panY}) scale({zoom})">
      {#each vertices as v, i}
        {#each v.downstream as dn}
          {@const ratio = v.recordsOutPerSec / Math.max(1, v.downstream.length) / base.maxVol}
          {@const w = 2 + Math.min(1, ratio) * 5}
          {@const p = edgePath(eff(i), eff(dn))}
          {@const live = v.status === "RUNNING" && vertices[dn].status === "RUNNING"}
          <path class="edge-base" d={p} style="stroke-width: {w}" />
          <path
            class="edge-flow"
            class:flowing={live}
            d={p}
            style="stroke: {flowColor(vertices[dn])}; stroke-width: {w}; animation-duration: {flowDur(ratio)}s; opacity: {live ? 0.7 + Math.min(1, ratio) * 0.3 : 0.25}"
          />
        {/each}
      {/each}

      {#each vertices as v, i}
        {@const p = eff(i)}
        <g class="node" class:selected={v.id === selected} transform="translate({p.x} {p.y})" onpointerdown={(e) => startNode(e, i)} role="button" tabindex="0">
          <rect class="box" width={NODE_W} height={NODE_H} rx="10" style="fill: {nodeBg(v)}" />
          {#if v.id === selected}
            <!-- Drawn before the accent bar so the bar caps it: the ring shows on the sides/bottom,
                 its top tucked under the accent bar. clip keeps it inside the rounded edge. -->
            <rect class="selring" width={NODE_W} height={NODE_H} rx="10" clip-path="url(#dag-node-clip)" />
          {/if}
          <rect class="accentbar" width={NODE_W} height="4" rx="2" style="fill: {accentColor(v)}" />
          <foreignObject x="0" y="4" width={NODE_W} height={NODE_H - 4}>
            <div class="nb">
              <div class="nb-top">
                <span class="nb-name" title={v.name}>{v.name}</span>
                <span class="nb-par num">p{v.parallelism}</span>
              </div>
              <Sparkline values={series(`vtx:${jobId}:${v.id}`)} color={accentColor(v)} fill width={NODE_W - 32} height={26} />
              <div class="nb-bot">
                <span class="nb-rps num">{compact(v.recordsOutPerSec)}/s</span>
                {#if v.status === "RUNNING"}
                  <span class="nb-load">
                    <span class="num">{Math.round(v.busy * 100)}% busy</span>
                    {#if v.backpressure >= 0.25}
                      <span class="num nb-bp">{Math.round(v.backpressure * 100)}% bp</span>
                    {/if}
                  </span>
                {:else}
                  <span class="nb-busy num">{v.status.charAt(0) + v.status.slice(1).toLowerCase()}</span>
                {/if}
              </div>
            </div>
          </foreignObject>
        </g>
      {/each}
    </g>
  </svg>

  <div class="controls" role="toolbar" tabindex="-1" aria-label="Graph zoom controls" onpointerdown={(e) => e.stopPropagation()}>
    <button onclick={() => zoomBy(1.18)} title="Zoom in" aria-label="Zoom in">+</button>
    <button onclick={() => zoomBy(1 / 1.18)} title="Zoom out" aria-label="Zoom out">−</button>
    <button class="reset" onclick={fit} title="Reset view — fit and undo node moves" aria-label="Reset view">
      <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
        <path d="M2.5 6V2.5H6 M14 6V2.5H10.5 M2.5 10v3.5H6 M14 10v3.5H10.5" />
      </svg>
    </button>
    <span class="zoom num">{Math.round(zoom * 100)}%</span>
  </div>
  <div class="hint">Drag to pan, scroll to zoom, drag a node to move</div>
</div>

<style>
  .canvas {
    position: relative;
    height: clamp(440px, 56vh, 660px);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
    background-color: var(--surface-2);
    background-image: radial-gradient(circle, var(--grid-dot) 1.1px, transparent 1.1px);
    cursor: grab;
    touch-action: none;
  }
  .canvas.panning {
    cursor: grabbing;
  }
  svg {
    display: block;
  }
  .edge-base {
    fill: none;
    stroke: var(--edge);
    stroke-linecap: round;
    opacity: 0.4;
  }
  .edge-flow {
    fill: none;
    stroke-linecap: round;
    stroke-dasharray: 1.5 12;
    opacity: 0.55;
  }
  .edge-flow.flowing {
    animation: flow 1.5s linear infinite;
  }
  @keyframes flow {
    to {
      stroke-dashoffset: -27;
    }
  }
  .node {
    cursor: grab;
  }
  .node:active {
    cursor: grabbing;
  }
  .box {
    fill: var(--surface);
    stroke: var(--line-strong);
    filter: drop-shadow(0 1px 2px rgba(20, 22, 26, 0.06));
  }
  .node:hover .box {
    stroke: var(--ink-3);
  }
  /* Selection is shown by an inner ring (below) rather than recoloring the box border, whose
     centered stroke would tint a hair above the accent bar. */
  /* Inner selection ring: clipped to the node, so its top edge sits under the accent bar. */
  .selring {
    fill: none;
    stroke: var(--accent);
    stroke-width: 4;
    pointer-events: none;
  }
  .nb {
    height: 100%;
    padding: 9px 14px 11px;
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 6px;
    font-family: var(--body);
    color: var(--ink);
    box-sizing: border-box;
  }
  .nb-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
  }
  .nb-name {
    font-size: 12.5px;
    font-weight: 500;
    color: inherit;
    /* Show the full vertex name, wrapping up to two lines (like Flink) instead of one ellipsised line. */
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    line-height: 1.25;
    word-break: break-word;
  }
  .nb-par {
    font-size: 11px;
    color: inherit;
    opacity: 0.6;
    flex-shrink: 0;
  }
  .nb-bot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 11px;
  }
  .nb-rps {
    color: inherit;
    opacity: 0.8;
  }
  .nb-busy {
    color: inherit;
    opacity: 0.7;
  }
  .nb-load {
    display: flex;
    align-items: center;
    gap: 7px;
  }
  .nb-load .num {
    opacity: 0.8;
  }
  .nb-bp {
    font-weight: 500;
  }
  .controls {
    position: absolute;
    right: 14px;
    bottom: 14px;
    display: flex;
    flex-direction: column;
    gap: 1px;
    background: var(--panel);
    border: 1px solid var(--line-strong);
    border-radius: 8px;
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  .controls button {
    width: 34px;
    height: 32px;
    border: none;
    background: var(--panel);
    color: var(--ink-2);
    font-size: 16px;
    cursor: pointer;
  }
  .controls button:hover {
    background: var(--sunken);
    color: var(--ink);
  }
  .controls .reset {
    display: grid;
    place-items: center;
    border-top: 1px solid var(--line);
  }
  .controls .zoom {
    font-size: 11px;
    height: 24px;
    display: grid;
    place-items: center;
    color: var(--ink-3);
    border-top: 1px solid var(--line);
    background: var(--panel);
  }
  .hint {
    position: absolute;
    left: 14px;
    bottom: 14px;
    font-size: 11px;
    color: var(--ink-3);
    background: color-mix(in srgb, var(--panel) 84%, transparent);
    padding: 4px 9px;
    border-radius: 6px;
    pointer-events: none;
  }
</style>
