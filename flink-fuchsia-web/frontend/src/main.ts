import "./fonts.css";
import "./app.css";
import { mount } from "svelte";
import App from "./App.svelte";
import { registerAuthPlugin } from "./lib/auth-registry.svelte";
import { exposeRuntime, loadServerPlugins } from "$lib/runtime";
import { tokenAuthPlugin } from "./builtin/default-auth";

// Publish window.Fuchsia so runtime-loaded plugin modules can register themselves.
exposeRuntime();

// Default auth; a deployment's own (non-default) auth plugin takes precedence.
registerAuthPlugin(tokenAuthPlugin);

const app = mount(App, { target: document.getElementById("app")! });

// Load server-advertised plugins (jars in lib/). Fire-and-forget — registries are reactive.
loadServerPlugins();

export default app;
