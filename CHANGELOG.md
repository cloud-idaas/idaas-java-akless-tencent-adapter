0.0.3-beta
- Default to non-blocking STS prefetch after two thirds of the remaining lifetime. The existing synchronous refresh and hard expiration checks continue to apply.
- Send the optional STS durationSeconds query parameter when configured (900 to 43200 seconds).

0.0.2-beta
- Use Core 0.0.9-beta transport settings and include the adapter artifact and version in requests to PAM and IDaaS.

0.0.1-beta
- Provides adapters for Tencent Cloud General and COS CredentialsProviders.
