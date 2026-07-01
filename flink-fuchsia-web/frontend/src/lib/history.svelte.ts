// Reactive ring buffers of real samples, keyed by metric (e.g. "global", `vtx:<jobId>:<vertexId>`). The
// UI pushes the live value each poll; sparklines render the accumulated history.
const MAX = 40;
const buffers = $state<Record<string, number[]>>({});

export function pushSample(key: string, value: number) {
  const cur = buffers[key];
  if (cur) {
    cur.push(value);
    if (cur.length > MAX) cur.shift();
  } else {
    buffers[key] = [value];
  }
}

export function series(key: string): number[] {
  return buffers[key] ?? [];
}

/** Drop buffers for keys no longer active (e.g. vertices of a job you've navigated away from). */
export function prune(keep: Set<string>) {
  for (const k of Object.keys(buffers)) {
    if (!keep.has(k)) delete buffers[k];
  }
}
