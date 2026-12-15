package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankProduct;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;

//실제 DB(H2)로 상품 저장과 정렬을 확인한다. 테스트 프로필은 Flyway를 끄므로 시드 상품은 들어 있지 않다.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BankProductRepositoryTest {

    @Autowired
    private BankProductRepository bankProductRepository;
    @Autowired
    private EntityManager em;

    @Test
    @DisplayName("상품은 이름이 아니라 id 오름차순으로 조회된다")
    void findAllByOrderByIdAsc() {
        //이름순으로 정렬하면 순서가 뒤바뀌도록 "나"를 먼저 저장한다.
        BankProduct first = bankProductRepository.save(
                bankProduct(null, "나 예금", "0.0340", "먼저 저장", 7, 100, 1000));
        BankProduct second = bankProductRepository.save(
                bankProduct(null, "가 예금", "0.0360", "나중에 저장", 14, 1000, 10000));
        em.flush();
        em.clear();

        List<BankProduct> result = bankProductRepository.findAllByOrderByIdAsc();

        assertThat(result).extracting(BankProduct::getId).containsSubsequence(first.getId(), second.getId());
    }

    @Test
    @DisplayName("이자율, 설명, 기간, 최소·최대 예치금이 그대로 저장되고 조회된다")
    void persistsAllColumns() {
        Long id = bankProductRepository.save(
                bankProduct(null, "새싹 예금", "0.0340", "가볍게 시작하는 예금", 7, 100, 1000)).getId();
        em.flush();
        em.clear();

        BankProduct found = bankProductRepository.findById(id).orElseThrow();

        assertThat(found.getName()).isEqualTo("새싹 예금");
        assertThat(found.getInterestRate()).isEqualByComparingTo(new BigDecimal("0.0340"));
        assertThat(found.getDescription()).isEqualTo("가볍게 시작하는 예금");
        assertThat(found.getDurationDays()).isEqualTo(7);
        assertThat(found.getMinDeposit()).isEqualTo(100L);
        assertThat(found.getMaxDeposit()).isEqualTo(1000L);
    }
}
