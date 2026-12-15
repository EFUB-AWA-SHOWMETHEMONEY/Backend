package efub.awa.moamoa.global.config;

import efub.awa.moamoa.global.security.JwtAuthenticationEntryPoint;
import efub.awa.moamoa.global.security.JwtAuthenticationFilter;
import efub.awa.moamoa.global.security.JwtProvider;
import efub.awa.moamoa.global.security.oauth2.CustomOAuth2UserService;
import efub.awa.moamoa.global.security.oauth2.OAuth2AuthenticationFailureHandler;
import efub.awa.moamoa.global.security.oauth2.OAuth2AuthenticationSuccessHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.websocket.allowed-origins}")
    private String[] allowedOrigins;

    //인증이 필요한 API(로그아웃)만 막고 나머지는 열어 둠 (다른 도메인 API의 인증 적용은 협의 후 수정)
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           JwtProvider jwtProvider,
                                           JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                                           CustomOAuth2UserService customOAuth2UserService,
                                           OAuth2AuthenticationSuccessHandler oAuth2SuccessHandler,
                                           OAuth2AuthenticationFailureHandler oAuth2FailureHandler, CorsConfigurationSource corsConfigurationSource) throws Exception {
        http

                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/ws/**",
                                "/api/auth/signup", "/api/auth/login",
                                "/api/auth/social/**", "/api/auth/reissue").permitAll()
                        //닉네임 중복확인: 회원가입/소셜 추가가입 중에는 Access Token이 없으므로 공개 API
                        //(닉네임은 광장 등에서 이미 공개되는 정보이므로 새로 노출되는 정보 없음)
                        .requestMatchers(HttpMethod.GET, "/api/members/nickname-check").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                //@Component로 등록하면 서블릿 필터로 중복 등록되므로 여기서 직접 생성
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider), UsernamePasswordAuthenticationFilter.class)
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo.userService(customOAuth2UserService))
                        .successHandler(oAuth2SuccessHandler)
                        .failureHandler(oAuth2FailureHandler));

        return http.build();
    }

    //CORS: 허용 출처는 WebSocket과 같은 설정(app.websocket.allowed-origins, 환경변수 WS_ALLOWED_ORIGINS)을 쓴다.
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of(allowedOrigins));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
