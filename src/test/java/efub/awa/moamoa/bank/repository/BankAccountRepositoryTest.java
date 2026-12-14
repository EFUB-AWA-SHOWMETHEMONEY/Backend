package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.entity.BankProduct;
import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static efub.awa.moamoa.bank.support.BankProductFixture.bankProduct;
import static org.assertj.core.api.Assertions.assertThat;

//실제 DB(H2)로 내 계좌 조회의 필터, 정렬, 상품 함께 조회를 확인한다.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BankAccountRepositoryTest {

    @Autowired
    private BankAccountRepository bankAccountRepository;
    @Autowired
    private BankProductRepository bankProductRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private EntityManager em;

    private Member me;
    private Member other;
    private BankProduct product;

    @BeforeEach
    void setUp() {
        me = memberRepository.save(Member.builder()
                .name("나").nickname("bank-me").age(20).type(MemberType.SELF).capital(0L).build());
        other = memberRepository.save(Member.builder()
                .name("남").nickname("bank-other").age(21).type(MemberType.SELF).capital(0L).build());
        product = bankProductRepository.save(bankProduct(null, "새싹 예금", "0.0340", "설명", 7, 100, 1000));
    }

    private BankAccount save(Member member, long startMoney) {
        LocalDateTime start = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        return bankAccountRepository.save(BankAccount.builder()
                .member(member)
                .bankProduct(product)
                .startDate(start)
                .maturityDate(start.plusDays(7))
                .startMoney(startMoney)
                .expectedInterest(startMoney * 34 / 1000)
                .build());
    }

    @Test
    @DisplayName("내 계좌만, 최근 가입한 계좌(id 큰 쪽)가 먼저 조회된다")
    void onlyMineNewestFirst() {
        BankAccount first = save(me, 1000);
        save(other, 500);
        BankAccount third = save(me, 300);
        em.flush();
        em.clear();

        List<BankAccount> result = bankAccountRepository.findAllByMemberIdOrderByIdDesc(me.getId());

        assertThat(result).extracting(BankAccount::getId).containsExactly(third.getId(), first.getId());
    }

    @Test
    @DisplayName("상품이 함께 조회되어, 상품명을 꺼낼 때 추가 조회가 필요 없다")
    void productFetched() {
        save(me, 1000);
        em.flush();
        em.clear();

        List<BankAccount> result = bankAccountRepository.findAllByMemberIdOrderByIdDesc(me.getId());

        assertThat(Hibernate.isInitialized(result.get(0).getBankProduct())).isTrue();
        assertThat(result.get(0).getBankProduct().getName()).isEqualTo("새싹 예금");
    }

    @Test
    @DisplayName("종료(COMPLETED)된 계좌도 함께 조회된다")
    void completedIncluded() {
        BankAccount active = save(me, 1000);
        BankAccount completed = save(me, 500);
        completed.updateStatus(AccountStatus.COMPLETED);
        em.flush();
        em.clear();

        List<BankAccount> result = bankAccountRepository.findAllByMemberIdOrderByIdDesc(me.getId());

        assertThat(result).extracting(BankAccount::getId).containsExactly(completed.getId(), active.getId());
        assertThat(result).extracting(BankAccount::getStatus)
                .containsExactly(AccountStatus.COMPLETED, AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("계좌가 없는 회원은 빈 목록이다")
    void noAccounts() {
        save(other, 500);
        em.flush();
        em.clear();

        assertThat(bankAccountRepository.findAllByMemberIdOrderByIdDesc(me.getId())).isEmpty();
    }

    @Test
    @DisplayName("계좌 한 건 조회: 상품이 함께 조회된다")
    void findWithBankProductById() {
        Long id = save(me, 1000).getId();
        em.flush();
        em.clear();

        BankAccount found = bankAccountRepository.findWithBankProductById(id).orElseThrow();

        assertThat(Hibernate.isInitialized(found.getBankProduct())).isTrue();
        assertThat(found.getBankProduct().getName()).isEqualTo("새싹 예금");
        assertThat(found.getStartMoney()).isEqualTo(1000L);
    }

    @Test
    @DisplayName("계좌 한 건 조회: 없는 id면 비어 있다")
    void findWithBankProductById_notFound() {
        assertThat(bankAccountRepository.findWithBankProductById(999_999L)).isEmpty();
    }

    // ---------- 만기 처리 ----------

    private BankAccount saveMaturingAt(Member member, LocalDateTime maturityDate) {
        return bankAccountRepository.save(BankAccount.builder()
                .member(member)
                .bankProduct(product)
                .startDate(maturityDate.minusDays(7))
                .maturityDate(maturityDate)
                .startMoney(1000L)
                .expectedInterest(34L)
                .build());
    }

    @Test
    @DisplayName("만기 대상: 진행 중이고 만기 시각이 지났거나 같은 계좌만, 만기가 빠른 순서로 조회된다")
    void findMaturedAccountIds() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        BankAccount atNow = saveMaturingAt(me, now);                           // 같은 시각 -> 포함
        BankAccount past = saveMaturingAt(other, now.minusMinutes(5));         // 이미 지남 -> 포함 (다른 회원 것도)
        saveMaturingAt(me, now.plusMinutes(1));                                // 아직 안 지남 -> 제외
        BankAccount completed = saveMaturingAt(me, now.minusMinutes(10));      // 이미 종료 -> 제외
        completed.updateStatus(AccountStatus.COMPLETED);
        em.flush();
        em.clear();

        List<Long> ids = bankAccountRepository.findMaturedAccountIds(AccountStatus.ACTIVE, now);

        assertThat(ids).containsExactly(past.getId(), atNow.getId());
    }

    @Test
    @DisplayName("만기 대상이 없으면 빈 목록이다")
    void findMaturedAccountIds_empty() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        saveMaturingAt(me, now.plusDays(1));
        em.flush();
        em.clear();

        assertThat(bankAccountRepository.findMaturedAccountIds(AccountStatus.ACTIVE, now)).isEmpty();
    }

    @Test
    @DisplayName("잠금 조회: 계좌를 id로 조회하고, 없는 id면 비어 있다")
    void findByIdForUpdate() {
        Long id = save(me, 1000).getId();
        em.flush();
        em.clear();

        assertThat(bankAccountRepository.findByIdForUpdate(id)).isPresent();
        assertThat(bankAccountRepository.findByIdForUpdate(999_999L)).isEmpty();
    }
}
