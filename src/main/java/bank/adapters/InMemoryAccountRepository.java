package bank.adapters;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.ports.AccountRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class InMemoryAccountRepository
        implements AccountRepository {

    private final Map<AccountNumber, BankAccount> data =
            new HashMap<>();

    private final Set<AccountNumber> closed = new HashSet<>();

    @Override
    public Optional<BankAccount> findById(AccountNumber number) {
        return closed.contains(number)
                ? Optional.empty()
                : Optional.ofNullable(data.get(number));
    }

    @Override
    public void save(BankAccount account) {
        if (closed.contains(account.getId())) {
            throw new IllegalStateException(
                    "Account is closed: " + account.getId().value());
        }

        data.put(account.getId(), account);
    }

    @Override
    public boolean close(AccountNumber number) {
        return data.containsKey(number) && closed.add(number);
    }

    @Override
    public List<BankAccount> findAll() {
        List<BankAccount> result = new ArrayList<>();

        for (Map.Entry<AccountNumber, BankAccount> entry : data.entrySet()) {
            if (!closed.contains(entry.getKey())) {
                result.add(entry.getValue());
            }
        }

        return result;
    }
}
