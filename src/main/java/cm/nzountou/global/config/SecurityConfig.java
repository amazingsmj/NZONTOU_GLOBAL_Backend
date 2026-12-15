package cm.nzountou.global.config;

import cm.nzountou.global.modules.auth.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration de sécurité stateless fail-closed pour l'API NZOUNTOU GLOBAL.
 * - JWT Bearer stateless pour Mobile/API (exempt de CSRF car non envoyé automatiquement par le navigateur)
 * - CookieCsrfTokenRepository (X-XSRF-TOKEN) actif dès qu'une requête s'authentifie par cookie Web HttpOnly
 * - Swagger/OpenAPI automatiquement fermé lorsque swagger-ui.enabled=false (prod-ovh)
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final NzountouProperties properties;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final boolean swaggerEnabled;

    public SecurityConfig(
            NzountouProperties properties,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            @Value("${springdoc.swagger-ui.enabled:true}") boolean swaggerEnabled
    ) {
        this.properties = properties;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.swaggerEnabled = swaggerEnabled;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookieCustomizer(c -> c.sameSite("Lax").secure(true));

        RequestMatcher bearerPresent = request -> {
            String auth = request.getHeader("Authorization");
            return auth != null && auth.startsWith("Bearer ");
        };
        RequestMatcher statelessPublicPosts = new OrRequestMatcher(
                new AntPathRequestMatcher("/api/v1/auth/otp/**", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/login", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/refresh", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/logout", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/listings/*/wa-click", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/webhooks/**")
        );

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepo)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers(bearerPresent, statelessPublicPosts)
            )
            .cors(Customizer.withDefaults())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .headers(headers -> headers
                .referrerPolicy(rp -> rp.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(fo -> fo.deny())
            )
            .exceptionHandling(eh -> eh.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/meta/**").permitAll();
                auth.requestMatchers(HttpMethod.GET, "/api/v1/listings", "/api/v1/listings/*", "/api/v1/listings/*/share", "/r/*").permitAll();
                auth.requestMatchers(HttpMethod.POST, "/api/v1/auth/otp/**", "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll();
                auth.requestMatchers(HttpMethod.POST, "/api/v1/listings/*/wa-click").permitAll();
                auth.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll();
                if (swaggerEnabled) {
                    auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                }
                auth.anyRequest().authenticated();
            })
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.getSecurity().getAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "X-XSRF-TOKEN", "X-Requested-With"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Authentification gérée par JwtAuthenticationFilter");
        };
    }
}
