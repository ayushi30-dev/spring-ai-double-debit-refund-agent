package com.bank.double_debit_refund_agent.tools;

import com.bank.double_debit_refund_agent.entity.BankAccount;
import com.bank.double_debit_refund_agent.entity.BankTransaction;
import com.bank.double_debit_refund_agent.repository.BankAccountRepository;
import com.bank.double_debit_refund_agent.repository.BankTransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
public class BankingTools {

    private final BankAccountRepository accountRepo;
    private final BankTransactionRepository txnRepo;

    public BankingTools(BankAccountRepository accountRepo, BankTransactionRepository txnRepo) {
        this.accountRepo = accountRepo;
        this.txnRepo = txnRepo;
    }

    // TOOL 1: Read-only verification (Runs automatically)
    @Tool(description = "Check if a customer has an unrefunded duplicate charge in their transaction history")
    public String checkDuplicateCharge(
            @ToolParam(description = "Customer ID, e.g., CUST-101") String customerId) {

        if (!accountRepo.existsById(customerId)) {
            return "ACCOUNT_NOT_FOUND";
        }

        List<BankTransaction> txns = txnRepo.findByCustomerId(customerId);

        for (int i = 0; i < txns.size(); i++) {
            for (int j = i + 1; j < txns.size(); j++) {
                BankTransaction t1 = txns.get(i);
                BankTransaction t2 = txns.get(j);

                boolean sameCharge = !t1.isRefunded() && !t2.isRefunded()
                        && t1.getMerchantName().equalsIgnoreCase(t2.getMerchantName())
                        && t1.getAmount().compareTo(t2.getAmount()) == 0
                        && t1.getTxnDate().equals(t2.getTxnDate());

                if (sameCharge) {
                    return "DUPLICATE_FOUND: Duplicate TxnId=" + t2.getTxnId()
                            + ", Merchant=" + t2.getMerchantName()
                            + ", Amount=" + t2.getAmount();
                }
            }
        }
        return "NO_DUPLICATE_FOUND";
    }

    // TOOL 2: Money-moving write tool (Pauses for manager approval)
    @Tool(
            description = "Credit refund to customer account and mark the duplicate transaction as refunded"
    )
    @Transactional
    public String creditRefund(
            @ToolParam(description = "Customer ID") String customerId,
            @ToolParam(description = "Duplicate transaction ID, e.g., TXN-902") String duplicateTxnId,
            @ToolParam(description = "Refund amount") BigDecimal amount) {

        BankTransaction txn = txnRepo.findById(duplicateTxnId).orElseThrow();
        if (txn.isRefunded()) {
            return "ERROR: Already refunded";
        }

        // 1. Mark duplicate transaction as refunded so it cannot be refunded twice
        txn.setRefunded(true);
        txnRepo.save(txn);

        // 2. Credit balance in PostgreSQL
        BankAccount account = accountRepo.findById(customerId).orElseThrow();
        account.setBalance(account.getBalance().add(amount));
        accountRepo.save(account);

        return "REFUND_COMPLETED: Credited $" + amount + ". New balance is $" + account.getBalance();
    }
}
