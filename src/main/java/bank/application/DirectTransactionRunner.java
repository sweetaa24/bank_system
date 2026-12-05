package bank.application;

import bank.ports.AccountRepository;
import bank.ports.TransactionRunner;
import bank.ports.TransactionalWork;

public class DirectTransactionRunner implements TransactionRunner {

    private final AccountRepository accounts;

    public DirectTransactionRunner(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public <T> T run(TransactionalWork<T> work) {
        return work.execute(accounts);
    }
}
