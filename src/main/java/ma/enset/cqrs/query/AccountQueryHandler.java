package ma.enset.cqrs.query;
import org.springframework.stereotype.Component;import org.springframework.transaction.annotation.Transactional;import org.axonframework.queryhandling.QueryHandler;import java.util.*;import java.util.stream.Collectors;import ma.enset.cqrs.query.Queries.*;import ma.enset.cqrs.query.Views.*;
@Component @Transactional(readOnly=true) public class AccountQueryHandler {
 private final AccountRepository accounts;private final OperationRepository operations;public AccountQueryHandler(AccountRepository a,OperationRepository o){accounts=a;operations=o;}
 @QueryHandler public Accounts all(GetAllAccountsQuery q){return new Accounts(accounts.findAll().stream().map(AccountView::from).collect(Collectors.toList()));}
 @QueryHandler public Statement statement(GetAccountStatementQuery q){Account a=accounts.findById(q.id()).orElseThrow(()->new NoSuchElementException("Compte introuvable"));return new Statement(AccountView.from(a),operations.findByAccount_IdOrderByCreatedAtAsc(q.id()).stream().map(OperationView::from).collect(Collectors.toList()));}
 @QueryHandler public Operations watch(WatchAccountQuery q){return new Operations(operations.findByAccount_IdOrderByCreatedAtAsc(q.id()).stream().map(OperationView::from).collect(Collectors.toList()));}
}
