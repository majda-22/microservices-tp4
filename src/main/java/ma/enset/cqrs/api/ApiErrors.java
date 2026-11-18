package ma.enset.cqrs.api;
import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import org.axonframework.commandhandling.CommandExecutionException;import org.axonframework.queryhandling.QueryExecutionException;import org.axonframework.modelling.command.AggregateNotFoundException;import java.util.*;import java.util.concurrent.CompletionException;
@RestControllerAdvice public class ApiErrors {
 @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class,CommandExecutionException.class}) public ProblemDetail rejected(Exception e){return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,e.getMessage());}
 @ExceptionHandler({NoSuchElementException.class,AggregateNotFoundException.class}) public ProblemDetail missing(Exception e){return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,e.getMessage());}
 @ExceptionHandler({CompletionException.class,QueryExecutionException.class}) public ProblemDetail query(Exception e){Throwable cause=e;while(cause.getCause()!=null)cause=cause.getCause();return ProblemDetail.forStatusAndDetail((cause instanceof NoSuchElementException||String.valueOf(cause.getMessage()).contains("Compte introuvable"))?HttpStatus.NOT_FOUND:HttpStatus.BAD_REQUEST,cause.getMessage());}
}
