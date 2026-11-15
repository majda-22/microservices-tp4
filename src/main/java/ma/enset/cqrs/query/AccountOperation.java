package ma.enset.cqrs.query;
import jakarta.persistence.*;import lombok.*;import java.math.BigDecimal;import java.time.Instant;
@Entity @Table(name="account_operations",indexes=@Index(columnList="account_id")) @Data @NoArgsConstructor public class AccountOperation {
 @Id private String id;@ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="account_id",nullable=false) private Account account;private String type;@Column(precision=19,scale=2) private BigDecimal amount;@Column(precision=19,scale=2) private BigDecimal balanceAfter;private Instant createdAt;
}
