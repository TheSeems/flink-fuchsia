// Pairs with UnrestrictedAuthorizer: no credentials, no per-user identity — replace the default
// token-auth UI with a provider that sends nothing and shows an "Unrestricted access" badge in the
// identity slot (informative, and warns the dashboard is unprotected).
window.Fuchsia.registerAuthPlugin({
  id: "unrestricted",
  provider: {
    name: "unrestricted",
    currentIdentity: async () => {
      const res = await fetch("/fuchsia/me", { headers: { Accept: "application/json" } });
      if (!res.ok) throw new Error(`identity fetch failed: ${res.status}`);
      return res.json();
    },
    authHeaders: () => ({}),
  },
  identityBadge: {
    label: "Unrestricted",
    hint: "Anyone who can reach this dashboard has full admin access — no authentication required.",
    tone: "danger",
  },
});
