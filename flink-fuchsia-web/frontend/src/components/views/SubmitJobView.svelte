<script lang="ts">
  import type { Identity, UploadedJar } from "$lib/types";
  import { api, JarApiError } from "$lib/api";
  import UploadIcon from "../icons/UploadIcon.svelte";

  let { identity, onopen }: { identity: Identity; onopen: (jobId: string) => void } = $props();

  let banner = $state<{ kind: "ok" | "err"; msg: string; jobId?: string } | null>(null);
  let file = $state<File | null>(null);
  let uploading = $state(false);
  let dragging = $state(false);
  let fileInput: HTMLInputElement;

  let jarList = $state<UploadedJar[]>([]);
  let listState = $state<"loading" | "ready" | "error">("loading");
  let listError = $state("");

  // One run form open at a time; fields reset when it moves to another jar.
  let openJar = $state<string | null>(null);
  let entryClass = $state("");
  let programArgs = $state("");
  let parallelism = $state("");
  let savepointPath = $state("");
  let running = $state(false);

  function errMsg(e: unknown, what: string): string {
    const m = e instanceof Error ? e.message : String(e);
    const denied = e instanceof JarApiError && (e.status === 401 || e.status === 403);
    return `Couldn't ${what}: ${m}${denied ? " — sign in with a submit-capable account via the account menu." : ""}`;
  }

  function fmtTime(ms: number): string {
    if (!ms) return "";
    try {
      return new Date(ms).toLocaleString();
    } catch {
      return "";
    }
  }

  async function refresh() {
    listState = "loading";
    try {
      jarList = await api.jars(identity);
      listState = "ready";
    } catch (e) {
      listError = errMsg(e, "list jars");
      listState = "error";
    }
  }
  $effect(() => {
    refresh();
  });

  function pick(f: File | null | undefined) {
    file = f ?? null;
  }

  async function upload() {
    if (!file) return;
    uploading = true;
    banner = null;
    try {
      await api.uploadJar(identity, file);
      banner = { kind: "ok", msg: `Uploaded ${file.name}.` };
      file = null;
      fileInput.value = "";
      await refresh();
    } catch (e) {
      banner = { kind: "err", msg: errMsg(e, "upload the jar") };
    } finally {
      uploading = false;
    }
  }

  function toggleRun(jar: UploadedJar) {
    if (openJar === jar.id) {
      openJar = null;
      return;
    }
    openJar = jar.id;
    entryClass = jar.entryClass ?? "";
    programArgs = "";
    parallelism = "";
    savepointPath = "";
  }

  async function run(jarId: string) {
    running = true;
    banner = null;
    try {
      const jobId = await api.runJar(identity, jarId, {
        ...(entryClass.trim() ? { entryClass: entryClass.trim() } : {}),
        ...(programArgs.trim() ? { programArgs: programArgs.trim() } : {}),
        ...(parallelism ? { parallelism: Number(parallelism) } : {}),
        ...(savepointPath.trim() ? { savepointPath: savepointPath.trim() } : {}),
      });
      banner = { kind: "ok", msg: "Submitted — job ", jobId };
    } catch (e) {
      banner = { kind: "err", msg: errMsg(e, "run the jar") };
    } finally {
      running = false;
    }
  }

  async function remove(jarId: string) {
    banner = null;
    try {
      await api.deleteJar(identity, jarId);
      await refresh();
    } catch (e) {
      banner = { kind: "err", msg: errMsg(e, "delete the jar") };
    }
  }
</script>

<div class="page">
  <h2>Submit Job</h2>
  <p class="sub">Upload a program jar and run it on the cluster.</p>

  {#if banner}
    <div class="banner {banner.kind}">
      {banner.msg}{#if banner.jobId}<a
          href="#/jobs/{banner.jobId}"
          onclick={(e) => {
            e.preventDefault();
            onopen(banner!.jobId!);
          }}>{banner.jobId}</a
        >.{/if}
    </div>
  {/if}

  <!-- The drop-zone doubles as the file picker: click or drag-drop. It wears the DAG canvas's
       dot-grid — the jar you drop becomes a dataflow graph. -->
  <div
    class="drop"
    class:drag={dragging}
    class:has={file != null}
    role="button"
    tabindex="0"
    onclick={(e) => {
      if (!(e.target as HTMLElement).closest("button")) fileInput.click();
    }}
    onkeydown={(e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        fileInput.click();
      }
    }}
    ondragover={(e) => {
      e.preventDefault();
      dragging = true;
    }}
    ondragleave={() => (dragging = false)}
    ondrop={(e) => {
      e.preventDefault();
      dragging = false;
      pick(e.dataTransfer?.files?.[0]);
    }}
  >
    <UploadIcon size={26} />
    {#if file}
      <div class="drop-body">
        <div class="drop-file num">{file.name}</div>
        <div class="drop-acts">
          <button class="btn primary" disabled={uploading} onclick={upload}>{uploading ? "Uploading…" : "Upload"}</button>
          <button
            class="btn ghost"
            onclick={() => {
              pick(null);
              fileInput.value = "";
            }}>Clear</button
          >
        </div>
      </div>
    {:else}
      <div class="drop-body">
        <div class="drop-title">Drop a .jar here</div>
        <div class="drop-hint">or click to browse</div>
      </div>
    {/if}
    <input type="file" accept=".jar" bind:this={fileInput} onchange={() => pick(fileInput.files?.[0])} style="display:none" />
  </div>

  <div class="secrow">
    <span class="eyebrow">Uploaded jars</span>
    <button class="btn ghost" onclick={refresh}>Refresh</button>
  </div>

  <div class="panel">
    {#if listState === "loading"}
      <div class="empty">Loading…</div>
    {:else if listState === "error"}
      <div class="empty">{listError}</div>
    {:else if jarList.length === 0}
      <div class="empty">No jars yet. Drop one above to run it.</div>
    {:else}
      <div class="thead">
        <div class="c-name eyebrow">Jar</div>
        <div class="c-when eyebrow">Uploaded</div>
        <div class="c-act"></div>
      </div>
      {#each jarList as jar (jar.id)}
        <div class="jar">
          <div class="row">
            <div class="c-name name" title={jar.name}>{jar.name}</div>
            <div class="c-when when num">{fmtTime(jar.uploaded)}</div>
            <div class="c-act">
              <button class="btn" onclick={() => toggleRun(jar)}>{openJar === jar.id ? "Cancel" : "Run…"}</button>
              <button class="btn danger" onclick={() => remove(jar.id)}>Delete</button>
            </div>
          </div>
          {#if openJar === jar.id}
            <div class="form">
              <div class="frow">
                <label class="field">
                  <span class="eyebrow">Entry class</span>
                  <input class="input" placeholder="auto (jar manifest)" bind:value={entryClass} />
                </label>
                <label class="field narrow">
                  <span class="eyebrow">Parallelism</span>
                  <input class="input" type="number" min="1" placeholder="default" bind:value={parallelism} />
                </label>
              </div>
              <label class="field">
                <span class="eyebrow">Program arguments</span>
                <input class="input" placeholder="e.g. --input /data/in.txt" bind:value={programArgs} />
              </label>
              <label class="field">
                <span class="eyebrow">Savepoint path</span>
                <input class="input" placeholder="s3://… or file:/… (optional)" bind:value={savepointPath} />
              </label>
              <div class="actions">
                <button class="btn primary" disabled={running} onclick={() => run(jar.id)}>{running ? "Running…" : "Run"}</button>
              </div>
            </div>
          {/if}
        </div>
      {/each}
    {/if}
  </div>
</div>

<style>
  .page {
    flex: 1;
    overflow-y: auto;
    padding: 26px 30px 44px;
    color: var(--ink);
    font-size: 13.5px;
  }
  h2 {
    font-family: var(--display);
    font-size: 19px;
    font-weight: 600;
    letter-spacing: -0.01em;
    margin: 0 0 5px;
  }
  .sub {
    margin: 0 0 20px;
    color: var(--ink-3);
    font-size: 13px;
  }
  .eyebrow {
    font-family: var(--mono);
    font-size: 10.5px;
    font-weight: 500;
    letter-spacing: 0.07em;
    text-transform: uppercase;
    color: var(--ink-3);
  }

  .banner {
    border-radius: var(--radius-sm);
    padding: 11px 14px;
    margin-bottom: 18px;
    font-size: 13px;
  }
  .banner.ok {
    background: var(--ok-soft);
    color: var(--ok);
  }
  .banner.err {
    background: var(--danger-soft);
    color: var(--danger);
  }
  .banner a {
    color: inherit;
    font-weight: 600;
  }

  /* Hero: the drop-zone wears the DAG's dot-grid. */
  .drop {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 122px;
    padding: 22px 24px;
    text-align: center;
    cursor: pointer;
    border: 1.5px dashed var(--line-strong);
    border-radius: var(--radius);
    background-color: var(--surface);
    background-image: radial-gradient(var(--grid-dot) 1.5px, transparent 1.5px);
    background-size: 14px 14px;
    background-position: center;
    color: var(--ink-3);
    transition:
      border-color 0.14s ease,
      background-color 0.14s ease;
  }
  .drop:hover,
  .drop:focus-visible {
    border-color: var(--accent);
    color: var(--accent);
    outline: none;
  }
  .drop.drag {
    border-color: var(--accent);
    border-style: solid;
    background-color: var(--accent-soft);
    background-image: radial-gradient(var(--accent-line) 1.5px, transparent 1.5px);
  }
  .drop.has {
    border-style: solid;
    border-color: var(--accent-line);
    color: var(--accent);
  }
  .drop-body {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
  }
  .drop-title {
    font-family: var(--display);
    font-size: 15px;
    font-weight: 600;
    color: var(--ink);
  }
  .drop-hint {
    font-size: 12.5px;
    color: var(--ink-3);
  }
  .drop-file {
    font-size: 13px;
    color: var(--ink);
    word-break: break-all;
  }
  .drop-acts {
    display: flex;
    gap: 8px;
    margin-top: 4px;
  }

  .secrow {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin: 26px 2px 10px;
  }

  /* Jars: the host Table idiom — sunken header, mono uppercase labels, hairline rows, hover tint. */
  .panel {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  .thead {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 10px 16px;
    background: var(--sunken);
    border-bottom: 1px solid var(--line);
  }
  .row {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 16px;
  }
  .jar + .jar {
    border-top: 1px solid var(--line);
  }
  .row:hover {
    background: var(--sunken);
  }
  .c-name {
    flex: 1;
    min-width: 0;
  }
  .c-when {
    width: 170px;
    flex: none;
  }
  .c-act {
    width: 168px;
    flex: none;
    display: flex;
    gap: 8px;
    justify-content: flex-end;
  }
  .name {
    font-family: var(--mono);
    font-size: 12.5px;
    color: var(--ink);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .when {
    font-family: var(--mono);
    font-size: 12px;
    color: var(--ink-3);
    font-variant-numeric: tabular-nums;
  }
  .empty {
    padding: 22px 16px;
    color: var(--ink-3);
    font-size: 13px;
    text-align: center;
  }

  /* Run config: a sunken sub-panel, fields labelled with eyebrows. */
  .form {
    padding: 20px;
    background: var(--sunken);
    border-top: 1px solid var(--line);
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .frow {
    display: flex;
    gap: 16px;
  }
  .field {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .field.narrow {
    flex: none;
    width: 180px;
  }
  .input {
    border: 1px solid var(--line-strong);
    background: var(--surface);
    color: var(--ink);
    border-radius: var(--radius-sm);
    padding: 9px 12px;
    font-size: 13px;
    line-height: 1.4;
    width: 100%;
    box-sizing: border-box;
  }
  .input:focus {
    outline: none;
    border-color: var(--accent);
    box-shadow: 0 0 0 3px var(--accent-soft);
  }
  /* Drop the number spinner — it reads as clutter next to the other fields. */
  .input[type="number"] {
    -moz-appearance: textfield;
    appearance: textfield;
  }
  .input[type="number"]::-webkit-outer-spin-button,
  .input[type="number"]::-webkit-inner-spin-button {
    -webkit-appearance: none;
    margin: 0;
  }
  .actions {
    display: flex;
    justify-content: flex-end;
  }

  .btn {
    font-family: var(--body);
    border: 1px solid var(--line-strong);
    background: var(--surface);
    color: var(--ink-2);
    border-radius: var(--radius-sm);
    padding: 6px 13px;
    font-size: 12.5px;
    cursor: pointer;
    white-space: nowrap;
    transition:
      border-color 0.12s ease,
      color 0.12s ease,
      background-color 0.12s ease;
  }
  .btn:hover:not(:disabled) {
    border-color: var(--accent-line);
    color: var(--accent);
  }
  .btn:disabled {
    opacity: 0.5;
    cursor: default;
  }
  .btn.primary,
  .btn.primary:hover:not(:disabled) {
    background: var(--accent);
    border-color: var(--accent);
    color: #fff;
  }
  .btn.primary:hover:not(:disabled) {
    filter: brightness(1.06);
  }
  .btn.ghost {
    border-color: transparent;
    background: transparent;
    color: var(--ink-3);
  }
  .btn.ghost:hover:not(:disabled) {
    color: var(--accent);
    background: var(--sunken);
  }
  .btn.danger:hover:not(:disabled) {
    border-color: var(--danger);
    color: var(--danger);
  }
</style>
