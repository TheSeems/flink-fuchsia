// Runtime UI plugin entry — just registers the plugin. The UI is a standalone index.html shipped next to
// this, embedded by the host in a sandboxed iframe. `import.meta.url` resolves it under this namespace.
if (window.Fuchsia) {
  window.Fuchsia.registerPlugin({
    id: "example",
    label: "Example",
    icon: "plugin",
    order: 10,
    view: { src: new URL("index.html", import.meta.url).href },
  });
} else {
  console.warn("[example-plugin] window.Fuchsia missing — host too old?");
}
