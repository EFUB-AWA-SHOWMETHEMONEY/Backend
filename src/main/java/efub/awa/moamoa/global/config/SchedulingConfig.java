package efub.awa.moamoa.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

//스케줄러(@Scheduled)를 켠다. 테스트 프로필에서는 켜지 않아서, 테스트 중에 스케줄러가 저절로 돌지 않는다.
@Configuration
@EnableScheduling
@Profile("!test")
public class SchedulingConfig {
}
