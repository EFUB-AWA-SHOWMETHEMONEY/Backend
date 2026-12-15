package efub.awa.moamoa.notification.dto;

import efub.awa.moamoa.notification.dto.request.NotificationSettingRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationSettingRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("true / false는 통과한다")
    void booleanValuesValid() {
        assertThat(validator.validate(new NotificationSettingRequest(true))).isEmpty();
        assertThat(validator.validate(new NotificationSettingRequest(false))).isEmpty();
    }

    @Test
    @DisplayName("enabled가 없으면 'enabled: 알림 수신 여부는 필수입니다.' 형식의 검증 실패")
    void nullRejected() {
        Set<ConstraintViolation<NotificationSettingRequest>> violations =
                validator.validate(new NotificationSettingRequest(null));

        assertThat(violations).hasSize(1);
        ConstraintViolation<NotificationSettingRequest> violation = violations.iterator().next();
        assertThat(violation.getPropertyPath().toString()).isEqualTo("enabled");
        assertThat(violation.getMessage()).isEqualTo("알림 수신 여부는 필수입니다.");
    }
}
