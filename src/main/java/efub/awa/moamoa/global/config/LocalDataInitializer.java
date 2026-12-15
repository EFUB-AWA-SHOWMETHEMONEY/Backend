package efub.awa.moamoa.global.config;

import efub.awa.moamoa.item.entity.Inventory;
import efub.awa.moamoa.item.repository.InventoryRepository;
import efub.awa.moamoa.item.repository.ItemRepository;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

//local 환경 테스트용 데이터. 스키마와 아이템은 Flyway가 관리하고, 여기서는 없는 테스트 회원과 인벤토리만 채운다
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataInitializer implements CommandLineRunner {

    //Postman 테스트용 자체 로그인 계정 (POST /api/auth/login 으로 Access Token 발급)
    //비밀번호는 가입 API의 정책(영문+특수문자 8~20자)을 통과하지 못하는 값이라 여기서만 직접 심는다
    private static final String TEST_LOGIN_ID = "member1";
    private static final String TEST_PASSWORD = "pw1";
    private static final String TEST_NAME = "홍길동";
    private static final String TEST_NICKNAME = "member1";
    private static final int TEST_AGE = 20;
    private static final long TEST_CAPITAL = 100000L;

    private final MemberRepository memberRepository;
    private final ItemRepository itemRepository;
    private final InventoryRepository inventoryRepository;
    private final MemberService memberService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initSelfLoginMember();
        initPlazaTestMembers();
        initTestInventory();
    }

    //로그인 가능한 계정 (Member + SelfMember)
    private void initSelfLoginMember() {
        if (memberService.existsByLoginId(TEST_LOGIN_ID)) {
            log.info("local 테스트 계정 이미 존재 - loginId: {}", TEST_LOGIN_ID);
            return;
        }
        //닉네임이 유니크라 선점돼 있으면 저장이 실패한다 -> 서버 기동을 막지 않도록 건너뛴다
        if (memberService.existsByNickname(TEST_NICKNAME)) {
            log.warn("닉네임 '{}'이 이미 사용 중이라 local 테스트 계정을 만들지 못했습니다", TEST_NICKNAME);
            return;
        }

        Member member = memberService.createSelfMember(
                TEST_LOGIN_ID,
                passwordEncoder.encode(TEST_PASSWORD),
                TEST_NAME,
                TEST_NICKNAME,
                TEST_AGE);

        //구매 등 잔액이 필요한 API 테스트를 위해 충전 (run()이 트랜잭션이 아니라 save로 반영)
        member.deposit(TEST_CAPITAL);
        memberRepository.save(member);

        log.info("local 테스트 계정 생성 완료 - loginId: {}, memberId: {}, capital: {}",
                TEST_LOGIN_ID, member.getId(), member.getCapital());
    }

    //광장 테스트용 멤버 (로그인 자격 없음, memberId로만 사용)
    private void initPlazaTestMembers() {
        for (int i = 1; i <= 3; i++) {
            String nickname = "테스터" + i;
            if (memberRepository.existsByNickname(nickname)) continue;

            Member member = memberRepository.save(Member.builder()
                    .name(nickname)
                    .nickname(nickname)
                    .age(20 + i)
                    .type(MemberType.SELF)
                    .capital(100000L)
                    .build());
            log.info("local 테스트 멤버 생성 완료 - nickname: {}, memberId: {}", nickname, member.getId());
        }
    }

    //member1 인벤토리: 인벤토리 조회 테스트용, 밀짚모자는 장착 상태
    private void initTestInventory() {
        if (inventoryRepository.count() > 0) return;

        Member member = memberRepository.findByNickname(TEST_NICKNAME).orElse(null);
        if (member == null) {
            log.warn("'{}' 계정이 없어 local 테스트 인벤토리를 만들지 못했습니다", TEST_NICKNAME);
            return;
        }

        List<String> ownedCodes = List.of("hat-straw", "glasses-round", "glasses-sun", "ribbon-bow");
        List<Inventory> inventories = itemRepository.findAll().stream()
                .filter(item -> ownedCodes.contains(item.getItemCode()))
                .map(item -> Inventory.builder()
                        .member(member)
                        .item(item)
                        .quantity(1L)
                        .isEquipped(item.getItemCode().equals("hat-straw"))
                        .build())
                .toList();
        inventoryRepository.saveAll(inventories);
        log.info("local 테스트 인벤토리 생성 완료 - memberId: {}, {}개", member.getId(), inventories.size());
    }
}