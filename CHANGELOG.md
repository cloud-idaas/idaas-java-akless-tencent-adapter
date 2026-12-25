# Changelog

## [Unreleased]

- The factory-created COS wrapper implements AutoCloseable. Manually supplied credentials providers remain caller-owned.

- Call `close()` on the PAM credentials provider after use. Only its SDK-managed HTTP pool is released. Injected HTTP clients remain caller-owned.

- The factory retains the Core proxy snapshot for IDaaS STS requests. Use the provider builder with an explicit `HttpConfiguration` to select a different route. Cloud service clients use their own transport settings.

### 0.1.0-beta candidate

- Preserve safe service codes and request IDs. Migrate numeric fallback checks to HTTP status and use Core 0.1.0-beta classification for retry decisions.
- On HTTP 500, `UnauthorizedOperation` is an authorization denial even though the outer exception is a server error.
- Share throttling retries only without valid STS credentials. Cool down failed renewals and failed post-expiry recovery without returning expired credentials.

- Standardize User-Agent with the initiating SDK first, independent package versions, runtime and OS details, and a 512-byte header budget.
- Sanitize diagnostic labels and fall back safely for invalid overrides; keep shared Core token requests isolated from downstream components.

## [0.0.3-beta]

- Default to non-blocking STS prefetch after two thirds of the remaining lifetime. The existing synchronous refresh and hard expiration checks continue to apply.
- Send the optional STS durationSeconds query parameter when configured (900 to 43200 seconds).

0.0.2-beta
- Use Core 0.0.9-beta transport settings and include the adapter artifact and version in requests to PAM and IDaaS.

0.0.1-beta
- Provides adapters for Tencent Cloud General and COS CredentialsProviders.
