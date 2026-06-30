<script lang="ts">
  // Labeled form field: an uppercase label over an input. `value` is bindable.
  let {
    label,
    value = $bindable(),
    type = "text",
    min,
    step,
    autofocus = false,
    onkeydown,
  }: {
    label: string;
    value: string | number;
    type?: string;
    min?: number | string;
    step?: number | string;
    autofocus?: boolean;
    onkeydown?: (e: KeyboardEvent) => void;
  } = $props();
</script>

<label class="field">
  <span>{label}</span>
  <!-- svelte-ignore a11y_autofocus -->
  <input {type} {min} {step} {autofocus} bind:value {onkeydown} />
</label>

<style>
  .field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  .field span {
    font-size: 11px;
    font-weight: 500;
    letter-spacing: 0.04em;
    text-transform: uppercase;
    color: var(--ink-3);
  }
  .field input {
    padding: 8px 11px;
    font-family: var(--mono);
    font-size: 13.5px;
    color: var(--ink);
    background: var(--sunken);
    border: 1px solid var(--line-strong);
    border-radius: var(--radius-sm);
  }
  .field input:focus {
    outline: none;
    border-color: var(--accent);
  }
</style>
