package com.bank.double_debit_refund_agent.config;

import com.bank.double_debit_refund_agent.entity.BankAccount;
import com.bank.double_debit_refund_agent.entity.BankTransaction;
import com.bank.double_debit_refund_agent.repository.BankAccountRepository;
import com.bank.double_debit_refund_agent.repository.BankTransactionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner loadData(BankAccountRepository accountRepo, BankTransactionRepository txnRepo) {
        return args -> {
            if (accountRepo.count() == 0) {
                // CUST-101 has TWO identical charges on the same date (Legitimate duplicate)
                accountRepo.save(new BankAccount("CUST-101", "Aarav Sharma", new BigDecimal("1200.00")));
                txnRepo.save(new BankTransaction("TXN-901", "CUST-101", "IndiGo Airlines", new BigDecimal("250.00"), LocalDate.of(2026, 12, 13), false));
                txnRepo.save(new BankTransaction("TXN-902", "CUST-101", "IndiGo Airlines", new BigDecimal("250.00"), LocalDate.of(2026, 12, 13), false));

                // CUST-102 has ONLY ONE charge (False duplicate claim)
                accountRepo.save(new BankAccount("CUST-102", "Neha Verma", new BigDecimal("500.00")));
                txnRepo.save(new BankTransaction("TXN-903", "CUST-102", "Amazon India", new BigDecimal("120.00"), LocalDate.of(2026, 12, 12), false));
            }
        };
    }
}
