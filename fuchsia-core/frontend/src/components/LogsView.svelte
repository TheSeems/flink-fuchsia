<script lang="ts">
  import type { Identity } from "../lib/types";
  import { api } from "../lib/api";
  import { can } from "../lib/auth";
  import { bytes } from "../lib/format";

  let { identity }: { identity: Identity } = $props();

  const allowed = $derived(can(identity, "logs"));

  let sources = $state<{ key: string; label: string; base: string }[]>([]);
  let sourceKey = $state("jm");
  let files = $state<{ name: string; size: number }[]>([]);
  let fileName = $state("");
  let content = $state("");
  let error = $state("");
  let loading = $state(false);

  const source = $derived(sources.find((s) => s.key === sourceKey) ?? sources[0]);

  $effect(() => {
    if (!allowed) return;
    api.logSources(identity).then((s) => {
      sources = s;
      if (!s.some((x) => x.key === sourceKey)) sourceKey = s[0]?.key ?? "jm";
    });
  });

  // Load the file list for the selected source.
  $effect(() => {
    if (!allowed || !source) return;
    const base = source.base;
    api
      .logFiles(identity, base)
      .then((f) => {
        files = f;
        if (!f.some((x) => x.name === fileName)) {
          fileName = f.find((x) => x.name.endsWith(".log"))?.name ?? f[0]?.name ?? "";
        }
        error = "";
      })
      .catch((e) => (error = String(e).includes("403") ? "denied" : "Failed to list logs"));
  });

  // Load the selected file's content.
  $effect(() => {
    if (!allowed || !source || !fileName) {
      content = "";
      return;
    }
    const base = source.base;
    const name = fileName;
    loading = true;
    api
      .logContent(identity, base, name)
      .then((t) => {
        content = t;
        error = "";
      })
      .catch((e) => {
        content = "";
        error = String(e).includes("403") ? "denied" : "Failed to load log";
      })
      .finally(() => (loading = false));
  });

  function refresh() {
    const s = source;
    const name = fileName;
    if (!s || !name) return;
    loading = true;
    api.logContent(identity, s.base, name).then((t) => (content = t)).finally(() => (loading = false));
  }
</script>

<div class="page">
  <h2>Logs</h2>

  {#if !allowed}
    <div class="denied">
      <div class="lock"></div>
      <div>
        <div class="d-title">Logs are restricted for your role</div>
        <div class="d-sub">You don't have the <span class="num">logs</span> permission. Ask an administrator for access.</div>
      </div>
    </div>
  {:else}
    <div class="toolbar">
      <div class="seg">
        {#each sources as s}
          <button class="seg-btn" class:active={s.key === sourceKey} onclick={() => (sourceKey = s.key)}>{s.label}</button>
        {/each}
      </div>
      <div class="spacer"></div>
      <select class="files" bind:value={fileName}>
        {#each files as f}
          <option value={f.name}>{f.name} · {bytes(f.size)}</option>
        {/each}
      </select>
      <button class="refresh" onclick={refresh} title="Reload">Reload</button>
    </div>

    <div class="viewer">
      {#if error === "denied"}
        <div class="empty">You don't have permission to view this log.</div>
      {:else if loading && !content}
        <div class="empty">Loading…</div>
      {:else if error}
        <div class="empty">{error}</div>
      {:else if !content}
        <div class="empty">Empty log.</div>
      {:else}
        <pre class="log">{content}</pre>
      {/if}
    </div>
  {/if}
</div>

<style>
  .page {
    padding: 26px 30px 30px;
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  h2 {
    font-family: var(--display);
    font-size: 19px;
    font-weight: 600;
    margin: 0 0 18px;
    letter-spacing: -0.01em;
  }
  .toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 14px;
  }
  .seg {
    display: flex;
    gap: 2px;
    background: var(--sunken);
    border: 1px solid var(--line);
    border-radius: 8px;
    padding: 2px;
  }
  .seg-btn {
    border: none;
    background: transparent;
    padding: 6px 12px;
    border-radius: 6px;
    font-size: 12.5px;
    font-weight: 500;
    color: var(--ink-2);
    cursor: pointer;
  }
  .seg-btn.active {
    background: var(--panel);
    color: var(--ink);
    box-shadow: var(--shadow-card);
  }
  .spacer {
    flex: 1;
  }
  .files {
    font-family: var(--mono);
    font-size: 12px;
    padding: 7px 10px;
    border: 1px solid var(--line-strong);
    border-radius: 7px;
    background: var(--panel);
    color: var(--ink);
    max-width: 360px;
  }
  .refresh {
    padding: 7px 14px;
    border: 1px solid var(--line-strong);
    border-radius: 7px;
    background: var(--panel);
    color: var(--ink);
    font-size: 12.5px;
    font-weight: 500;
    cursor: pointer;
  }
  .refresh:hover {
    background: var(--sunken);
  }
  .viewer {
    flex: 1;
    min-height: 0;
    background: var(--surface-2);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: auto;
  }
  .log {
    margin: 0;
    padding: 14px 16px;
    font-family: var(--mono);
    font-size: 12px;
    line-height: 1.55;
    color: var(--ink-2);
    white-space: pre;
    tab-size: 2;
  }
  .empty {
    padding: 28px;
    color: var(--ink-3);
    font-size: 13px;
  }
  .denied {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 22px;
    background: var(--panel);
    border: 1px solid var(--line);
    border-left: 3px solid var(--warn);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
  }
  .lock {
    width: 10px;
    height: 10px;
    border-radius: 3px;
    background: var(--warn);
    flex-shrink: 0;
  }
  .d-title {
    font-weight: 600;
    font-size: 14px;
    color: var(--ink);
  }
  .d-sub {
    font-size: 12.5px;
    color: var(--ink-3);
    margin-top: 3px;
  }
  .d-sub .num {
    font-family: var(--mono);
    color: var(--warn);
  }
</style>
