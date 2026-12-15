package efub.awa.moamoa.bank.dto;

import efub.awa.moamoa.bank.dto.request.SubscribeBankProductRequest;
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

class SubscribeBankProductRequestTest {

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
    @DisplayName("deposit이 있으면 통과한다 (범위 검사는 상품의 최소·최대 예치금으로 서비스에서 한다)")
    void valid() {
        assertThat(validator.validate(new SubscribeBankProductRequest(1000L))).isEmpty();
    }

    @Test
    @DisplayName("deposit이 없으면 'deposit: 예치금이 필요합니다.' 형식의 검증 실패")
    void nullRejected() {
        Set<ConstraintViolation<SubscribeBankProductRequest>> violations =
                validator.validate(new SubscribeBankProductRequest(null));

        assertThat(violations).hasSize(1);
        ConstraintViolation<SubscribeBankProductRequest> violation = violations.iterator().next();
        assertThat(violation.getPropertyPath().toString()).isEqualTo("deposit");
        assertThat(violation.getMessage()).isEqualTo("예치금이 필요합니다.");
    }
}
