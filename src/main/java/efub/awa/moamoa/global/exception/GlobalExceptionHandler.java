package efub.awa.moamoa.global.exception;

import efub.awa.moamoa.global.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    //직접 던지는 예외
    @ExceptionHandler(CustomException.class)
    protected ResponseEntity<ApiResponse<Void>> handleCustomException(CustomException e, HttpServletRequest request) {
        ErrorCode errorCode = e.getErrorCode();
        log.warn("CustomException 예외 발생: errorCode-{}, requestURI-{}", errorCode.name(), request.getRequestURI());

        return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.fail(errorCode));
    }

    //예상하지 못한 나머지 예외 -> 500
    @ExceptionHandler(Exception.class)
    protected ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("예상하지 못한 예외 발생: requestURI - {}", request.getRequestURI(), e);

        ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.fail(errorCode));
    }

    //@Valid 검증 실패 -> 필드별 메시지
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers ,
                                                                  HttpStatusCode status, WebRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ResponseEntity.status(status).body(ApiResponse.fail(ErrorCode.BAD_REQUEST, message));
    }

    //@Validated 파라미터(@RequestParam, @PathVariable 등) 검증 실패 -> 400
    @ExceptionHandler(ConstraintViolationException.class)
    protected ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException e,
                                                                          HttpServletRequest request) {
        String message = e.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        log.warn("파라미터 검증 실패: {}, requestURI-{}", message, request.getRequestURI());

        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getStatus())
                .body(ApiResponse.fail(ErrorCode.BAD_REQUEST, message));
    }

    //락 실패/데드락
    @ExceptionHandler({PessimisticLockingFailureException.class, CannotAcquireLockException.class})
    protected ResponseEntity<ApiResponse<Void>> handleLockFailure(Exception e, HttpServletRequest request) {
        log.warn("잔액 처리 락 획득 실패: requestURI - {}", request.getRequestURI());

        ErrorCode errorCode = ErrorCode.RESOURCE_BUSY;
        return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.fail(errorCode));
    }

    //그 밖의 스프링 표준 예외 (JSON 파싱 실패, 404, 405...): 상태코드 유지, 바디만 ApiResponse
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String code = resolved != null ? resolved.name() : "ERROR";
        String message = status.value() == 400 ? ErrorCode.BAD_REQUEST.getMessage() : code;

        return ResponseEntity.status(status).headers(headers).body(ApiResponse.fail(code, message));
    }
}
