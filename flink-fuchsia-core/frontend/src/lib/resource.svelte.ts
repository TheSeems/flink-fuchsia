// A tiny reactive-resource helper for the "load this while shown, refresh on poll" pattern the job-detail
// tabs share. Call it during component init with a loader that reads the reactive inputs it depends on
// (e.g. `job.id`); the loader re-runs whenever those change, and a stale in-flight result is dropped.
export function polled<T>(load: () => Promise<T>): { readonly current: T | null } {
  const box = $state<{ current: T | null }>({ current: null });
  $effect(() => {
    let alive = true;
    load()
      .then((v) => {
        if (alive) box.current = v;
      })
      .catch(() => {});
    return () => {
      alive = false;
    };
  });
  return box;
}
