package ma.enset.cqrs.query;
import org.springframework.stereotype.Component;import org.axonframework.config.ProcessingGroup;import org.springframework.transaction.annotation.Transactional;import org.axonframework.eventhandling.*;import org.axonframework.queryhandling.QueryUpdateEmitter;import java.math.BigDecimal;import java.time.Instant;import ma.enset.cqrs.domain.*;import ma.enset.cqrs.domain.Events.*;import ma.enset.cqrs.query.Queries.*;import ma.enset.cqrs.query.Views.*;
@Component @ProcessingGroup("accounts") @Transactional public class AccountProjection {
 private final AccountRepository accounts;private final OperationRepository operations;private final QueryUpdateEmitter updates;
 public AccountProjection(AccountRepository a,OperationRepository o,QueryUpdateEmitter u){accounts=a;operations=o;updates=u;}
 @EventHandler public void created(AccountCreatedEvent e){if(accounts.existsById(e.id()))return;Account a=new Account();a.setId(e.id());a.setBalance(e.initialBalance());a.setCurrency(e.currency());a.setStatus(AccountStatus.CREATED);accounts.save(a);}
 @EventHandler public void activated(AccountActivatedEvent e){Account a=accounts.findById(e.id()).orElseThrow();a.setStatus(AccountStatus.ACTIVATED);accounts.save(a);}
 @EventHandler public void credited(AccountCreditedEvent e,EventMessage<?> message){operation(e.id(),e.amount(),e.at(),message.getIdentifier(),"CREDIT");}
 @EventHandler public void debited(AccountDebitedEvent e,EventMessage<?> message){operation(e.id(),e.amount(),e.at(),message.getIdentifier(),"DEBIT");}
 private void operation(String accountId,BigDecimal amount,Instant at,String eventId,String type){if(operations.existsById(eventId))return;Account a=accounts.findById(accountId).orElseThrow();a.setBalance(type.equals("CREDIT")?a.getBalance().add(amount):a.getBalance().subtract(amount));accounts.save(a);AccountOperation o=new AccountOperation();o.setId(eventId);o.setAccount(a);o.setType(type);o.setAmount(amount);o.setBalanceAfter(a.getBalance());o.setCreatedAt(at);operations.save(o);OperationView view=OperationView.from(o);updates.emit(WatchAccountQuery.class,q->q.id().equals(accountId),view);}
 @EventHandler public void status(AccountStatusUpdatedEvent e){Account a=accounts.findById(e.id()).orElseThrow();a.setStatus(e.status());accounts.save(a);}
 @ResetHandler public void reset(){operations.deleteAll();accounts.deleteAll();}
}
