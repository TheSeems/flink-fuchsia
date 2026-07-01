// Shared, reactive UI preferences (auto-refresh + theme + UI scale), read/written from any component.
function initialDark(): boolean {
  try {
    return localStorage.getItem("fuchsia-theme") === "dark";
  } catch {
    return false;
  }
}

// Whole-UI zoom. Defaults a step up from browser 100% — the dense default read as tiny on hi-dpi.
export const SCALE_MIN = 0.8;
export const SCALE_MAX = 1.8;
export const SCALE_STEP = 0.05;
export const SCALE_DEFAULT = 1.2;

function clampScale(v: number): number {
  return Math.min(SCALE_MAX, Math.max(SCALE_MIN, Math.round(v / SCALE_STEP) * SCALE_STEP));
}
function initialScale(): number {
  try {
    const v = parseFloat(localStorage.getItem("fuchsia-scale") ?? "");
    return Number.isFinite(v) ? clampScale(v) : SCALE_DEFAULT;
  } catch {
    return SCALE_DEFAULT;
  }
}

export const settings = $state({
  paused: false,
  intervalMs: 2500,
  dark: initialDark(),
  scale: initialScale(),
});

/** Nudge the UI scale by a step (or any delta), clamped + snapped to the step grid. */
export function nudgeScale(delta: number): void {
  settings.scale = clampScale(settings.scale + delta);
}

/**
 * Reflect theme + scale onto the document and persist them. Call once during app init (it registers
 * the backing $effects). `zoom` scales the whole app uniformly; drag math elsewhere divides pointer
 * deltas by it to stay 1:1.
 */
export function applyAppearance(): void {
  $effect(() => {
    document.documentElement.dataset.theme = settings.dark ? "dark" : "light";
    try {
      localStorage.setItem("fuchsia-theme", settings.dark ? "dark" : "light");
    } catch {
      /* ignore */
    }
  });
  $effect(() => {
    document.documentElement.style.setProperty("zoom", String(settings.scale));
    try {
      localStorage.setItem("fuchsia-scale", String(settings.scale));
    } catch {
      /* ignore */
    }
  });
}

export const REFRESH_OPTIONS = [
  { label: "1s", ms: 1000 },
  { label: "2.5s", ms: 2500 },
  { label: "5s", ms: 5000 },
  { label: "10s", ms: 10000 },
];
