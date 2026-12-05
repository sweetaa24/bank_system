package bank.ports;

public interface TransactionRunner {

    void run(TransactionalWork work);
}
