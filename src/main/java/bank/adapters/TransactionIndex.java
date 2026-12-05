package bank.adapters;

import bank.domain.AccountNumber;
import bank.domain.Transaction;
import bank.domain.TransactionStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionIndex {
    private final Map<AccountNumber, List<Transaction>> byAccount =
            new HashMap<>();

    public void add(Transaction tx) {
        index(tx.account(), tx);

        if (tx.to() != null) {
            index(tx.to(), tx);
        }
    }

    private void index(AccountNumber number, Transaction tx) {
        List<Transaction> list = byAccount.get(number);

        if (list == null) {
            list = new ArrayList<>();
            byAccount.put(number, list);
        }

        list.add(tx);
    }

    public List<Transaction> findByAccount(AccountNumber number) {
        List<Transaction> list = byAccount.get(number);

        if (list == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(list);
    }

    public void clearRejected() {
        for (List<Transaction> list : byAccount.values()) {
            list.removeIf(tx -> tx.status() == TransactionStatus.REJECTED);
        }

        byAccount.values().removeIf(List::isEmpty);
    }
}
