package lt.autoservisas.web.api;

import lt.autoservisas.app.NotFoundException;
import lt.autoservisas.domain.security.AccessDeniedException;
import lt.autoservisas.web.api.ApiViews.ErrorView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns domain errors into HTTP codes: 403 forbidden, 404 not found, 409 conflict, 422 invalid data. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorView> forbidden(AccessDeniedException e) {
        return answer(HttpStatus.FORBIDDEN, e);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorView> notFound(NotFoundException e) {
        return answer(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorView> conflict(IllegalStateException e) {
        return answer(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorView> invalid(IllegalArgumentException e) {
        return answer(HttpStatus.UNPROCESSABLE_ENTITY, e);
    }

    private static ResponseEntity<ErrorView> answer(HttpStatus status, RuntimeException e) {
        return ResponseEntity.status(status).body(new ErrorView(e.getMessage()));
    }
}
