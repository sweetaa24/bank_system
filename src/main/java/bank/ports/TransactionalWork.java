package bank.ports;

public interface TransactionalWork<T> {

    T execute(AccountRepository accounts);
}
