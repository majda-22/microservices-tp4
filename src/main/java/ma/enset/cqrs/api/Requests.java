package ma.enset.cqrs.api;
import jakarta.validation.constraints.*;import java.math.BigDecimal;import ma.enset.cqrs.domain.AccountStatus;
public final class Requests {
 private Requests(){}
 public record Create(@NotNull @DecimalMin(value="0.00",inclusive=false) @Digits(integer=15,fraction=2) BigDecimal initialBalance,@NotBlank @Pattern(regexp="[A-Z]{3}") String currency){}
 public record Amount(@NotNull @DecimalMin(value="0.00",inclusive=false) @Digits(integer=15,fraction=2) BigDecimal amount){}
 public record Status(@NotNull AccountStatus status){}
}
