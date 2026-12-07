---
applyTo: "**/config/**,**/security/**,**/filters/**,**/interceptors/**"
---

# Config Instructions

## Package Structure

```
config/
├── security/          # OAuth2 security filter chains
├── filters/           # Servlet filters (CSP, CSRF, multipart, etc.)
├── interceptors/      # Spring MVC interceptors
├── resolvers/         # OAuth2 request resolvers
└── ...                # Feature flags, factories, managers, other config
```

## Security Configuration

The application uses OAuth2 security filter chains with GOV.UK One Login, ordered by specificity:

| Config | Order | Matches | Purpose |
|--------|-------|---------|---------|
| `CrossSiteEntrySecurityConfig` | 0 | `/cross-site-entry/**` | Stateless, public, POST-only, no CSRF: POSTs from other sites (e.g. Encoded's payment return) that only redirect |
| `LandlordSecurityConfig` (ID verification chain) | 1 | `/id-verification/**` and identity-verifying landlord steps | Identity verification with elevated trust level |
| `LettingAgentSecurityConfig` | 2 | `/landlord/letting-agent/**` | Anonymous-only letting agent routes |
| `LandlordSecurityConfig` (main chain) | 3 | `/landlord/**` | Landlord routes with session management |
| `LocalCouncilSecurityConfig` | 4 | `/local-council/**` | Local council routes |
| `ActingAsLandlordSecurityConfig` | 5 | `/system-operator/landlord/**` | System operators acting as a landlord |
| `DefaultSecurityConfig` | LOWEST | Everything else | Public routes, CSP, permissions policy |

**Key features:**
- `@EnableMethodSecurity` enables `@PreAuthorize` annotations on controllers
- `UserServiceFactory.create(roleIssuer, ...)` provides pluggable role mapping per user type. Pass `requiredRegistrationId`
  to only grant roles to users who signed in through that client registration (see `OAuthRegistrationIds.kt`)
- The local council chain only accepts Internal Access (`internal-access`) sign-ins: sessions signed in through One Login
  are treated as signed out there (`RegistrationIdFilteringSecurityContextRepository`)
- Public endpoints (assets, health, error, cookies) are explicitly permitted

## Filters

| Filter | Purpose | Positioned |
|--------|---------|-----------|
| `CSPNonceFilter` | Generates per-request nonce for Content Security Policy | Before `HeaderWriterFilter` |
| `ErrorDispatchHeaderWriterFilter` | Writes our security headers (CSP, Permissions-Policy, Cache-Control, etc.) on error dispatches, which Spring's `HeaderWriterFilter` skips | After `HeaderWriterFilter` (default chain) |
| `OauthTokenSecondaryValidatingFilter` | Validates OAuth2 token acceptability | After `SecurityContextHolderFilter` |
| `MultipartFormDataFilter` | Extracts CSRF token from multipart form data | Before `CsrfFilter` |
| `InvalidCoreIdentityFilter` | Catches identity verification failures | After OAuth validation |
| `RedirectOnlyFilter` | Replaces any non-redirect response on the cross-site entry chain with a bodiless error (keeping an error status, otherwise 500), so the error page isn't rendered | After `HeaderWriterFilter` |
| `TrailingSlashFilterConfiguration` | 308 redirect for trailing slash normalisation | Highest precedence |

## Interceptors

Interceptors implement `HandlerInterceptor` and are registered via `WebMvcConfigurer`:

```kotlin
@PrsdbWebConfiguration
class MyInterceptorConfig(private val myService: MyService) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry
            .addInterceptor(MyInterceptor(myService))
            .order(InterceptorOrder.HEADERS_AND_ATTRIBUTES.value)
    }
}
```

Every interceptor must be registered with an explicit `InterceptorOrder`. `preHandle` runs in ascending order and stops
at the first interceptor that returns `false`, so:
- `HEADERS_AND_ATTRIBUTES` — interceptors that set response headers or model attributes (run first)
- `REDIRECT` — interceptors that may redirect and return `false` from `preHandle` (run last)

Existing interceptors:
- `BackLinkInterceptor` (`HEADERS_AND_ATTRIBUTES`) — stores/retrieves back URL via query parameter
- `PlausibleInterceptor` (`HEADERS_AND_ATTRIBUTES`) — adds Plausible analytics attributes to the model
- `RobotsTagInterceptor` (`HEADERS_AND_ATTRIBUTES`) — adds `X-Robots-Tag: noindex, nofollow` to every response so search engines don't index the service
- `MaintenanceInterceptor` (`REDIRECT`) — redirects every request except assets, the healthcheck and the maintenance page itself to the maintenance page. Active only with `@Profile("maintenance-mode")`
- `LettingAgentAccessInterceptor` (`REDIRECT`) — redirects letting agent routes when access is no longer valid

## Custom Annotations for Config Classes

Use the project's custom annotations instead of plain Spring annotations:
- `@PrsdbWebConfiguration` — for web server configuration beans
- `@PrsdbTaskConfiguration` — for scheduled task configuration beans

## Feature Flag Config Validation

`FeatureFlagConfig` enforces strict consistency between YAML configuration and code constants at startup:
- All flags in `application.yml` must have a corresponding constant in `FeatureFlagNames.kt`
- All constants in `FeatureFlagNames.kt` must exist in `application.yml`
- Same enforcement applies to release names via `FeatureFlagReleaseNames.kt`
- Throws `IllegalStateException` on mismatch, preventing config drift

## Profile-Specific Configuration

| Profile | File | Purpose |
|---------|------|---------|
| (default) | `application.yml` | Base configuration |
| `local` | `application-local.yml` | Local dev (local DB, Redis, Flyway, no template caching) |
| `integration` | `application-integration.yml` | Integration environment with feature flags |
| `maintenance-mode` | (programmatic) | Activates maintenance interceptor |
