# Authorization Server – Platform Architecture Guide

Built on:
- Spring Security
- Spring Authorization Server

Goal:
- Clean separation of concerns
- Grant-specific behavior
- Pluggable storage (Bigtable/DB/Redis)
- Extensible for future OAuth flows
- Easy to test and scale


------------------------------------------------------------
High-Level Flow
------------------------------------------------------------

HTTP Request
↓
TokenEndpointFilter / AuthorizationEndpointFilter
↓
AuthenticationManager (ProviderManager)
↓
Matching AuthenticationProvider (grant specific)
↓
OAuth2TokenGenerator (create token)
↓
OAuth2AuthorizationService (persist)
↓
Response JSON


------------------------------------------------------------
Core Design Principles
------------------------------------------------------------

1. Provider = business logic (grant behavior)
2. TokenGenerator = crypto only (JWT/claims/expiry)
3. AuthorizationService = storage only
4. One provider per grant
5. No grant-type conditionals inside providers
6. Keep components stateless


------------------------------------------------------------
Recommended Package Structure
------------------------------------------------------------

com.company.authserver
│
├─ config/
│   ├─ SecurityConfig.java
│   ├─ AuthorizationServerConfig.java
│   └─ BeansConfig.java
│
├─ provider/                  <-- grant-specific auth logic
│   ├─ clientcredentials/
│   │     └─ ClientCredentialsReuseAuthenticationProvider.java
│   │
│   ├─ authorizationcode/
│   │     └─ AuthorizationCodeAuthenticationProvider.java
│   │
│   ├─ refreshtoken/
│   │     └─ RefreshTokenAuthenticationProvider.java
│   │
│   └─ device/
│         └─ DeviceCodeAuthenticationProvider.java
│
├─ token/                     <-- token creation only
│   ├─ DefaultTokenGeneratorConfig.java
│   ├─ CustomJwtCustomizer.java
│   └─ ClaimsFactory.java
│
├─ storage/                   <-- persistence only
│   ├─ BigtableAuthorizationService.java
│   ├─ BigtableSchema.java
│   └─ AuthorizationRowMapper.java
│
├─ client/
│   ├─ BigtableRegisteredClientRepository.java
│   └─ ClientCacheService.java
│
├─ service/
│   ├─ ClientValidationService.java
│   ├─ ScopeValidationService.java
│   └─ RiskEvaluationService.java
│
└─ util/
└─ SerializationUtils.java


------------------------------------------------------------
Responsibilities by Layer
------------------------------------------------------------


### AuthenticationProvider (per grant)

Responsibilities:
- Validate client/user
- Apply business rules
- Decide reuse vs new
- Call tokenGenerator

Must NOT:
- store tokens
- sign JWT
- call DB directly for persistence


Example:

ClientCredentialsReuseAuthenticationProvider

authenticate():
validate client
check Bigtable for active token
if exists → return existing
else → tokenGenerator.generate()


------------------------------------------------------------


### OAuth2TokenGenerator

Responsibilities:
- Create JWT
- Expiry
- Claims
- Signing

Must NOT:
- know grant types
- reuse tokens
- talk to DB


Example:

@Bean
OAuth2TokenGenerator<?> tokenGenerator(JWKSource jwk) {
return new DelegatingOAuth2TokenGenerator(
new JwtGenerator(jwk),
new OAuth2AccessTokenGenerator(),
new OAuth2RefreshTokenGenerator()
);
}


------------------------------------------------------------


### OAuth2AuthorizationService

Responsibilities:
- save()
- remove()
- findByToken()
- findById()

Storage implementation:
- Bigtable
- Postgres
- Redis
- etc

Must NOT:
- decide reuse
- validate clients
- generate tokens


Example:

BigtableAuthorizationService implements OAuth2AuthorizationService


------------------------------------------------------------


------------------------------------------------------------
Grant Strategy Pattern (IMPORTANT)
------------------------------------------------------------

Each grant has its own provider.

ProviderManager routes automatically using supports().


ClientCredentialsReuseAuthenticationProvider
supports(ClientCredentialsToken.class)

AuthorizationCodeAuthenticationProvider
supports(AuthorizationCodeToken.class)

RefreshTokenAuthenticationProvider
supports(RefreshTokenToken.class)


NEVER:

if (grantType == X)


ALWAYS:

separate providers


------------------------------------------------------------


------------------------------------------------------------
Token Reuse Strategy (Client Credentials Only)
------------------------------------------------------------

Allowed:
- first party
- short TTL
- same scopes

Flow:

Provider:
existing = authorizationService.findActive(...)
if present → return existing token
else → mint new

AuthorizationService.save() should be idempotent.


------------------------------------------------------------


------------------------------------------------------------
Testing Strategy
------------------------------------------------------------

Unit test:
- each provider independently
- storage mocked
- generator mocked

Integration test:
- full filter chain
- token issuance
- Bigtable persistence

Load test:
- token reuse hit ratio
- Bigtable write reduction
- latency


------------------------------------------------------------


------------------------------------------------------------
Mental Model Summary
------------------------------------------------------------

Provider      = policy
Generator     = crypto
Authorization = storage

Keep them separate forever.


------------------------------------------------------------
End
------------------------------------------------------------
