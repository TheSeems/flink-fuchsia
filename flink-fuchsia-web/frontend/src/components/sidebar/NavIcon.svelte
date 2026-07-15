<script lang="ts">
  import type { Component } from "svelte";
  import GridIcon from "../icons/GridIcon.svelte";
  import FlowIcon from "../icons/FlowIcon.svelte";
  import ServerIcon from "../icons/ServerIcon.svelte";
  import CpuIcon from "../icons/CpuIcon.svelte";
  import LogsIcon from "../icons/LogsIcon.svelte";
  import ChartIcon from "../icons/ChartIcon.svelte";
  import UploadIcon from "../icons/UploadIcon.svelte";
  import ControlIcon from "../icons/ControlIcon.svelte";
  import PluginIcon from "../icons/PluginIcon.svelte";

  // String-keyed on purpose: plugin manifests name their sidebar icon as data.
  const ICONS: Record<string, Component<{ size?: number }>> = {
    grid: GridIcon,
    flow: FlowIcon,
    server: ServerIcon,
    cpu: CpuIcon,
    logs: LogsIcon,
    chart: ChartIcon,
    upload: UploadIcon,
    control: ControlIcon,
    plugin: PluginIcon,
  };

  let { name, size = 16 }: { name: string; size?: number } = $props();
  const Icon = $derived(ICONS[name] ?? PluginIcon);
</script>

<Icon {size} />
