package com.bank.double_debit_refund_agent.controller;

import com.bank.double_debit_refund_agent.service.RefundService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping("/dispute")
    public Map<String, Object> submitDispute(@RequestBody DisputeRequest req) {
        return refundService.submitDispute(req.customerId(), req.message());
    }

    @PostMapping("/approve/{sessionId}")
    public Map<String, Object> approve(
            @PathVariable String sessionId,
            @RequestParam boolean approved) {
        return refundService.approveRefund(sessionId, approved);
    }

    public record DisputeRequest(String customerId, String message) {}
}
