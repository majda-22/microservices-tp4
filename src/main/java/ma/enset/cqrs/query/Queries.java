package ma.enset.cqrs.query;
public final class Queries {private Queries(){}public record GetAllAccountsQuery(){}public record GetAccountStatementQuery(String id){}public record WatchAccountQuery(String id){}}
