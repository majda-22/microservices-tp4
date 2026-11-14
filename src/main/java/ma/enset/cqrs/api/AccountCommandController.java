package ma.enset.cqrs.api;
import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;import jakarta.validation.Valid;import org.axonframework.commandhandling.gateway.CommandGateway;import java.util.*;import ma.enset.cqrs.domain.Commands.*;
@RestController @RequestMapping("/commands/accounts") public class AccountCommandController {
 private final CommandGateway commands;public AccountCommandController(CommandGateway c){commands=c;}
 @PostMapping @ResponseStatus(HttpStatus.ACCEPTED) public Map<String,Object> create(@Valid @RequestBody Requests.Create r){String id=UUID.randomUUID().toString();commands.sendAndWait(new AddAccountCommand(id,r.initialBalance(),r.currency()));return Map.of("id",id,"accepted",true);}
 @PostMapping("/{id}/credit") @ResponseStatus(HttpStatus.ACCEPTED) public Map<String,Object> credit(@PathVariable String id,@Valid @RequestBody Requests.Amount r){commands.sendAndWait(new CreditAccountCommand(id,r.amount()));return Map.of("id",id,"accepted",true);}
 @PostMapping("/{id}/debit") @ResponseStatus(HttpStatus.ACCEPTED) public Map<String,Object> debit(@PathVariable String id,@Valid @RequestBody Requests.Amount r){commands.sendAndWait(new DebitAccountCommand(id,r.amount()));return Map.of("id",id,"accepted",true);}
 @PutMapping("/{id}/status") @ResponseStatus(HttpStatus.ACCEPTED) public Map<String,Object> status(@PathVariable String id,@Valid @RequestBody Requests.Status r){commands.sendAndWait(new UpdateAccountStatusCommand(id,r.status()));return Map.of("id",id,"accepted",true);}
}
