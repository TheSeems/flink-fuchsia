// A reactive nudge so the shell re-resolves identity when credentials change (e.g. a token is
// entered or cleared). Auth providers call refreshCredentials(); the App reads credentialsVersion()
// inside its bootstrap effect so the change re-runs it.
const creds = $state({ version: 0 });

export function refreshCredentials(): void {
  creds.version++;
}

export function credentialsVersion(): number {
  return creds.version;
}
