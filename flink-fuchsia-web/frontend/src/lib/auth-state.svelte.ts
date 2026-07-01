// Reactive nudge so the shell re-resolves identity when credentials change. Providers call
// refreshCredentials(); App reads credentialsVersion() in its bootstrap effect to re-run it.
const creds = $state({ version: 0 });

export function refreshCredentials(): void {
  creds.version++;
}

export function credentialsVersion(): number {
  return creds.version;
}
