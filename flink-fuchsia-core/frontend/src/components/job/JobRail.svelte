<script lang="ts">
  // The resizable / collapsible jobs rail: a draggable divider sets its width, and a collapse toggle
  // swaps it for a thin reopen button. Self-contained so App only passes the list + selection.
  import { settings } from "../../lib/settings.svelte";
  import type { JobSummary } from "../../lib/types";
  import JobList from "./JobList.svelte";

  let { jobs, selectedId, onselect }: { jobs: JobSummary[]; selectedId: string | null; onselect: (id: string) => void } = $props();

  let width = $state(312);
  let collapsed = $state(false);
  let drag: { startX: number; startW: number } | null = null;

  function down(e: PointerEvent) {
    drag = { startX: e.clientX, startW: width };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  }
  function move(e: PointerEvent) {
    if (!drag) return;
    // `/ settings.scale` converts the zoomed cursor delta back to layout px so the divider tracks the cursor.
    width = Math.min(560, Math.max(220, drag.startW + (e.clientX - drag.startX) / settings.scale));
  }
  function up() {
    drag = null;
  }
</script>

{#if !collapsed}
  <div class="rail" style="width: {width}px">
    <JobList {jobs} {selectedId} oncollapse={() => (collapsed = true)} {onselect} />
  </div>
  <div
    class="resizer"
    onpointerdown={down}
    onpointermove={move}
    onpointerup={up}
    onpointercancel={up}
    role="separator"
    aria-orientation="vertical"
    aria-label="Resize jobs list"
  ></div>
{:else}
  <button class="rail-reopen" onclick={() => (collapsed = false)} title="Show jobs">
    <svg viewBox="0 0 16 16" width="15" height="15"
      ><rect x="1.5" y="2" width="5" height="12" rx="1.2" /><rect
        x="8.5"
        y="2"
        width="6"
        height="12"
        rx="1.2"
        fill="none"
        stroke="currentColor"
        stroke-width="1.3"
      /></svg
    >
  </button>
{/if}

<style>
  .rail {
    flex-shrink: 0;
    min-width: 0;
    display: flex;
  }
  .resizer {
    width: 6px;
    flex-shrink: 0;
    cursor: col-resize;
    background: transparent;
    border-right: 1px solid var(--line);
  }
  .resizer:hover {
    border-right-color: var(--accent);
  }
  .rail-reopen {
    width: 34px;
    flex-shrink: 0;
    border: none;
    border-right: 1px solid var(--line);
    background: var(--panel);
    color: var(--ink-3);
    cursor: pointer;
    display: grid;
    place-items: center;
  }
  .rail-reopen:hover {
    color: var(--accent);
    background: var(--sunken);
  }
</style>
