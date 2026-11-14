package ma.enset.cqrs.domain;
import org.axonframework.modelling.command.TargetAggregateIdentifier;import java.math.BigDecimal;
public final class Commands {
 private Commands(){}
 public record AddAccountCommand(@TargetAggregateIdentifier String id,BigDecimal initialBalance,String currency){}
 public record CreditAccountCommand(@TargetAggregateIdentifier String id,BigDecimal amount){}
 public record DebitAccountCommand(@TargetAggregateIdentifier String id,BigDecimal amount){}
 public record UpdateAccountStatusCommand(@TargetAggregateIdentifier String id,AccountStatus status){}
}
