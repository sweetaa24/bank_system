package bank.web;

import bank.adapters.AccountDto;
import bank.application.AccountService;
import bank.domain.AccountNumber;
import bank.domain.BankAccount;
import bank.domain.DebitAccount;
import bank.web.dto.CreateAccountRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountDto> findAll() {
        return accountService.findAll().stream()
                .map(AccountDto::fromDomain)
                .toList();
    }

    @GetMapping("/{number}")
    public AccountDto findOne(@PathVariable("number") String number) {
        return accountService.findAccount(new AccountNumber(number))
                .map(AccountDto::fromDomain)
                .orElseThrow(() -> new AccountNotFoundException(number));
    }

    @PostMapping
    public ResponseEntity<AccountDto> create(
            @Valid @RequestBody CreateAccountRequest request) {

        AccountNumber number = generateUniqueNumber();

        BankAccount account = new DebitAccount(
                number.value(), request.owner(), request.initialBalance());

        accountService.openAccount(account);

        AccountDto dto = AccountDto.fromDomain(account);
        URI location = URI.create("/api/accounts/" + number.value());

        return ResponseEntity.created(location).body(dto);
    }

    private AccountNumber generateUniqueNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            AccountNumber candidate = randomAccountNumber();

            if (accountService.findAccount(candidate).isEmpty()) {
                return candidate;
            }
        }

        throw new IllegalStateException(
                "Could not generate a unique account number");
    }

    private static AccountNumber randomAccountNumber() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        StringBuilder digits = new StringBuilder(10);

        for (int i = 0; i < 10; i++) {
            digits.append(random.nextInt(10));
        }

        return new AccountNumber(digits.toString());
    }
}