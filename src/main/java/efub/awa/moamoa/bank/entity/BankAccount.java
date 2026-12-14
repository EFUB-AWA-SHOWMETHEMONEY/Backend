package efub.awa.moamoa.bank.entity;

import efub.awa.moamoa.bank.enums.AccountStatus;
import efub.awa.moamoa.global.common.entity.BaseEntity;
import efub.awa.moamoa.member.entity.Member;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "bank_account")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BankAccount extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //회원 탈퇴 시 함께 삭제
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "member_id", nullable = false, updatable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_product_id", nullable = false)
    private BankProduct bankProduct;

    @Column(name = "start_date", nullable = false, updatable = false)
    private LocalDateTime startDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDateTime maturityDate;

    @Column(name = "start_money", nullable = false, updatable = false)
    private Long startMoney;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status;

    @Column(name = "expected_interest", nullable = false)
    private Long expectedInterest;

    //가입 직후의 계좌는 항상 ACTIVE(진행 중)다.
    @Builder
    public BankAccount(Member member, BankProduct bankProduct, LocalDateTime startDate, LocalDateTime maturityDate,
                       Long startMoney, Long expectedInterest) {
        this.member = member;
        this.bankProduct = bankProduct;
        this.startDate = startDate;
        this.maturityDate = maturityDate;
        this.startMoney = startMoney;
        this.expectedInterest = expectedInterest;
        this.status = AccountStatus.ACTIVE;
    }

    //계좌 상태 업데이트 메소드
    public void updateStatus(AccountStatus status) {
        this.status = status;
    }

}
