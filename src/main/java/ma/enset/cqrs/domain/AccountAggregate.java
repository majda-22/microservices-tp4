package ma.enset.cqrs.domain;
import org.axonframework.spring.stereotype.Aggregate;import org.axonframework.modelling.command.*;import org.axonframework.commandhandling.CommandHandler;import org.axonframework.eventsourcing.EventSourcingHandler;import java.math.BigDecimal;import java.time.Clock;import ma.enset.cqrs.domain.Commands.*;import ma.enset.cqrs.domain.Events.*;import static org.axonframework.modelling.command.AggregateLifecycle.apply;
@Aggregate public class AccountAggregate {
 @AggregateIdentifier private String id;private BigDecimal balance;private String currency;private AccountStatus status;
 public AccountAggregate(){}
 @CommandHandler public AccountAggregate(AddAccountCommand c,Clock clock){if(c.initialBalance()==null||c.initialBalance().signum()<=0)throw new IllegalArgumentException("Le solde initial doit être strictement positif");if(c.currency()==null||!c.currency().matches("[A-Z]{3}"))throw new IllegalArgumentException("Devise invalide");apply(new AccountCreatedEvent(c.id(),c.initialBalance(),c.currency(),clock.instant()));apply(new AccountActivatedEvent(c.id(),clock.instant()));}
 @EventSourcingHandler public void on(AccountCreatedEvent e){id=e.id();balance=e.initialBalance();currency=e.currency();status=AccountStatus.CREATED;}
 @EventSourcingHandler public void on(AccountActivatedEvent e){status=AccountStatus.ACTIVATED;}
}
