package efub.awa.moamoa.quiz.service;

import efub.awa.moamoa.balance.enums.BalanceChangeType;
import efub.awa.moamoa.balance.enums.ReferenceType;
import efub.awa.moamoa.balance.service.BalanceService;
import efub.awa.moamoa.global.exception.CustomException;
import efub.awa.moamoa.global.exception.ErrorCode;
import efub.awa.moamoa.member.entity.Member;
import efub.awa.moamoa.member.repository.MemberRepository;
import efub.awa.moamoa.quiz.dto.response.QuizListResponse;
import efub.awa.moamoa.quiz.dto.response.QuizResponse;
import efub.awa.moamoa.quiz.entity.DailyQuiz;
import efub.awa.moamoa.quiz.entity.DailyQuizAttempt;
import efub.awa.moamoa.quiz.repository.DailyQuizAttemptRepository;
import efub.awa.moamoa.quiz.repository.DailyQuizRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DailyQuizService {

    //정답 보상 금액 (정답을 맞히면 지급, 회원당 퀴즈별 1회)
    private static final Long QUIZ_REWARD_AMOUNT = 500L;

    private final DailyQuizRepository dailyQuizRepository;
    private final DailyQuizAttemptRepository dailyQuizAttemptRepository;
    private final MemberRepository memberRepository;
    private final BalanceService balanceService;

    @Transactional(readOnly = true)
    public QuizListResponse getTodayQuizzes(Long memberId) {
        List<DailyQuiz> quizzes = dailyQuizRepository.findAllByOrderByIdAsc();

        //회원의 시도 내역을 한 번에 조회해 quizId -> attempt 로 매핑 (N+1 방지)
        Map<Long, DailyQuizAttempt> attemptByQuizId = dailyQuizAttemptRepository.findAllByMemberId(memberId).stream()
                .collect(Collectors.toMap(attempt -> attempt.getQuiz().getId(), Function.identity()));

        List<QuizResponse> responses = quizzes.stream()
                .map(quiz -> QuizResponse.of(quiz, attemptByQuizId.get(quiz.getId())))
                .toList();

        log.info("오늘의 퀴즈 목록 조회 성공 - memberId: {}, count: {}", memberId, responses.size());
        return QuizListResponse.of(responses);
    }

    @Transactional
    public QuizResponse submit(Long memberId, Long quizId, boolean answer) {
        //1. 회원 행을 먼저 잠근다.
        //   시도 내역을 먼저 INSERT하면 FK 때문에 회원 행에 공유 잠금이 걸리고,
        //   같은 회원이 다른 문제를 동시에 제출하면 서로 배타 잠금을 기다리며 데드락이 날 수 있다.
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 회원입니다 - memberId: {}", memberId);
                    return new CustomException(ErrorCode.MEMBER_NOT_FOUND);
                });

        //2. 퀴즈 조회 + 중복 제출 확인
        DailyQuiz quiz = dailyQuizRepository.findById(quizId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 퀴즈입니다 - quizId: {}", quizId);
                    return new CustomException(ErrorCode.QUIZ_NOT_FOUND);
                });
        if (dailyQuizAttemptRepository.existsByQuizIdAndMemberId(quizId, memberId)) {
            log.warn("이미 제출한 퀴즈입니다 - memberId: {}, quizId: {}", memberId, quizId);
            throw new CustomException(ErrorCode.QUIZ_ALREADY_SOLVED);
        }

        boolean correct = quiz.getAnswer().equals(answer);

        //3. 시도 내역 저장. 동시에 두 번 제출해 unique 제약에 걸리면 500이 아닌 409로 변환한다.
        DailyQuizAttempt attempt;
        try {
            attempt = dailyQuizAttemptRepository.saveAndFlush(
                    DailyQuizAttempt.builder()
                            .quiz(quiz)
                            .member(member)
                            .isCorrect(correct)
                            .build());
        } catch (DataIntegrityViolationException e) {
            log.warn("동시 제출로 unique 제약 위반 - memberId: {}, quizId: {}", memberId, quizId);
            throw new CustomException(ErrorCode.QUIZ_ALREADY_SOLVED);
        }

        //4. 정답이면 보상 지급 (같은 트랜잭션이라 지급 실패 시 시도 내역도 롤백)
        if (correct) {
            balanceService.deposit(memberId, QUIZ_REWARD_AMOUNT,
                    BalanceChangeType.QUIZ_REWARD, ReferenceType.QUIZ, attempt.getId());
            log.info("퀴즈 정답 보상 지급 - memberId: {}, quizId: {}, amount: {}", memberId, quizId, QUIZ_REWARD_AMOUNT);
        }

        log.info("퀴즈 정답 제출 성공 - memberId: {}, quizId: {}, correct: {}", memberId, quizId, correct);
        return QuizResponse.of(quiz, attempt);
    }
}
