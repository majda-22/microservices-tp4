package ma.enset.cqrs.domain;
import org.axonframework.spring.stereotype.Aggregate;import org.axonframework.modelling.command.*;import org.axonframework.commandhandling.CommandHandler;import org.axonframework.eventsourcing.EventSourcingHandler;import java.math.BigDecimal;import java.time.Clock;import ma.enset.cqrs.domain.Commands.*;import ma.enset.cqrs.domain.Events.*;import static org.axonframework.modelling.command.AggregateLifecycle.apply;
@Aggregate public class AccountAggregate {
 @AggregateIdentifier private String id;private BigDecimal balance;private String currency;private AccountStatus status;
 public AccountAggregate(){}
 @CommandHandler public AccountAggregate(AddAccountCommand c,Clock clock){if(c.initialBalance()==null||c.initialBalance().signum()<=0)throw new IllegalArgumentException("Le solde initial doit être strictement positif");if(c.currency()==null||!c.currency().matches("[A-Z]{3}"))throw new IllegalArgumentException("Devise invalide");apply(new AccountCreatedEvent(c.id(),c.initialBalance(),c.currency(),clock.instant()));apply(new AccountActivatedEvent(c.id(),clock.instant()));}
 @EventSourcingHandler public void on(AccountCreatedEvent e){id=e.id();balance=e.initialBalance();currency=e.currency();status=AccountStatus.CREATED;}
 @EventSourcingHandler public void on(AccountActivatedEvent e){status=AccountStatus.ACTIVATED;}

 private void active(){if(status!=AccountStatus.ACTIVATED)throw new IllegalStateException("Le compte doit être activé");}
 private void positive(BigDecimal amount){if(amount==null||amount.signum()<=0||amount.scale()>2)throw new IllegalArgumentException("Le montant doit être positif avec au plus deux décimales");}
 @CommandHandler public void handle(CreditAccountCommand c,Clock clock){active();positive(c.amount());apply(new AccountCreditedEvent(id,c.amount(),clock.instant()));}
 @CommandHandler public void handle(DebitAccountCommand c,Clock clock){active();positive(c.amount());if(balance.compareTo(c.amount())<0)throw new IllegalArgumentException("Solde insuffisant");apply(new AccountDebitedEvent(id,c.amount(),clock.instant()));}
 @CommandHandler public void handle(UpdateAccountStatusCommand c,Clock clock){if(c.status()==null||c.status()==AccountStatus.CREATED)throw new IllegalArgumentException("Transition de statut interdite");if(status!=c.status())apply(new AccountStatusUpdatedEvent(id,c.status(),clock.instant()));}
 @EventSourcingHandler public void on(AccountCreditedEvent e){balance=balance.add(e.amount());}
 @EventSourcingHandler public void on(AccountDebitedEvent e){balance=balance.subtract(e.amount());}
 @EventSourcingHandler public void on(AccountStatusUpdatedEvent e){status=e.status();}
}
