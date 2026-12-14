package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankAccount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    //내 계좌를 최근 가입순(id 내림차순)으로 조회한다. 상품명을 함께 쓰므로 상품을 한 번에 가져온다.
    @EntityGraph(attributePaths = "bankProduct")
    List<BankAccount> findAllByMemberIdOrderByIdDesc(Long memberId);
}
