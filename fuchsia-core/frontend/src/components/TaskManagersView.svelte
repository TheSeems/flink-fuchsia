<script lang="ts">
  import type { TaskManager } from "../lib/types";
  import Readout from "./Readout.svelte";

  let { tms }: { tms: TaskManager[] } = $props();

  const slotsFree = $derived(tms.reduce((a, t) => a + t.slotsFree, 0));
  const slotsTotal = $derived(tms.reduce((a, t) => a + t.slotsTotal, 0));
  const cores = $derived(tms.reduce((a, t) => a + t.cpuCores, 0));

  // Used and max share one unit (picked from the max) and equal precision, so the printed
  // ratio always agrees with the bar — e.g. "348 / 512 MB" for a 68% bar, not "0.3 / 1 GB".
  function heapText(usedMb: number, maxMb: number): string {
    return maxMb >= 1024
      ? `${(usedMb / 1024).toFixed(1)} / ${(maxMb / 1024).toFixed(1)} GB`
      : `${Math.round(usedMb)} / ${Math.round(maxMb)} MB`;
  }
</script>

<div class="page">
  <h2>Task Managers</h2>

  <div class="strip">
    <Readout label="Task Managers" value={String(tms.length)} sub="registered" />
    <Readout label="Slots" value="{slotsFree} / {slotsTotal}" sub="free of total" />
    <Readout label="CPU cores" value={String(cores)} sub="across the fleet" />
  </div>

  <div class="table-wrap">
    <table>
      <thead>
        <tr><th class="l">ID</th><th class="l">Host</th><th>Status</th><th class="r">Slots</th><th class="r">CPU</th><th class="l hp">Heap</th></tr>
      </thead>
      <tbody>
        {#each tms as tm}
          {@const pct = Math.round((tm.heapUsedMb / tm.heapMaxMb) * 100)}
          <tr>
            <td class="l num id">{tm.id}</td>
            <td class="l num">{tm.host}</td>
            <td>
              <span class="dot" style="background: {tm.status === 'RUNNING' ? 'var(--ok)' : 'var(--danger)'}"></span>
              <span class="st">{tm.status === "RUNNING" ? "Running" : "Unreachable"}</span>
            </td>
            <td class="r num">{tm.slotsFree} / {tm.slotsTotal}</td>
            <td class="r num">{tm.cpuCores > 0 ? tm.cpuCores : "—"}</td>
            <td class="l">
              {#if tm.heapMaxMb > 0}
                <div class="heap">
                  <div class="bar"><span style="width: {pct}%; background: {pct > 85 ? 'var(--danger)' : pct > 70 ? 'var(--warn)' : 'var(--ok)'}"></span></div>
                  <span class="num heap-t">{heapText(tm.heapUsedMb, tm.heapMaxMb)}</span>
                </div>
              {:else}
                <span class="num heap-t">—</span>
              {/if}
            </td>
          </tr>
        {/each}
      </tbody>
    </table>
  </div>
</div>

<style>
  .page {
    padding: 26px 30px 44px;
    overflow-y: auto;
    flex: 1;
  }
  h2 {
    font-family: var(--display);
    font-size: 19px;
    font-weight: 600;
    margin: 0 0 18px;
    letter-spacing: -0.01em;
  }
  .strip {
    display: flex;
    align-items: stretch;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
    margin-bottom: 24px;
  }
  .strip > :global(.cell + .cell) {
    border-left: 1px solid var(--line);
  }
  .table-wrap {
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: var(--radius);
    box-shadow: var(--shadow-card);
    overflow: hidden;
  }
  table {
    width: 100%;
    border-collapse: collapse;
    font-size: 12.5px;
  }
  th {
    text-align: right;
    padding: 10px 16px;
    font-family: var(--mono);
    font-size: 10.5px;
    font-weight: 500;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: var(--ink-3);
    background: var(--sunken);
    border-bottom: 1px solid var(--line);
  }
  th.l {
    text-align: left;
  }
  th.r {
    text-align: right;
  }
  th.hp {
    width: 220px;
  }
  td {
    padding: 11px 16px;
    border-bottom: 1px solid var(--line);
    color: var(--ink-2);
    text-align: right;
  }
  td.l {
    text-align: left;
  }
  tbody tr:last-child td {
    border-bottom: none;
  }
  tbody tr:hover {
    background: var(--sunken);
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
