package bank.config;

import bank.adapters.db.DatabaseConfig;
import bank.adapters.db.DataSourceProvider;
import bank.adapters.db.JdbcAccountRepository;
import bank.adapters.db.JdbcTransactionJournal;
import bank.adapters.db.JdbcTransactionRunner;
import bank.application.AccountService;
import bank.application.BankService;
import bank.application.TransferApplicationService;
import bank.application.TransferService;
import bank.domain.CommissionPolicy;
import bank.domain.NoCommission;
import bank.ports.AccountRepository;
import bank.ports.BlockedAccountChecker;
import bank.ports.NotificationService;
import bank.ports.TransactionRecorder;
import bank.ports.TransactionRunner;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BankConfiguration {

    @Bean
    public DataSourceProvider dataSourceProvider() {
        return new DataSourceProvider(DatabaseConfig.fromEnvironment());
    }

    @Bean
    public AccountRepository accountRepository(DataSourceProvider provider) {
        return new JdbcAccountRepository(provider);
    }

    @Bean
    public TransactionRunner transactionRunner(DataSourceProvider provider) {
        return new JdbcTransactionRunner(provider);
    }

    @Bean
    public JdbcTransactionJournal transactionJournal(DataSourceProvider provider) {
        return new JdbcTransactionJournal(provider);
    }

    @Bean
    public CommissionPolicy commissionPolicy() {
        return new NoCommission();
    }

    @Bean
    public NotificationService notificationService() {
        return message -> {
        };
    }

    @Bean
    public BlockedAccountChecker blockedAccountChecker() {
        return number -> false;
    }

    @Bean
    public TransferService transferService(
            CommissionPolicy commissionPolicy,
            NotificationService notificationService,
            BlockedAccountChecker blockedAccountChecker,
            TransactionRecorder journal) {

        return new TransferService(
                commissionPolicy,
                notificationService,
                blockedAccountChecker,
                journal);
    }

    @Bean
    public TransferApplicationService transferApplicationService(
            TransactionRunner transactionRunner,
            TransferService transferService) {

        return new TransferApplicationService(transactionRunner, transferService);
    }

    @Bean
    public AccountService accountService(
            AccountRepository accountRepository,
            TransactionRunner transactionRunner,
            TransactionRecorder journal) {

        return new AccountService(accountRepository, transactionRunner, journal);
    }

    @Bean
    public BankService bankService(
            AccountRepository accountRepository,
            TransferService transferService) {

        return new BankService(accountRepository, transferService);
    }
}