package efub.awa.moamoa.global.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RefreshTokenCookieProvider {

    public static final String COOKIE_NAME = "refreshToken";

    private final JwtProvider jwtProvider;

    //쿠키 전송 정책은 프로파일별 설정(app.cookie.*)을 따른다.
    //로컬(localhost, http)은 Lax/비보안, 프론트와 도메인이 다른 배포는 None/보안으로 올려 교차 사이트 전송을 허용한다.
    @Value("${app.cookie.same-site}")
    private String sameSite;

    @Value("${app.cookie.secure}")
    private boolean secure;

    //Refresh Token을 담은 HttpOnly 쿠키
    public ResponseCookie create(String refreshToken) {
        return ResponseCookie.from(COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/")
                .maxAge(Duration.ofSeconds(jwtProvider.getRefreshTokenExpirationSeconds()))
                .build();
    }

    //쿠키 삭제용 (Max-Age=0)
    public ResponseCookie expire() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
    }
}
