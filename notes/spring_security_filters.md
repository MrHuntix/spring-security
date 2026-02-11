# 🔐 Spring Security Filter Deep Dive

This repo documents how Spring Security filters work, how to add your own, and how to think like Spring Security when dealing with authentication, authorization, and request processing.

---

## 📚 Table of Contents

- [Overview](#overview)
- [Default Filter Chain](#default-filter-chain)
- [Authentication Filters](#authentication-filters)
- [Custom Filter Example](#custom-filter-example)
- [Filter Matching & Ordering](#filter-matching--ordering)
- [Design Patterns](#design-patterns)
- [Debugging Tips](#debugging-tips)

---

## 📦 Overview

Spring Security works through a **chain of servlet filters** that process every request.  
Each filter:
- Handles a specific security concern (e.g. auth, CSRF, headers)
- Decides if it should act or skip based on request state

Spring configures these filters automatically via `HttpSecurity`.

---

## 🔄 Default Filter Chain

When you use `http.formLogin()` and `httpBasic()`, Spring typically registers:

1. `WebAsyncManagerIntegrationFilter`
2. `SecurityContextPersistenceFilter`
3. `HeaderWriterFilter`
4. `CsrfFilter`
5. `LogoutFilter`
6. `UsernamePasswordAuthenticationFilter`
7. `BasicAuthenticationFilter`
8. `RequestCacheAwareFilter`
9. `SecurityContextHolderAwareRequestFilter`
10. `AnonymousAuthenticationFilter`
11. `SessionManagementFilter`
12. `ExceptionTranslationFilter`
13. `FilterSecurityInterceptor`

---

## 🔐 Authentication Filters

| Filter                              | Triggers when...                                           |
|-------------------------------------|-------------------------------------------------------------|
| `UsernamePasswordAuthenticationFilter` | `POST /login` with form data                               |
| `BasicAuthenticationFilter`         | Header is `Authorization: Basic ...`                        |
| `BearerTokenAuthenticationFilter`   | Header is `Authorization: Bearer ...` (OAuth/JWT)           |
| `AnonymousAuthenticationFilter`     | No other authentication present → injects anonymous user   |

---

## 🧪 Custom Filter Example

```java
public class RequestTimingFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        filterChain.doFilter(request, response);
        long end = System.currentTimeMillis();
        logger.info("Request to " + request.getRequestURI() + " took " + (end - start) + " ms");
    }
}
