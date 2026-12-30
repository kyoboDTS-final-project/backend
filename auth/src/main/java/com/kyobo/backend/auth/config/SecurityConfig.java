package com.kyobo.backend.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import java.time.Duration;
import java.util.UUID;

@Configuration
public class SecurityConfig {
        @Bean
        @Order(1)
        SecurityFilterChain authorizationServerChain(
                        HttpSecurity http,
                        @Value("${app.oauth2.web.frontend-login-uri}") String frontendLoginUri)
                        throws Exception {
                http
                                .oauth2AuthorizationServer(server -> {
                                        http.securityMatcher(server.getEndpointsMatcher());
                                        server.oidc(Customizer.withDefaults());
                                })
                                .cors(Customizer.withDefaults())
                                .authorizeHttpRequests(auth -> auth
                                                .anyRequest().authenticated())
                                .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                                                new LoginUrlAuthenticationEntryPoint(frontendLoginUri),
                                                new MediaTypeRequestMatcher(MediaType.TEXT_HTML)));
                return http.build();
        }

        @Bean
        @Order(2)
        SecurityFilterChain loginChain(HttpSecurity http, LoginResponseHandler handler) throws Exception {
                http
                                .cors(Customizer.withDefaults())
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/csrf", "/error").permitAll()
                                                .requestMatchers(HttpMethod.POST, "/signup").permitAll()
                                                .anyRequest().authenticated())
                                .formLogin(form -> form
                                                .loginProcessingUrl("/login")
                                                .usernameParameter("email")
                                                .successHandler(handler::onSuccess)
                                                .failureHandler(handler::onFailure))
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint(handler::onUnauthenticated)
                                                .accessDeniedHandler(handler::onDenied));

                return http.build();
        }

        @Bean
        PasswordEncoder passwordEncoder() {
                return PasswordEncoderFactories.createDelegatingPasswordEncoder();
        }

        @Bean
        RegisteredClientRepository clients(
                        @Value("${app.oauth2.web.redirect-uri}") String redirectUri,
                        @Value("${app.oauth2.web.post-logout-redirect-uri}") String postLogoutRedirectUri) {

                RegisteredClient web = RegisteredClient.withId(UUID.randomUUID().toString())
                                .clientId("web")
                                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                                .redirectUri(redirectUri)
                                .postLogoutRedirectUri(postLogoutRedirectUri)
                                .scope(OidcScopes.OPENID)
                                // TODO: 운영 배포 시 주석처리
                                .tokenSettings(TokenSettings.builder()
                                                .accessTokenTimeToLive(Duration.ofDays(30))
                                                .build())
                                .build();
                return new InMemoryRegisteredClientRepository(web);
        }
}
