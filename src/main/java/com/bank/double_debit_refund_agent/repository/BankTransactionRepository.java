package com.bank.double_debit_refund_agent.repository;

import com.bank.double_debit_refund_agent.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, String> {
    List<BankTransaction> findByCustomerId(String customerId);
}
