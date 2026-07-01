<script lang="ts">
  import type { TaskManager } from "$lib/types";
  import { statusColor } from "$lib/status";
  import Readout from "../common/Readout.svelte";
  import MetricStrip from "../../lib/ui/MetricStrip.svelte";
  import Table from "../../lib/ui/Table.svelte";

  let { tms }: { tms: TaskManager[] } = $props();

  // Flink's bright RUNNING green, not the darker --ok token (matches the jobs view).
  const running = statusColor("RUNNING");

  const slotsFree = $derived(tms.reduce((a, t) => a + t.slotsFree, 0));
  const slotsTotal = $derived(tms.reduce((a, t) => a + t.slotsTotal, 0));
  const cores = $derived(tms.reduce((a, t) => a + t.cpuCores, 0));

  // Used + max share one unit and precision so the printed ratio matches the bar (e.g. "348 / 512 MB", not "0.3 / 1 GB").
  function heapText(usedMb: number, maxMb: number): string {
    return maxMb >= 1024
      ? `${(usedMb / 1024).toFixed(1)} / ${(maxMb / 1024).toFixed(1)} GB`
      : `${Math.round(usedMb)} / ${Math.round(maxMb)} MB`;
  }
</script>

<div class="page">
  <h2>Task Managers</h2>

  <div class="metrics">
    <MetricStrip>
      <Readout label="Task Managers" value={String(tms.length)} sub="registered" />
      <Readout label="Slots" value="{slotsFree} / {slotsTotal}" sub="free of total" />
      <Readout label="CPU cores" value={String(cores)} sub="across the fleet" />
    </MetricStrip>
  </div>

  <Table>
    <thead>
      <tr><th class="l">ID</th><th class="l">Host</th><th>Status</th><th>Slots</th><th>CPU</th><th class="l hp">Heap</th></tr>
    </thead>
    <tbody>
      {#each tms as tm (tm.id)}
        {@const pct = Math.round((tm.heapUsedMb / tm.heapMaxMb) * 100)}
        <tr>
          <td class="l num id">{tm.id}</td>
          <td class="l num">{tm.host}</td>
          <td>
            <span class="dot" style="background: {tm.status === 'RUNNING' ? running : 'var(--danger)'}"></span>
            <span class="st">{tm.status === "RUNNING" ? "Running" : "Unreachable"}</span>
          </td>
          <td class="num">{tm.slotsFree} / {tm.slotsTotal}</td>
          <td class="num">{tm.cpuCores > 0 ? tm.cpuCores : "—"}</td>
          <td class="l">
            {#if tm.heapMaxMb > 0}
              <div class="heap">
                <div class="bar">
                  <span style="width: {pct}%; background: {pct > 85 ? 'var(--danger)' : pct > 70 ? 'var(--warn)' : running}"></span>
                </div>
                <span class="num heap-t">{heapText(tm.heapUsedMb, tm.heapMaxMb)}</span>
              </div>
            {:else}
              <span class="num heap-t">—</span>
            {/if}
          </td>
        </tr>
      {/each}
    </tbody>
  </Table>
</div>

<style>
  .page {
    padding: 26px 30px 44px;
    overflow-y: auto;
    flex: 1;
  }
  /* Data cells are short identifiers/counts — keep each on one line (they wrapped at high UI scale). */
  td {
    white-space: nowrap;
  }
  h2 {
    font-family: var(--display);
    font-size: 19px;
    font-weight: 600;
    margin: 0 0 18px;
    letter-spacing: -0.01em;
  }
  .metrics {
    margin-bottom: 24px;
  }
  th.hp {
    width: 220px;
  }
  td.id {
    color: var(--ink);
    font-weight: 500;
  }
  .dot {
    display: inline-block;
    width: 7px;
    height: 7px;
    border-radius: 50%;
    margin-right: 7px;
    vertical-align: middle;
  }
  .st {
    vertical-align: middle;
  }
  .heap {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .bar {
    flex: 1;
    height: 5px;
    border-radius: 3px;
    background: var(--sunken);
    overflow: hidden;
  }
  .bar span {
    display: block;
    height: 100%;
  }
  .heap-t {
    font-size: 11px;
    color: var(--ink-3);
    white-space: nowrap;
  }
</style>
