<script lang="ts">
  // Job detail shell: header + actions + rescale dialog + tab bar. Each tab's content (and its data
  // loading) lives in its own component.
  import type { Identity, JobDetail, Permission, Vertex } from "../../lib/types";
  import { can, denyReason } from "../../lib/auth";
  import { api } from "../../lib/api";
  import { nav } from "../../lib/route.svelte";
  import { duration } from "../../lib/format";
  import StatusPill from "../common/StatusPill.svelte";
  import Button from "../../lib/ui/Button.svelte";
  import Modal from "../../lib/ui/Modal.svelte";
  import Field from "../../lib/ui/Field.svelte";
  import JobOverviewTab from "./JobOverviewTab.svelte";
  import JobCheckpointsTab from "./JobCheckpointsTab.svelte";
  import JobExceptionsTab from "./JobExceptionsTab.svelte";
  import JobConfigTab from "./JobConfigTab.svelte";

  let {
    job,
    identity,
    now,
    onaction,
  }: {
    job: JobDetail;
    identity: Identity;
    now: number;
    onaction: (message: string, ok: boolean) => void;
  } = $props();

  type Tab = "overview" | "checkpoints" | "exceptions" | "configuration";
  const TAB_IDS: Tab[] = ["overview", "checkpoints", "exceptions", "configuration"];
  // The active tab lives in the shared route store, so it's part of the shareable URL.
  const tab = $derived<Tab>(TAB_IDS.includes(nav.tab as Tab) ? (nav.tab as Tab) : "overview");
  function setTab(t: Tab) {
    nav.tab = t;
  }
  const tabs: { id: Tab; label: string }[] = [
    { id: "overview", label: "Overview" },
    { id: "checkpoints", label: "Checkpoints" },
    { id: "exceptions", label: "Exceptions" },
    { id: "configuration", label: "Configuration" },
  ];

  type Action = { label: string; perm: Permission; danger?: boolean };
  const actions: Action[] = [
    { label: "Rescale", perm: "rescale" },
    { label: "Savepoint", perm: "savepoint" },
    { label: "Cancel", perm: "cancel", danger: true },
  ];
  async function run(a: Action) {
    if (!can(identity, a.perm)) {
      onaction(denyReason(a.perm), false);
      return;
    }
    const res = await api.action(identity, job.id, a.label.toLowerCase(), {});
    onaction(res.message || (res.ok ? `${a.label} requested` : `${a.label} failed`), res.ok);
  }

  // Rescale opens a dialog to pick the new parallelism. Target is the whole job, or one operator (when
  // opened from the vertex inspector) — then only that vertex's parallelism changes.
  let rescaleOpen = $state(false);
  let rescaleValue = $state(1);
  let rescaleBusy = $state(false);
  let rescaleError = $state<string | null>(null);
  let rescaleTarget = $state<{ id: string; name: string; current: number } | null>(null);

  // Rescale only works on the adaptive scheduler — probe once per job and hide the buttons otherwise.
  let canRescale = $state(false);
  let probedId = "";
  $effect(() => {
    const jid = job.id;
    if (jid === probedId) return;
    probedId = jid;
    canRescale = false;
    api.jobRescalable(identity, jid).then((ok) => {
      if (probedId === jid) canRescale = ok;
    });
  });
  const shownActions = $derived(actions.filter((a) => a.label !== "Rescale" || canRescale));
  function openRescale(vertex?: Vertex | null) {
    if (!can(identity, "rescale")) {
      onaction(denyReason("rescale"), false);
      return;
    }
    rescaleTarget = vertex ? { id: vertex.id, name: vertex.name, current: vertex.parallelism } : null;
    rescaleValue = vertex ? vertex.parallelism : job.parallelism;
    rescaleError = null;
    rescaleOpen = true;
  }
  async function submitRescale() {
    const n = Math.trunc(Number(rescaleValue));
    if (!Number.isFinite(n) || n < 1) return;
    rescaleBusy = true;
    rescaleError = null;
    const params: Record<string, string> = { parallelism: String(n) };
    if (rescaleTarget) params.vertexId = rescaleTarget.id;
    const res = await api.action(identity, job.id, "rescale", params);
    rescaleBusy = false;
    if (res.ok) {
      rescaleOpen = false;
      onaction(rescaleTarget ? "Operator rescale requested" : "Rescale requested", true);
    } else {
      // Keep the dialog open and show the full server message (it may be a long stack trace).
      rescaleError = res.message;
      onaction(res.denied ? res.message : "Rescale failed", false);
    }
  }

  let copied = $state(false);
  function copyId() {
    navigator.clipboard?.writeText(job.id).then(() => {
      copied = true;
      setTimeout(() => (copied = false), 1200);
    });
  }
</script>

<div class="detail">
  <div class="head">
    <div class="hl">
      <div class="title-row">
        <h1 title={job.name}>{job.name}</h1>
        <StatusPill status={job.status} />
      </div>
      <div class="subline">
        <span class="fact">running <span class="num">{duration(job.durationMs)}</span></span>
        <button class="id num" onclick={copyId} title="Copy job id">{job.id}<span class="copy">{copied ? "copied" : "copy"}</span></button>
      </div>
    </div>

    {#if job.status === "RUNNING"}
      <div class="actions">
        {#each shownActions as a}
          {@const allowed = can(identity, a.perm)}
          <Button
            variant={a.danger ? "danger" : "default"}
            locked={!allowed}
            disabled={!allowed}
            title={allowed ? a.label : denyReason(a.perm)}
            onclick={() => (a.label === "Rescale" ? openRescale() : run(a))}
          >
            {#if a.label === "Rescale"}
              <svg viewBox="0 0 16 16" width="13" height="13"
                ><path
                  d="M2 6V2h4M14 10v4h-4M2.5 2.5 7 7M13.5 13.5 9 9"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="1.4"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                /></svg
              >
            {:else if a.label === "Savepoint"}
              <svg viewBox="0 0 16 16" width="13" height="13"
                ><path
                  d="M8 2v7M5 6l3 3 3-3M3 13h10"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="1.4"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                /></svg
              >
            {:else}
              <svg viewBox="0 0 16 16" width="13" height="13"
                ><path d="M4 4l8 8M12 4l-8 8" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" /></svg
              >
            {/if}
            {a.label}
          </Button>
        {/each}
      </div>
    {/if}
  </div>

  {#if rescaleOpen}
    <Modal title={rescaleTarget ? "Rescale operator" : "Rescale job"} onclose={() => (rescaleOpen = false)}>
      <p class="modal-sub">
        New parallelism for <b>{rescaleTarget ? rescaleTarget.name : job.name}</b> — currently
        {rescaleTarget ? rescaleTarget.current : job.parallelism}.
      </p>
      <Field
        label="Parallelism"
        type="number"
        min="1"
        step="1"
        autofocus
        bind:value={rescaleValue}
        onkeydown={(e) => e.key === "Enter" && submitRescale()}
      />
      {#if rescaleError}
        <pre class="modal-err">{rescaleError}</pre>
      {/if}
      {#snippet footer()}
        <Button onclick={() => (rescaleOpen = false)}>Cancel</Button>
        <Button variant="primary" disabled={rescaleBusy} onclick={submitRescale}>{rescaleBusy ? "Rescaling…" : "Rescale"}</Button>
      {/snippet}
    </Modal>
  {/if}

  <div class="tabs">
    {#each tabs as t}
      <button class="tab" class:active={tab === t.id} onclick={() => setTab(t.id)}>{t.label}</button>
    {/each}
  </div>

  {#if tab === "overview"}
    <JobOverviewTab {job} {identity} {now} {canRescale} onRescale={openRescale} />
  {:else if tab === "checkpoints"}
    <JobCheckpointsTab {job} {identity} {now} />
  {:else if tab === "exceptions"}
    <JobExceptionsTab {job} {identity} {now} />
  {:else}
    <JobConfigTab {job} {identity} />
  {/if}
</div>

<style>
  .detail {
    flex: 1;
    overflow-y: auto;
    padding: 24px 28px 44px;
    min-width: 0;
  }
  .head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 24px;
    flex-wrap: wrap;
  }
  .title-row {
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
  }
  h1 {
    font-family: var(--display);
    font-size: 22px;
    margin: 0;
    font-weight: 600;
    letter-spacing: -0.015em;
    max-width: 60ch;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .subline {
    display: flex;
    align-items: center;
    gap: 18px;
    margin-top: 10px;
    font-size: 12px;
    color: var(--ink-2);
    flex-wrap: wrap;
  }
  .id {
    color: var(--ink-3);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 2px 6px;
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    background: transparent;
    cursor: pointer;
  }
  .id:hover {
    border-color: var(--line-strong);
    background: var(--panel);
    color: var(--ink-2);
  }
  .id .copy {
    font-size: 9.5px;
    text-transform: uppercase;
    letter-spacing: 0.06em;
    color: var(--accent);
    opacity: 0;
    transition: opacity 0.1s;
  }
  .id:hover .copy {
    opacity: 1;
  }
  .actions {
    display: flex;
    gap: 7px;
    flex-wrap: wrap;
  }
  .modal-sub {
    margin: 0 0 16px;
    font-size: 12.5px;
    color: var(--ink-3);
  }
  .modal-err {
    margin: 14px 0 0;
    max-height: 260px;
    overflow: auto;
    padding: 10px 12px;
    background: var(--danger-soft);
    border: 1px solid var(--danger);
    border-radius: var(--radius-sm);
    color: var(--danger);
    font-family: var(--mono);
    font-size: 11px;
    line-height: 1.5;
    white-space: pre-wrap;
    word-break: break-word;
  }
  .tabs {
    display: flex;
    gap: 2px;
    margin: 20px 0 22px;
    border-bottom: 1px solid var(--line);
  }
  .tab {
    padding: 9px 14px;
    border: none;
    background: transparent;
    color: var(--ink-2);
    font-size: 13px;
    font-weight: 500;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    margin-bottom: -1px;
  }
  .tab:hover {
    color: var(--ink);
  }
  .tab.active {
    color: var(--accent);
    border-bottom-color: var(--accent);
  }
</style>
