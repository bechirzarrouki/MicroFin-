package tn.esprit.gbb.notification;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import java.util.Collection;
import java.util.Map;
@Configuration @EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    @Bean SecurityFilterChain httpSecurity(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(requests -> requests.anyRequest().permitAll()).build();
    }
    private final JwtDecoder decoder;
    private final RestClient kyc;
    public record MerchantIdentity(Long id) { }
    public WebSocketConfig(@Value("${microfin.kyc-url:http://kyc-service:8081}") String kycUrl) {
        this.kyc = RestClient.create(kycUrl);
        NimbusJwtDecoder jwt = NimbusJwtDecoder.withJwkSetUri(
            "http://keycloak:8180/realms/microfin/protocol/openid-connect/certs").build();
        jwt.setJwtValidator(JwtValidators.createDefaultWithIssuer("http://localhost:8180/realms/microfin"));
        this.decoder = jwt;
    }
    @Override public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
    @Override public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("http://localhost:4200", "http://127.0.0.1:4200");
    }
    @Override public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor headers = StompHeaderAccessor.wrap(message);
                if (headers.getCommand() == StompCommand.SEND)
                    throw new AccessDeniedException("Clients cannot publish notification topics");
                if (headers.getCommand() != StompCommand.CONNECT && headers.getCommand() != StompCommand.SUBSCRIBE)
                    return message;
                String authorization = headers.getFirstNativeHeader("Authorization");
                if (authorization == null || !authorization.startsWith("Bearer "))
                    throw new AccessDeniedException("Bearer token required for notifications");
                Jwt jwt = decoder.decode(authorization.substring(7));
                Map<String, Object> access = jwt.getClaimAsMap("realm_access");
                Collection<?> roles = access != null && access.get("roles") instanceof Collection<?> values
                    ? values : java.util.List.of();
                boolean staff = roles.contains("ADMIN") || roles.contains("ANALYST");
                boolean merchant = roles.contains("MERCHANT");
                if (!staff && !merchant)
                    throw new AccessDeniedException("Notification subscription requires a project role");
                if (headers.getCommand() == StompCommand.SUBSCRIBE &&
                    (headers.getDestination() == null ||
                        !headers.getDestination().matches("/topic/notifications/[0-9]+")))
                    throw new AccessDeniedException("Invalid notification destination");
                if (headers.getCommand() == StompCommand.SUBSCRIBE && !staff) {
                    try {
                        MerchantIdentity own = kyc.get().uri("/api/merchants/user/{userId}", jwt.getSubject())
                            .retrieve().body(MerchantIdentity.class);
                        if (own == null || !headers.getDestination().equals("/topic/notifications/" + own.id()))
                            throw new AccessDeniedException("Cannot subscribe to another merchant");
                    } catch (org.springframework.web.client.RestClientException e) {
                        throw new AccessDeniedException("Merchant identity is unavailable", e);
                    }
                }
                return message;
            }
        });
    }
}
