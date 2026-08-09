# Security policy

Fuchsia's job is to keep unauthorized callers away from a Flink cluster, so a bug that lets a request
past the gate is a security bug. Please report it privately.

## Reporting a vulnerability

Open a [private security advisory](https://github.com/TheSeems/flink-fuchsia/security/advisories/new).
Please include the Fuchsia and Flink versions, the authorizer in use, and a request that reproduces
the problem. Expect a first response within a week.

Do not open a public issue for a suspected vulnerability.

## Scope

In scope — anything that lets a caller reach a Flink REST operation the active `FuchsiaAuthorizer`
would deny: gate bypasses, path normalization tricks, credentials leaking between connections,
authorization results cached against the wrong principal, or `/fuchsia/*` endpoints exposing data a
principal shouldn't see.

Out of scope — these are documented, deliberate behaviours, not bugs:

- **`flink-fuchsia-plugin-auth-unrestricted`** grants everyone full access. It exists to bypass
  authorization on purpose.
- **The demo image** (`ghcr.io/theseems/flink-fuchsia-demo`) runs with that authorizer by default and
  submits a job on startup. It is for evaluation, not deployment.
- **The built-in token authorizer** is a zero-config fallback: anonymous callers get read-only access
  and a token minted per JobManager session unlocks admin. It is only active when no other authorizer
  is on the classpath — replace it for anything real.
- Flink's own REST API and dashboard. Report those to
  [Apache Flink](https://flink.apache.org/what-is-flink/security/).

## Supported versions

Fixes land on `main` and ship in the next release. Only the latest release is supported.
