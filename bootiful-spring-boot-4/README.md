# Bootiful Spring Boot 4 by Josh Long @ Spring I/O 2026

A comprehensive guide to modern Spring Boot 4 features and best practices, featuring topics from the Spring I/O 2026 conference talk.

## Core Features

### Data Management
- **Java Records** with Spring Data JDBC - Type-safe data handling with minimal boilerplate
- **Declarative REST Clients** using `@ImportHttpServices(Client.class)` annotations

### Resiliency Patterns
Built-in resiliency features with `@EnableResilientMethods` annotation:
- `@Retryable` - Automatic retry logic for failed operations
- `@ConcurrencyLimit` - Control concurrent operation execution

### Advanced Features
- **Dynamic Bean Registration** - Using the `BeanRegistrar` functional interface for runtime bean creation as below:

```java
class MyBeanRegistrar implements BeanRegistrar {
    @Override
    public void register(@NonNull BeanRegistry registry, @NonNull Environment env) {
        registry.registerBean(MyRunner.class);
    }
}
```
---

## Spring Security Authentication Mechanisms

### 1. One-Time Password (OTP) Authentication

Enable OTP-based authentication:

```java
@Bean
Customizer<HttpSecurity> httpSecurityCustomizer() {
    return http -> http.oneTimeTokenLogin(oneTimeTokenLoginConfigurer -> 
        oneTimeTokenLoginConfigurer.tokenGenerationSuccessHandler(
            (request, response, oneTimeToken) -> {
                response.getWriter().println("One-time token generated successfully!");
                IO.println("Generated one-time token: " + oneTimeToken.getTokenValue());
                response.sendRedirect("/dogs");
                response.setContentType(MediaType.TEXT_PLAIN_VALUE);
                IO.println("please go to http://localhost:8081/login/ott?token=" + oneTimeToken.getTokenValue());
            }
        )
    );
}
```

### 2. WebAuthn Authentication

Enable modern passwordless authentication:

```java
@Bean
Customizer<HttpSecurity> httpSecurityCustomizer() {
    return http -> http.webAuthn(webAuthnConfigurer -> 
        webAuthnConfigurer
            .allowedOrigins("http://localhost:8081")
            .rpName("Bootiful Spring Boot")
            .rpId("localhost")
    );
}
```

**Note:** Users must first register their passkey via the WebAuthn registration endpoint:
- Registration URL: `{base-url}/webauthn/register`

### 3. Multi-Factor Authentication (MFA)

Combine multiple authentication mechanisms:

```java
@Bean
Customizer<HttpSecurity> httpSecurityCustomizer() {
    return http -> http
        .webAuthn(webAuthnConfigurer -> 
            webAuthnConfigurer
                .allowedOrigins("http://localhost:8081")
                .rpName("Bootiful Spring Boot")
                .rpId("localhost")
        )
        .oneTimeTokenLogin(oneTimeTokenLoginConfigurer -> 
            oneTimeTokenLoginConfigurer.tokenGenerationSuccessHandler(
                (request, response, oneTimeToken) -> {
                    response.getWriter().println("One-time token generated successfully!");
                    IO.println("Generated one-time token: " + oneTimeToken.getTokenValue());
                    response.sendRedirect("/dogs");
                    response.setContentType(MediaType.TEXT_PLAIN_VALUE);
                    IO.println("please go to http://localhost:8081/login/ott?token=" + oneTimeToken.getTokenValue());
                }
            )
        );
}
```

### 4. Multi-Factor Authentication with Authorities

Configure MFA with specific authentication factors:

```java
@EnableMultiFactorAuthentication(authorities = {
    FactorGrantedAuthority.PASSWORD_AUTHORITY,
    FactorGrantedAuthority.OTT_AUTHORITY
})
@Configuration
class SecurityConfig {}
```

---

## References

- [Bootiful Spring Boot 4 by Josh Long @ Spring I/O 2026](https://www.youtube.com/watch?v=6zfuCPQzrwE)