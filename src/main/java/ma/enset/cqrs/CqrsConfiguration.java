package ma.enset.cqrs;
import org.springframework.context.annotation.*;import java.time.Clock;
@Configuration public class CqrsConfiguration {@Bean Clock clock(){return Clock.systemUTC();}}
