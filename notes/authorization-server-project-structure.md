# Production-Grade Authorization Server
Platform Architecture & Wiring Guide

Target:
- Multiple OAuth grant types
- Bigtable storage
- First-party optimizations
- Clean separation of concerns
- Easy extensibility
- Large team maintainability


============================================================
Core Philosophy
============================================================

Provider      = authentication policy (grant logic)
TokenGenerator = token creation (JWT/claims/signing)
AuthorizationService = persistence
Repository    = client lookup
Config        = wiring only

NEVER mix responsibilities.


============================================================
Request Lifecycle (Mental Model)
============================================================

HTTP request
↓
Filter (token/authorize endpoint)
↓
AuthenticationManager (ProviderManager)
↓
Matching AuthenticationProvider
↓
OAuth2TokenGenerator
↓
OAuth2AuthorizationService.save()
↓
Response


============================================================
Recommended Package Structure
============================================================

com.company.authserver
│
├── config/                       ← wiring only
│   ├── SecurityConfig.java
│   ├── AuthorizationServerConfig.java
│   ├── TokenConfig.java
│   └── StorageConfig.java
│
├── provider/                     ← grant-specific logic ONLY
│   ├── clientcredentials/
│   │     ├── ClientCredentialsReuseAuthenticationProvider.java
│   │     └── ClientCredentialsValidator.java
│   │
│   ├── authorizationcode/
│   │     ├── AuthorizationCodeAuthenticationProvider.java
│   │     └── UserAuthenticationService.java
│   │
│   ├── refreshtoken/
│   │     └── RefreshTokenAuthenticationProvider.java
│   │
│   └── device/
│         └── DeviceCodeAuthenticationProvider.java
│
├── token/                        ← crypto only
│   ├── DefaultTokenGeneratorConfig.java
│   ├── JwtCustomizer.java
│   ├── ClaimsFactory.java
│   └── TokenProperties.java
│
├── storage/                      ← persistence only
│   ├── authorization/
│   │     ├── BigtableAuthorizationService.java
│   │     ├── AuthorizationSerializer.java
│   │     └── AuthorizationRowMapper.java
│   │
│   ├── client/
│   │     ├── BigtableRegisteredClientRepository.java
│   │     └── ClientRowMapper.java
│   │
│   └── schema/
│         └── BigtableSchema.java
│
├── service/                      ← shared business services
│   ├── ClientValidationService.java
│   ├── ScopeService.java
│   ├── RiskService.java
│   ├── RateLimitService.java
│   └── TokenReuseService.java
│
├── model/
│   ├── ClientMetadata.java
│   ├── DeviceInfo.java
│   └── TenantInfo.java
│
└── util/
├── JsonUtils.java
└── ClockProvider.java


============================================================
Layer Responsibilities
============================================================


------------------------------------------------------------
1. Providers (per grant)
------------------------------------------------------------

Rules:
- one provider per grant
- use supports() for routing
- NO if/else grant checks
- NO DB persistence
- NO JWT building

Responsibilities:
✔ validate client/user
✔ apply grant-specific rules
✔ call tokenGenerator
✔ optionally reuse tokens (client_credentials only)


Example:

ClientCredentialsReuseAuthenticationProvider

authenticate():
validate client
existing = authorizationService.findActive()
if exists → return existing
else → tokenGenerator.generate()


------------------------------------------------------------


------------------------------------------------------------
2. Token Layer
------------------------------------------------------------

Rules:
- no grant awareness
- no reuse logic
- only crypto + claims

Responsibilities:
✔ JWT signing
✔ expiry
✔ custom claims
✔ token formats


Token wiring:

@Bean
OAuth2TokenGenerator<?> tokenGenerator(JWKSource jwkSource) {
return new DelegatingOAuth2TokenGenerator(
new JwtGenerator(jwkSource),
new OAuth2AccessTokenGenerator(),
new OAuth2RefreshTokenGenerator()
);
}


Claims customization:

@Bean
OAuth2TokenCustomizer<JwtEncodingContext> jwtCustomizer() {
return ctx -> {
ctx.getClaims().claim("tenant_id", "xyz");
};
}


------------------------------------------------------------


------------------------------------------------------------
3. Storage Layer
------------------------------------------------------------

Rules:
- persistence only
- no auth logic
- idempotent save()

Responsibilities:
✔ save()
✔ remove()
✔ findByToken()
✔ findActiveByClient()


Implementation:

BigtableAuthorizationService
implements OAuth2AuthorizationService


IMPORTANT:
save() should be idempotent
(overwrite is fine)


------------------------------------------------------------


------------------------------------------------------------
4. Client Repository
------------------------------------------------------------

Responsibilities:
✔ client lookup
✔ secret retrieval
✔ metadata


Implementation:

BigtableRegisteredClientRepository
implements RegisteredClientRepository


------------------------------------------------------------


============================================================
Wiring Example
============================================================

SecurityConfig.java

@Bean
SecurityFilterChain authServerChain(HttpSecurity http) throws Exception {

    http.with(new OAuth2AuthorizationServerConfigurer(), c -> {});

    http.authenticationProvider(clientCredentialsProvider());
    http.authenticationProvider(authCodeProvider());
    http.authenticationProvider(refreshTokenProvider());

    return http.build();
}


@Bean
AuthenticationProvider clientCredentialsProvider() {
return new ClientCredentialsReuseAuthenticationProvider(
authorizationService,
tokenGenerator,
clientValidationService
);
}


============================================================
Token Reuse Strategy (client_credentials only)
============================================================

Inside ClientCredentialsReuseAuthenticationProvider:

1. lookup active token
2. if found → return it
3. else → mint new

Never put this logic in:
- TokenGenerator
- AuthorizationService


============================================================
Bigtable Storage Design (suggested)
============================================================

Table: oauth_authorizations

Row key:
authorizationId OR tokenHash

Columns:
clientId
principal
accessToken
refreshToken
scopes
expiresAt
attributes(json)


Indexes (secondary):
clientId+scopes+expiry  ← for fast reuse lookup


============================================================
Testing Strategy
============================================================

Unit tests:
- provider only
- mock storage
- mock token generator

Integration tests:
- full filter chain
- token issuance
- persistence verification

Load tests:
- reuse hit ratio
- latency
- Bigtable write reduction


============================================================
Golden Rules (print this)
============================================================

✔ one provider per grant
✔ storage only in AuthorizationService
✔ crypto only in TokenGenerator
✔ providers contain policy
✔ idempotent persistence
✔ avoid giant classes
✔ avoid grant-type conditionals
✔ keep components stateless


============================================================
End
============================================================
