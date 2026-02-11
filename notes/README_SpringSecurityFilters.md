
# 🔐 Spring Security Filter Deep Dive

This guide explains the internal workings of Spring Security filters, how they are structured, triggered, and customized.

---

## 📚 Table of Contents

- [Overview](#overview)
- [Default Filter Chain](#default-filter-chain)
- [Authentication Filters](#authentication-filters)
- [Filter Execution Order & Design Assumptions](#filter-execution-order--design-assumptions)
- [Filter Matching & Ordering](#filter-matching--ordering)
- [Design Patterns](#design-patterns)
- [Custom Filter Example](#custom-filter-example)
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

## 🔢 Filter Execution Order & Design Assumptions

Spring Security filters are executed **in a specific order**, but each one is **designed with assumptions** about what kind of request it should handle.

✅ **Key Insight**:  
**Every filter in the chain is invoked** — but it decides for itself whether to act or skip.

| Filter                           | Assumption                                             |
|----------------------------------|--------------------------------------------------------|
| `UsernamePasswordAuthenticationFilter` | Expects a `POST` to `/login` with `username` & `password` |
| `BasicAuthenticationFilter`     | Expects a `Basic` header with base64 credentials       |
| `CsrfFilter`                    | Expects a state-changing request with CSRF token       |
| `AnonymousAuthenticationFilter` | Runs only if no authentication is found                |
| `ExceptionTranslationFilter`    | Catches any thrown security exceptions                 |

This **self-skipping behavior** gives Spring Security flexibility, composability, and safety.

---

## ⚙️ Filter Matching & Ordering

Spring executes **all filters** in the `SecurityFilterChain`, but:

- Each filter **checks if it should act** (e.g. looks at headers or paths)
- **Order matters**: Authentication must happen before authorization
- Use:
  - `addFilterBefore(...)`
  - `addFilterAfter(...)`
  - `addFilterAt(...)`

---

## 🧠 Design Patterns Used

| Pattern                    | Usage                                                   |
|----------------------------|----------------------------------------------------------|
| Chain of Responsibility    | Filters are chained — each decides whether to act        |
| Decorator Pattern          | Filters can wrap request/response with new behavior      |
| Strategy Pattern           | Auth manager, decision voters, entry points, etc.        |
| Template Method            | `OncePerRequestFilter` defines doFilter logic            |

---

## 🧪 Custom Filter Example

### Use Case: Log how long each request takes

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
```

Register it in your config:

```java
http.addFilterBefore(new RequestTimingFilter(), UsernamePasswordAuthenticationFilter.class);
```

---

## 🪛 Debugging Tips

```properties
# application.properties
logging.level.org.springframework.security=DEBUG
```

See full filter chain, authentication decisions, exceptions, etc.

You can also inspect filters programmatically:

```java
@Autowired FilterChainProxy proxy;
@PostConstruct
public void showFilters() {
    proxy.getFilterChains().forEach(chain -> {
        System.out.println("Chain: " + chain);
        chain.getFilters().forEach(f -> System.out.println("  - " + f.getClass().getSimpleName()));
    });
}
```

---

## 💬 Questions?

Open an issue or extend this with:
- JWT authentication filter
- Tenant-aware filter
- API CSRF bypass filter
