// Built-in token-auth plugin — the default fallback when no other auth plugin is registered. Pairs with
// the server's TokenAuthorizer (read-only anonymous + token-gated admin).
import type { AuthPlugin } from "$lib/auth-registry.svelte";
import { tokenAuthProvider } from "./tokenAuth.svelte";
import TokenPrompt from "./TokenPrompt.svelte";

export const tokenAuthPlugin: AuthPlugin = {
  id: "token",
  provider: tokenAuthProvider,
  control: TokenPrompt,
  isDefault: true,
};
