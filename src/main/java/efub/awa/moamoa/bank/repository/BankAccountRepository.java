package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankAccount;
import efub.awa.moamoa.bank.enums.AccountStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    //내 계좌를 최근 가입순(id 내림차순)으로 조회한다. 상품명을 함께 쓰므로 상품을 한 번에 가져온다.
    @EntityGraph(attributePaths = "bankProduct")
    List<BankAccount> findAllByMemberIdOrderByIdDesc(Long memberId);

    //계좌 한 건을 상품과 함께 조회한다. (상세 조회에서 상품명을 함께 쓴다)
    @EntityGraph(attributePaths = "bankProduct")
    Optional<BankAccount> findWithBankProductById(Long id);

    //만기 처리 대상: 상태가 status이고 만기 시각이 now 이전(같은 시각 포함)인 계좌 id. 만기가 빠른 순서로 돌려준다.
    @Query("""
            select a.id from BankAccount a
            where a.status = :status and a.maturityDate <= :now
            order by a.maturityDate, a.id
            """)
    List<Long> findMaturedAccountIds(@Param("status") AccountStatus status, @Param("now") LocalDateTime now);

    //만기 처리 중 같은 계좌를 두 번 지급하지 않도록 계좌 행을 잠그고 조회한다. (상품은 잠그지 않으려고 함께 조회하지 않는다)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from BankAccount a where a.id = :accountId")
    Optional<BankAccount> findByIdForUpdate(@Param("accountId") Long accountId);
}
