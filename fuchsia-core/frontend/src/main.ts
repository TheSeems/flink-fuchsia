import "./fonts.css";
import "./app.css";
import { mount } from "svelte";
import App from "./App.svelte";
import { registerAuthPlugin } from "./lib/auth-registry.svelte";
import { exposeRuntime, loadServerPlugins } from "./lib/runtime";
import { tokenAuthPlugin } from "@default-auth";

// Publish window.Fuchsia so runtime-loaded plugin modules can register themselves.
exposeRuntime();

// Register the built-in token-auth plugin as the default. A deployment that ships its own auth plugin
// (login+password, email, SSO) registers it here too — being non-default, it takes precedence.
registerAuthPlugin(tokenAuthPlugin);

const app = mount(App, { target: document.getElementById("app")! });

// Load plugins advertised by the server (jars in lib/). Fire-and-forget: the registries are reactive,
// so plugins that register after mount still appear.
loadServerPlugins();

export default app;
