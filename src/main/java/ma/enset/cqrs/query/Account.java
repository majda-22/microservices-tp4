package ma.enset.cqrs.query;
import jakarta.persistence.*;import lombok.*;import java.math.BigDecimal;import ma.enset.cqrs.domain.AccountStatus;
@Entity @Table(name="accounts") @Data @NoArgsConstructor public class Account {
 @Id private String id;@Column(nullable=false,precision=19,scale=2) private BigDecimal balance;@Column(nullable=false) private String currency;@Enumerated(EnumType.STRING) private AccountStatus status;
}
