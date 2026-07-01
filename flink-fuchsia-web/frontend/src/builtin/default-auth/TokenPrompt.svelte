<script lang="ts">
  import type { Identity } from "$lib/types";
  import { setToken, clearToken, hasToken } from "./tokenAuth.svelte";

  // Rendered inside the host's user-card menu: just the relevant action (sign out for admin, token
  // entry for anonymous), no trigger/pill of its own.
  let { identity }: { identity: Identity } = $props();

  let value = $state("");

  const isAdmin = $derived(identity.permissions.includes("admin"));
  // A token is stored but the server still doesn't grant admin → the token was wrong.
  const invalid = $derived(hasToken() && !isAdmin);

  function submit(e: Event) {
    e.preventDefault();
    if (!value.trim()) return;
    setToken(value);
    value = "";
  }
  function signOut() {
    clearToken();
  }
</script>

{#if isAdmin}
  <button class="act out" onclick={signOut}>
    <svg viewBox="0 0 16 16" width="14" height="14"
      ><path
        d="M6 2.5H3.5A1.5 1.5 0 0 0 2 4v8a1.5 1.5 0 0 0 1.5 1.5H6"
        fill="none"
        stroke="currentColor"
        stroke-width="1.4"
        stroke-linecap="round"
      /><path
        d="M9.5 11l3-3-3-3M12 8H6"
        fill="none"
        stroke="currentColor"
        stroke-width="1.4"
        stroke-linecap="round"
        stroke-linejoin="round"
      /></svg
    >
    Sign out
  </button>
{:else}
  <div class="lbl">Enter security token</div>
  <div class="hint">Printed in the JobManager logs at startup. Anonymous access stays read-only.</div>
  <form onsubmit={submit}>
    <input class="tok" type="password" bind:value placeholder="paste token…" autocomplete="off" spellcheck="false" />
    <button class="act" type="submit">Unlock admin</button>
  </form>
  {#if invalid}<div class="err-msg">That token didn't match — double-check the logs.</div>{/if}
{/if}

<style>
  .lbl {
    font-size: 12.5px;
    font-weight: 600;
    color: var(--ink);
  }
  .hint {
    margin: 4px 0 10px;
    font-size: 11.5px;
    color: var(--ink-3);
    line-height: 1.45;
  }
  form {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .tok {
    width: 100%;
    box-sizing: border-box;
    padding: 8px 10px;
    border: 1px solid var(--line-strong);
    border-radius: var(--radius-sm);
    background: var(--sunken);
    color: var(--ink);
    font-family: var(--mono);
    font-size: 12px;
  }
  .tok:focus {
    outline: none;
    border-color: var(--accent);
  }
  .act {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 7px;
    width: 100%;
    padding: 8px 12px;
    border: none;
    border-radius: var(--radius-sm);
    background: var(--accent);
    color: #fff;
    font-size: 12.5px;
    font-weight: 500;
    cursor: pointer;
  }
  .act:hover {
    background: color-mix(in srgb, var(--accent) 88%, black);
  }
  /* Sign out stays quiet rather than a loud accent button. */
  .act.out {
    background: var(--sunken);
    color: var(--ink-2);
  }
  .act.out:hover {
    background: var(--danger-soft);
    color: var(--danger);
  }
  .act.out svg {
    fill: none;
  }
  .err-msg {
    margin-top: 9px;
    font-size: 11.5px;
    color: var(--danger);
  }
</style>
