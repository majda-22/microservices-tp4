package ma.enset.cqrs.query;
import java.util.List;import java.math.BigDecimal;import java.time.Instant;import ma.enset.cqrs.domain.AccountStatus;
public final class Views {
 private Views(){}
 public record AccountView(String id,BigDecimal balance,String currency,AccountStatus status){public static AccountView from(Account a){return new AccountView(a.getId(),a.getBalance(),a.getCurrency(),a.getStatus());}}
 public record OperationView(String id,String accountId,String type,BigDecimal amount,BigDecimal balanceAfter,Instant createdAt){public static OperationView from(AccountOperation o){return new OperationView(o.getId(),o.getAccount().getId(),o.getType(),o.getAmount(),o.getBalanceAfter(),o.getCreatedAt());}}
 public record Accounts(List<AccountView> accounts){}
 public record Operations(List<OperationView> operations){}
 public record Statement(AccountView account,List<OperationView> operations){}
}
