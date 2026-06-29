// Shareable deep links encoded in the hash as #/<section>[/<job>[/<tab>]]. App owns section + job; the
// job-detail tab lives here so App's URL writer and JobDetail share it without prop threading.
export const nav = $state<{ tab: string | null }>({ tab: null });

/** Parse the location hash into its parts. Missing pieces are null; section defaults to "jobs". */
export function parseHash(): { section: string; job: string | null; tab: string | null } {
  const parts = location.hash
    .replace(/^#\/?/, "")
    .split("/")
    .filter(Boolean)
    .map(decodeURIComponent);
  return { section: parts[0] || "jobs", job: parts[1] ?? null, tab: parts[2] ?? null };
}

/** Build the hash for a view. Job/tab are only meaningful (and only emitted) under the jobs section. */
export function buildHash(section: string, job: string | null, tab: string | null): string {
  const segs = [section];
  if (section === "jobs" && job) {
    segs.push(job);
    if (tab) segs.push(tab);
  }
  return "#/" + segs.map(encodeURIComponent).join("/");
}
