# Authorization Server – Platform Design Summary

Built using:
- Spring Security
- Spring Authorization Server

Audience:
- Platform / Infra / Identity teams
- Multi-grant OAuth systems
- High scale
- Custom storage (Bigtable)
- Delegation / OBO flows
- Backward compatibility constraints


============================================================
Mental Model (Most Important)
============================================================

Provider      = policy / validation / orchestration
TokenGenerator = crypto only (JWT, expiry, claims)
AuthorizationService = persistence only
Principal     = runtime identity model

NEVER mix responsibilities.


============================================================
Request Lifecycle
============================================================

HTTP Request
↓
Token/Authorize Filter
↓
AuthenticationManager (ProviderManager)
↓
Matching AuthenticationProvider
↓
OAuth2TokenGenerator (mint token)
↓
OAuth2AuthorizationService.save()
↓
Response


============================================================
AuthenticationManager & Providers
============================================================

Facts:
- ProviderManager loops providers
- supports() decides routing
- first matching provider handles

Rules:
✔ one provider per grant
❌ no grant-type if/else inside provider

Example:

ClientCredentialsReuseAuthenticationProvider
AuthorizationCodeAuthenticationProvider
RefreshTokenAuthenticationProvider

This keeps logic isolated and scalable.


============================================================
Custom Providers
============================================================

Provider responsibilities:
✔ validate client/user
✔ apply grant-specific rules
✔ call TokenGenerator
✔ optionally reuse tokens (client_credentials only)

Provider must NOT:
❌ sign JWT
❌ persist tokens
❌ hash secrets
❌ contain storage logic

Providers should orchestrate services only.


============================================================
Token Generation
============================================================

Use:
OAuth2TokenGenerator

DO NOT:
new OAuth2AccessToken(...)

Why:
Generator automatically handles:
✔ signing
✔ expiry
✔ refresh tokens
✔ future compatibility

Example:

tokenGenerator.generate(context)


============================================================
Token Reuse (Client Credentials Only)
============================================================

Goal:
Avoid minting new tokens if still valid.

Correct placement:
✔ inside ClientCredentials provider ONLY
❌ not TokenGenerator (would affect all grants)
❌ not AuthorizationService

Flow:

Provider:
existing = authorizationService.findActive(...)
if exists → reuse
else → generate new

AuthorizationService.save() should be idempotent.


============================================================
Storage Layer (Bigtable)
============================================================

Implement:
OAuth2AuthorizationService

Spring automatically calls:
- save()
- findByToken()
- remove()

You NEVER call save manually.

Rules:
✔ persistence only
✔ idempotent writes
❌ no business logic

Only ONE bean allowed.

If multiple stores needed:
→ use delegating/routing service.


============================================================
Secret Validation
============================================================

DO NOT validate secrets inside provider.

Instead:

Provider
↓
ClientValidationService
↓
SecretValidator

Benefits:
✔ pluggable (BCrypt, HSM, Vault, mTLS, JWT, etc.)
✔ testable
✔ cleaner design


============================================================
ID Token Handling
============================================================

Spec behavior:
ID tokens are for USER identity only.

So:

authorization_code → access + id token
client_credentials → access only

But if backward compatibility requires:

✔ generate custom JWT manually
✔ return via additionalParameters

Example:

return new OAuth2AccessTokenAuthenticationToken(
client,
principal,
accessToken,
null,
Map.of("id_token", customJwt)
);

Do NOT use Spring’s OIDC generator for machine tokens.


============================================================
Delegation / On-Behalf-Of (Partner → Merchant)
============================================================

Scenario:
Partner acts for Merchant.

Need:
- both identities represented
- introspection shows both

Solution:
ONE token with BOTH identities.

JWT claims:

sub  = merchant
azp  = partner
act  = { sub: partner }

Implement via JwtCustomizer.


============================================================
Multiple Principals (Runtime)
============================================================

Claims are NOT principals.

Principal can be any object.

Correct design:

DelegationPrincipal
├─ PartnerPrincipal
└─ MerchantPrincipal

Return this from provider:

return new OAuth2AccessTokenAuthenticationToken(
client,
delegationPrincipal,
token
);

Benefits:
✔ strongly typed
✔ cleaner authorization logic
✔ no claim parsing


============================================================
Claims Customization
============================================================

Use:

OAuth2TokenCustomizer<JwtEncodingContext>

NOT provider logic.

Example:

if ACCESS_TOKEN:
claims.sub(merchantId)
claims.claim("azp", partnerId)
claims.claim("act", {sub: partnerId})

Keeps token logic centralized.


============================================================
AuthorizationService Rules
============================================================

Spring ALWAYS calls save() after issuance.

It does NOT detect reuse automatically.

Therefore:
✔ make save() idempotent
✔ overwrite is fine

Do NOT try to skip saves manually.


============================================================
Recommended Project Structure
============================================================

config/
provider/
token/
storage/
service/
model/
util/

Separation:

provider → auth rules
token → crypto
storage → DB
service → validations
model → principals


============================================================
Golden Rules (Print These)
============================================================

✔ one provider per grant
✔ providers contain policy only
✔ generator handles crypto only
✔ authorization service handles storage only
✔ secret validation in dedicated service
✔ reuse logic only where needed
✔ composite principals for multi-identity
✔ use claims for wire format
✔ keep components stateless
✔ avoid giant classes


============================================================
Quick Decisions Cheat Sheet
============================================================

Custom validation? → Provider + service
Custom JWT claims? → JwtCustomizer
Token reuse? → Provider (grant specific)
Persistence? → AuthorizationService
Multiple stores? → Delegating service
Multiple identities? → Composite principal
Backward-compatible id_token? → manual JWT


============================================================
End
============================================================
