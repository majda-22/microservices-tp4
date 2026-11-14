package ma.enset.cqrs.domain;
import java.math.BigDecimal;import java.time.Instant;
public final class Events {
 private Events(){}
 public record AccountCreatedEvent(String id,BigDecimal initialBalance,String currency,Instant at){}
 public record AccountActivatedEvent(String id,Instant at){}
 public record AccountCreditedEvent(String id,BigDecimal amount,Instant at){}
 public record AccountDebitedEvent(String id,BigDecimal amount,Instant at){}
 public record AccountStatusUpdatedEvent(String id,AccountStatus status,Instant at){}
}
