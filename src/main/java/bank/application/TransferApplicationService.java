package bank.application;

import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.ports.AccountRepository;
import bank.ports.TransactionRunner;

public class TransferApplicationService {

    private final TransferService transferService;
    private final TransactionRunner runner;

    public TransferApplicationService(
            AccountRepository accounts,
            TransferService transferService) {

        this(new DirectTransactionRunner(accounts), transferService);
    }

    public TransferApplicationService(
            TransactionRunner runner,
            TransferService transferService) {

        this.runner = runner;
        this.transferService = transferService;
    }

    public void transfer(
            AccountNumber fromNumber,
            AccountNumber toNumber,
            double amount) {

        runner.run(accounts -> {
            boolean senderFirst = isFirstInLockOrder(fromNumber, toNumber);

            AccountNumber firstNumber = senderFirst ? fromNumber : toNumber;
            AccountNumber secondNumber = senderFirst ? toNumber : fromNumber;

            BankAccount first = load(accounts, firstNumber, fromNumber);
            BankAccount second = load(accounts, secondNumber, fromNumber);

            BankAccount from = senderFirst ? first : second;
            BankAccount to = senderFirst ? second : first;

            transferService.transfer(from, to, amount);

            accounts.save(from);
            accounts.save(to);

            return null;
        });
    }

    private static boolean isFirstInLockOrder(
            AccountNumber sender,
            AccountNumber recipient) {

        return sender.value().compareTo(recipient.value()) <= 0;
    }

    private static BankAccount load(
            AccountRepository accounts,
            AccountNumber number,
            AccountNumber senderNumber) {

        return accounts.findById(number).orElseThrow(
                () -> new IllegalArgumentException(
                        number.equals(senderNumber)
                                ? "Sender account not found"
                                : "Recipient account not found"));
    }
}
