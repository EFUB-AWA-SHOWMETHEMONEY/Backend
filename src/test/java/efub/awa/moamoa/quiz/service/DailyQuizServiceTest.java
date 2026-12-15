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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DailyQuizServiceTest {

    private static final long MEMBER = 42L;
    private static final long QUIZ_REWARD_AMOUNT = 500L;

    private DailyQuizRepository dailyQuizRepository;
    private DailyQuizAttemptRepository dailyQuizAttemptRepository;
    private MemberRepository memberRepository;
    private BalanceService balanceService;
    private DailyQuizService service;

    private Member member;

    @BeforeEach
    void setUp() {
        dailyQuizRepository = mock(DailyQuizRepository.class);
        dailyQuizAttemptRepository = mock(DailyQuizAttemptRepository.class);
        memberRepository = mock(MemberRepository.class);
        balanceService = mock(BalanceService.class);
        service = new DailyQuizService(dailyQuizRepository, dailyQuizAttemptRepository, memberRepository, balanceService);

        member = mock(Member.class);
        when(memberRepository.findByIdForUpdate(MEMBER)).thenReturn(Optional.of(member));
    }

    private DailyQuiz quiz(long id, boolean answer) {
        DailyQuiz quiz = DailyQuiz.builder()
                .question("문제 " + id)
                .answer(answer)
                .explanation("해설 " + id)
                .quizDate(LocalDate.now())
                .build();
        ReflectionTestUtils.setField(quiz, "id", id);
        return quiz;
    }

    private DailyQuizAttempt attempt(DailyQuiz quiz, boolean isCorrect) {
        return DailyQuizAttempt.builder()
                .quiz(quiz)
                .member(member)
                .isCorrect(isCorrect)
                .build();
    }

    @Test
    @DisplayName("목록 조회 - 풀지 않은 문제는 정답/해설/정답여부를 숨긴다")
    void getTodayQuizzes_hidesAnswerForUnsolved() {
        DailyQuiz solved = quiz(1L, true);
        DailyQuiz unsolved = quiz(2L, false);
        when(dailyQuizRepository.findAllByOrderByIdAsc()).thenReturn(List.of(solved, unsolved));
        when(dailyQuizAttemptRepository.findAllByMemberId(MEMBER)).thenReturn(List.of(attempt(solved, true)));

        QuizListResponse response = service.getTodayQuizzes(MEMBER);

        assertThat(response.totalCount()).isEqualTo(2);

        QuizResponse first = response.quizzes().get(0);
        assertThat(first.quizId()).isEqualTo(1L);
        assertThat(first.isSolved()).isTrue();
        assertThat(first.isCorrect()).isTrue();
        assertThat(first.answer()).isTrue();
        assertThat(first.explanation()).isEqualTo("해설 1");

        QuizResponse second = response.quizzes().get(1);
        assertThat(second.quizId()).isEqualTo(2L);
        assertThat(second.isSolved()).isFalse();
        assertThat(second.isCorrect()).isNull();
        assertThat(second.answer()).isNull();
        assertThat(second.explanation()).isNull();
    }

    @Test
    @DisplayName("제출 - 정답이면 보상 500코인이 1회 지급된다")
    void submit_correct_grantsReward() {
        DailyQuiz quiz = quiz(1L, true);
        when(dailyQuizRepository.findById(1L)).thenReturn(Optional.of(quiz));
        when(dailyQuizAttemptRepository.existsByQuizIdAndMemberId(1L, MEMBER)).thenReturn(false);
        when(dailyQuizAttemptRepository.saveAndFlush(any(DailyQuizAttempt.class)))
                .thenAnswer(inv -> {
                    DailyQuizAttempt a = inv.getArgument(0);
                    ReflectionTestUtils.setField(a, "id", 100L);
                    return a;
                });

        QuizResponse response = service.submit(MEMBER, 1L, true);

        assertThat(response.isSolved()).isTrue();
        assertThat(response.isCorrect()).isTrue();
        assertThat(response.answer()).isTrue();
        assertThat(response.explanation()).isEqualTo("해설 1");
        verify(balanceService).deposit(MEMBER, QUIZ_REWARD_AMOUNT,
                BalanceChangeType.QUIZ_REWARD, ReferenceType.QUIZ, 100L);
    }

    @Test
    @DisplayName("제출 - 오답이면 보상이 지급되지 않는다")
    void submit_wrong_noReward() {
        DailyQuiz quiz = quiz(1L, true);
        when(dailyQuizRepository.findById(1L)).thenReturn(Optional.of(quiz));
        when(dailyQuizAttemptRepository.existsByQuizIdAndMemberId(1L, MEMBER)).thenReturn(false);
        when(dailyQuizAttemptRepository.saveAndFlush(any(DailyQuizAttempt.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        QuizResponse response = service.submit(MEMBER, 1L, false);

        assertThat(response.isSolved()).isTrue();
        assertThat(response.isCorrect()).isFalse();
        verify(balanceService, never()).deposit(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("제출 - 이미 제출했으면 409, 보상 없음")
    void submit_duplicate_throwsAndNoReward() {
        DailyQuiz quiz = quiz(1L, true);
        when(dailyQuizRepository.findById(1L)).thenReturn(Optional.of(quiz));
        when(dailyQuizAttemptRepository.existsByQuizIdAndMemberId(1L, MEMBER)).thenReturn(true);

        assertThatThrownBy(() -> service.submit(MEMBER, 1L, true))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUIZ_ALREADY_SOLVED);

        verify(dailyQuizAttemptRepository, never()).saveAndFlush(any());
        verify(balanceService, never()).deposit(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("제출 - 동시 제출로 unique 제약 위반 시 500이 아닌 409로 변환, 보상 없음")
    void submit_uniqueViolation_translatedTo409() {
        DailyQuiz quiz = quiz(1L, true);
        when(dailyQuizRepository.findById(1L)).thenReturn(Optional.of(quiz));
        when(dailyQuizAttemptRepository.existsByQuizIdAndMemberId(1L, MEMBER)).thenReturn(false);
        when(dailyQuizAttemptRepository.saveAndFlush(any(DailyQuizAttempt.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.submit(MEMBER, 1L, true))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUIZ_ALREADY_SOLVED);

        verify(balanceService, never()).deposit(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("제출 - 없는 퀴즈면 404, 보상 없음")
    void submit_quizNotFound_throwsAndNoReward() {
        when(dailyQuizRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(MEMBER, 99L, true))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUIZ_NOT_FOUND);

        verify(dailyQuizAttemptRepository, never()).saveAndFlush(any());
        verify(balanceService, never()).deposit(any(), any(), any(), any(), any());
    }
}
