package cm.nzountou.global.config;

import cm.nzountou.global.modules.iam.JwtAuthenticationFilter;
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
 * Configuration de sécurité stateless fail-closed pour l'API modulaire Option A NZOUNTOU GLOBAL.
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
            @Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerEnabled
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
                new AntPathRequestMatcher("/api/v1/auth/register", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/login", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/refresh", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/auth/logout", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/feed/*/wa-click", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/feed/*/report-unavailable", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/events/*/registrations", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/travel/*/files", HttpMethod.POST.name()),
                new AntPathRequestMatcher("/api/v1/ps/*/quote", HttpMethod.POST.name()),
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
                auth.requestMatchers(HttpMethod.GET,
                        "/api/v1/health", "/api/v1/meta/**", "/r/*", "/actuator/health",
                        "/api/v1/feed", "/api/v1/feed/*",
                        "/api/v1/immo", "/api/v1/immo/*",
                        "/api/v1/auto", "/api/v1/auto/*",
                        "/api/v1/events", "/api/v1/events/*",
                        "/api/v1/travel", "/api/v1/travel/*",
                        "/api/v1/ps", "/api/v1/ps/*",
                        "/api/v1/media/assets/*/*"
                ).permitAll();
                auth.requestMatchers(HttpMethod.POST,
                        "/api/v1/auth/otp/**", "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout",
                        "/api/v1/feed/*/wa-click", "/api/v1/feed/*/report-unavailable",
                        "/api/v1/events/*/registrations", "/api/v1/travel/*/files", "/api/v1/ps/*/quote",
                        "/api/v1/webhooks/workers/media-scan"
                ).permitAll();
                if (swaggerEnabled) {
                    auth.requestMatchers("/", "/favicon.ico", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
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
