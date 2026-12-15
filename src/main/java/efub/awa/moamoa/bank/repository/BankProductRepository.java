package efub.awa.moamoa.bank.repository;

import efub.awa.moamoa.bank.entity.BankProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankProductRepository extends JpaRepository<BankProduct, Long> {

    List<BankProduct> findAllByOrderByIdAsc();
}
