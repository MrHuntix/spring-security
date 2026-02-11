# Spring Security Authentication Flow: Filters, AuthenticationManager, and Providers

This document summarizes the role of filters, `AuthenticationManager`, and `AuthenticationProvider` in Spring Security — including how they interact, how to customize them, and best practices.

---

## 🔐 Core Flow

1. **Request enters Spring Security Filter Chain** (`FilterChainProxy`)
2. Matching **authentication filter** processes the request
3. The filter builds an `Authentication` object
4. It calls `authenticationManager.authenticate(authentication)`
5. The manager delegates to the correct `AuthenticationProvider`
6. If authentication succeeds:
   - Returns a fully authenticated `Authentication`
   - The filter sets this in `SecurityContextHolder`
   - Either continues the chain (`doFilter()`) or returns a response
7. If authentication fails:
   - `AuthenticationException` is thrown
   - Filter handles failure (clears context, sends 401, etc.)

---

## 🔁 Filters: Responsibilities

| Type                                   | Role                                     |
| -------------------------------------- | ---------------------------------------- |
| `UsernamePasswordAuthenticationFilter` | Handles form login                       |
| `BearerTokenAuthenticationFilter`      | Extracts and validates JWT/Bearer tokens |
| Custom filters                         | API keys, custom headers, etc.           |

Each filter typically:

- Builds an `Authentication` token
- Invokes `authenticationManager`
- Handles success or failure

You can write your own filter for custom logic, and choose to:

- Call `doFilter()` to let the request continue
- Return a response directly (e.g., with JWT)

---

## 🧠 AuthenticationManager & ProviderManager

Spring Security uses a `ProviderManager` as the default implementation of `AuthenticationManager`.

You can:

- Register multiple `AuthenticationProvider`s
- Let Spring Security route authentication tokens to the correct one

```java
@Bean
public AuthenticationManager authenticationManager() {
    return new ProviderManager(List.of(
        new JwtAuthenticationProvider(),
        new CustomHeaderAuthenticationProvider(),
        new DaoAuthenticationProvider() // default username/password
    ));
}
```

---

## 🧩 AuthenticationProvider Guidelines

- Implement `supports(Class<?>)` to match token types
- Throw `AuthenticationException` on failure
- Return a fully authenticated token with authorities
- Preserve request `details` if needed
- Keep the provider stateless and thread-safe

---

## ✅ After Authentication: What the Filter Should Do

### On Success:

```java
SecurityContextHolder.getContext().setAuthentication(authentication);
response.setStatus(200);
response.getWriter().write("{\"token\": \"abc123\"}");
```

- Do **not** call `filterChain.doFilter()` if you're returning a response directly
- Call `doFilter()` if you want the request to continue to other filters/controllers

### On Failure:

```java
SecurityContextHolder.clearContext();
response.sendError(401, "Unauthorized");
```

---

## 🔄 Should You Call `filterChain.doFilter()`?

| Scenario                                 | Call `doFilter()`? |
| ---------------------------------------- | ------------------ |
| JWT login endpoint                       | ❌ No               |
| Bearer token filter protecting resources | ✅ Yes              |
| API key auth that returns response       | ❌ No               |
| Form login flow                          | ✅ Yes              |

There are **no required cleanup filters** that must run after your custom filter, **as long as you're not depending on session management, CSRF, etc.**

---

## 🧠 Summary

| Component              | Role                                          |
| ---------------------- | --------------------------------------------- |
| Filter                 | Entry point, builds token, calls auth manager |
| AuthenticationManager  | Delegates to providers                        |
| AuthenticationProvider | Performs actual credential validation         |
| SecurityContextHolder  | Stores the result                             |

Spring Security gives you full control — you can:

- Add multiple providers
- Use different managers for different filters
- Decide whether to continue the chain or return immediately

---

## 🔗 Next Topics to Explore

- Spring Authorization Server internals
- Writing your own `AuthenticationSuccessHandler`
- Custom token generation strategies (JWT, opaque tokens)
- Stateless vs session-based authentication

---

Happy coding! 🎯

