package efub.awa.moamoa.bank.support;

import efub.awa.moamoa.bank.entity.BankProduct;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

//BankProduct에는 생성자가 없어서, 테스트에서는 리플렉션으로 값을 채워 만든다.
public final class BankProductFixture {

    private BankProductFixture() {
    }

    //interestRate는 DB 저장값(소수) 기준이다. 예: "0.0340" = 3.4%
    public static BankProduct bankProduct(Long id, String name, String interestRate, String description,
                                          int durationDays, long minDeposit, long maxDeposit) {
        BankProduct product = BeanUtils.instantiateClass(BankProduct.class);
        ReflectionTestUtils.setField(product, "id", id);
        ReflectionTestUtils.setField(product, "name", name);
        ReflectionTestUtils.setField(product, "interestRate", new BigDecimal(interestRate));
        ReflectionTestUtils.setField(product, "description", description);
        ReflectionTestUtils.setField(product, "durationDays", durationDays);
        ReflectionTestUtils.setField(product, "minDeposit", minDeposit);
        ReflectionTestUtils.setField(product, "maxDeposit", maxDeposit);
        return product;
    }
}
