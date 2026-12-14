package com.bank.double_debit_refund_agent.repository;

import com.bank.double_debit_refund_agent.entity.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankAccountRepository extends JpaRepository<BankAccount, String> {}
