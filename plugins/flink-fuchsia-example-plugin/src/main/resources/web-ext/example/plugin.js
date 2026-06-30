// Runtime UI plugin entry — a tiny ES module that just REGISTERS the plugin. The actual UI is a real,
// standalone HTML file (index.html, shipped next to this) embedded by the host in a sandboxed iframe —
// no inline HTML, no build step. `import.meta.url` resolves the page under this plugin's namespace.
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
