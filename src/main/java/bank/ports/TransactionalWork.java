package bank.ports;

public interface TransactionalWork {

    void execute(AccountRepository accounts);
}
