package efub.awa.moamoa.member.dto;

import efub.awa.moamoa.member.dto.response.MemberInfoResponse;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.enums.MemberType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MemberInfoResponseTest {

    private Member member() {
        return Member.builder()
                .name("나").nickname("alarm").age(20).type(MemberType.SELF).capital(0L).build();
    }

    @Test
    @DisplayName("가입 직후 회원의 alarm은 true다")
    void alarmDefaultsToTrue() {
        MemberInfoResponse response = MemberInfoResponse.of(member(), List.of());

        assertThat(response.alarm()).isTrue();
    }

    @Test
    @DisplayName("알림을 끈 회원의 alarm은 false로 내려간다")
    void alarmReflectsMemberSetting() {
        Member member = member();
        member.updateAlarm(false);

        MemberInfoResponse response = MemberInfoResponse.of(member, List.of());

        assertThat(response.alarm()).isFalse();
    }
}
