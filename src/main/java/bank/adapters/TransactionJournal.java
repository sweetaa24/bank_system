package bank.adapters;

import bank.domain.AccountNumber;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;
import bank.ports.TransactionHistory;
import bank.ports.TransactionRecorder;

import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;

public class TransactionJournal
        implements TransactionRecorder, TransactionHistory {
    private final List<Transaction> transactions = new ArrayList<>();
    private final TransactionIndex index = new TransactionIndex();

    @Override
    public void add(Transaction transaction) {
        index.add(transaction);
        transactions.add(transaction);
    }
    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(transactions);
    }

    public int size() {
        return transactions.size();
    }


    public void removeRejected() {
        Iterator<Transaction> iterator = transactions.iterator();

        while (iterator.hasNext()) {
            Transaction tx = iterator.next();

            if (tx.status() == TransactionStatus.REJECTED) {
                iterator.remove();
            }
        }

        index.clearRejected();
    }


    @Override
    public List<Transaction> findByAccount(AccountNumber number) {
        return index.findByAccount(number);
    }


}

