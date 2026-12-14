package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankAccount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    //내 계좌를 최근 가입순(id 내림차순)으로 조회한다. 상품명을 함께 쓰므로 상품을 한 번에 가져온다.
    @EntityGraph(attributePaths = "bankProduct")
    List<BankAccount> findAllByMemberIdOrderByIdDesc(Long memberId);

    //계좌 한 건을 상품과 함께 조회한다. (상세 조회에서 상품명을 함께 쓴다)
    @EntityGraph(attributePaths = "bankProduct")
    Optional<BankAccount> findWithBankProductById(Long id);
}
