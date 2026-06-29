<script lang="ts" module>
  let uid = 0;
</script>

<script lang="ts">
  // Renders a real sample history (magnitude-normalised against the window max, so the line
  // height tracks actual throughput level). Steady flow reads as a steady line; bursts show.
  let {
    values = [],
    color = "var(--ink-3)",
    fill = false,
    width = 120,
    height = 30,
  }: {
    values?: number[];
    color?: string;
    fill?: boolean;
    width?: number;
    height?: number;
  } = $props();

  const gid = `spark-${uid++}`;

  const d = $derived.by(() => {
    const pad = 2;
    const w = width - pad * 2;
    const h = height - pad * 2;
    const vals = values.length ? values : [0];
    const max = Math.max(...vals, 1);
    const n = vals.length;
    const pts: [number, number][] = vals.map((v, i) => {
      const x = pad + (n <= 1 ? w : (i / (n - 1)) * w);
      const y = pad + (1 - Math.max(0, v) / max) * h;
      return [x, y];
    });
    if (pts.length === 1) pts.unshift([pad, pts[0][1]]);
    const line = pts.map(([x, y], i) => `${i ? "L" : "M"}${x.toFixed(1)} ${y.toFixed(1)}`).join(" ");
    const area = `${line} L${pad + w} ${height - pad} L${pad} ${height - pad} Z`;
    return { line, area };
  });
</script>

<svg {width} {height} viewBox="0 0 {width} {height}" preserveAspectRatio="none" aria-hidden="true">
  {#if fill}
    <defs>
      <linearGradient id={gid} x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color={color} stop-opacity="0.18" />
        <stop offset="100%" stop-color={color} stop-opacity="0" />
      </linearGradient>
    </defs>
    <path d={d.area} fill="url(#{gid})" />
  {/if}
  <path d={d.line} fill="none" stroke={color} stroke-width="1.5" stroke-linejoin="round" stroke-linecap="round" />
</svg>
