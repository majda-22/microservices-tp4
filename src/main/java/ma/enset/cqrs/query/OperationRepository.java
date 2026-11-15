package ma.enset.cqrs.query;
import org.springframework.data.jpa.repository.JpaRepository;import java.util.List;
public interface OperationRepository extends JpaRepository<AccountOperation,String>{List<AccountOperation> findByAccount_IdOrderByCreatedAtAsc(String id);}
