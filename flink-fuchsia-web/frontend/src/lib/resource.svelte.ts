// Reactive-resource helper for the "load while shown, refresh on poll" pattern the job-detail tabs share.
// The loader re-runs whenever the reactive inputs it reads change; stale in-flight results are dropped.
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
