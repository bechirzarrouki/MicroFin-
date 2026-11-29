package tn.esprit.gbb.gateway;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                .pathMatchers("/api/me/**").hasRole("MERCHANT")
                .pathMatchers(HttpMethod.POST, "/api/merchants").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/merchants/*/documents/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/loans/products").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PUT, "/api/loans/products/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/loans/products/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/api/wallets/*/status").hasRole("ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/wallets/*/credit").hasRole("ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/wallets/*/debit").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/wallets/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/scores/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/merchants/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/transactions/*/refunds").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/notifications/*").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/api/merchants/*/review").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/api/loans/*/decision").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/loans/*/auto-decision").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/loans/*/disburse").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/transactions/*/approve").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/api/fraud/alerts/*").hasAnyRole("ANALYST", "ADMIN")
                .pathMatchers(HttpMethod.POST, "/api/fraud/blacklist").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/api/fraud/blacklist/*").hasRole("ADMIN")
                .pathMatchers("/api/**").hasAnyRole("ADMIN", "ANALYST")
                .anyExchange().denyAll())
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(authenticationConverter())))
            .build();
    }

    private ReactiveJwtAuthenticationConverter authenticationConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::roles);
        return converter;
    }

    private Flux<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> access = jwt.getClaimAsMap("realm_access");
        if (access == null || !(access.get("roles") instanceof Collection<?> values)) return Flux.empty();
        return Flux.fromIterable(values).map(Object::toString)
            .filter(Set.of("ADMIN", "ANALYST", "MERCHANT")::contains)
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role));
    }
}
