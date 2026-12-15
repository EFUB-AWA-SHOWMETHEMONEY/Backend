package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {
}
