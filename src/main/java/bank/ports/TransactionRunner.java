package bank.ports;

public interface TransactionRunner {

    <T> T run(TransactionalWork<T> work);
}
