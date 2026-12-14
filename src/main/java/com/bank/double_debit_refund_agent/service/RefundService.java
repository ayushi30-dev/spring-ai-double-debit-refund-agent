package com.bank.double_debit_refund_agent.service;

import com.bank.double_debit_refund_agent.tools.BankingTools;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RefundService {

    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;
    private final BankingTools bankingTools;
    private final String modelName;

    private record PausedRequest(Prompt prompt, ChatResponse response) {}
    private final Map<String, PausedRequest> pendingApprovals = new ConcurrentHashMap<>();

    private static final String SYSTEM_PROMPT = """
            You are a banking dispute resolution assistant.
            1. Always call checkDuplicateCharge first to verify the customer's claim in the database.
            2. If NO_DUPLICATE_FOUND is returned, politely reject the refund request and do NOT call creditRefund.
            3. If DUPLICATE_FOUND is returned, call creditRefund using the exact customerId, duplicateTxnId, and amount returned.
            """;

    public RefundService(ChatModel chatModel,
                         ToolCallingManager toolCallingManager,
                         BankingTools bankingTools,
                         @Value("${spring.ai.ollama.chat.options.model:qwen2.5:7b}") String modelName) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager;
        this.bankingTools = bankingTools;
        this.modelName = modelName;
    }

    public Map<String, Object> submitDispute(String customerId, String message) {
        var options = OllamaChatOptions.builder()
                .model(modelName)
                .temperature(0.0)
                .toolCallbacks(List.of(ToolCallbacks.from(bankingTools)))
                .build();

        Prompt prompt = new Prompt(
                List.of(
                        new SystemMessage(SYSTEM_PROMPT),
                        new UserMessage("Customer ID: " + customerId + ". Complaint: " + message)
                ),
                options
        );

        ChatResponse response = chatModel.call(prompt);

        while (response.hasToolCalls()) {
            List<AssistantMessage.ToolCall> toolCalls = response.getResult().getOutput().getToolCalls();

            // Human-in-the-Loop Gate: pause before executing creditRefund
            boolean needsApproval = toolCalls.stream()
                    .anyMatch(tc -> "creditRefund".equals(tc.name()));

            if (needsApproval) {
                String sessionId = UUID.randomUUID().toString();
                pendingApprovals.put(sessionId, new PausedRequest(prompt, response));
                return Map.of(
                        "status", "WAITING_FOR_MANAGER_APPROVAL",
                        "sessionId", sessionId,
                        "message", "Duplicate charge verified. Pending manager approval before crediting refund."
                );
            }

            // Safe read-only tool (checkDuplicateCharge): execute immediately
            ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);
            prompt = new Prompt(result.conversationHistory(), options);
            response = chatModel.call(prompt);
        }

        return Map.of(
                "status", "REJECTED_AUTOMATICALLY",
                "message", response.getResult().getOutput().getText()
        );
    }

    public Map<String, Object> approveRefund(String sessionId, boolean approved) {
        PausedRequest paused = pendingApprovals.remove(sessionId);
        if (paused == null) {
            return Map.of("error", "Invalid or already processed sessionId");
        }

        if (!approved) {
            return Map.of("status", "REJECTED_BY_MANAGER");
        }

        // Executes BankingTools.creditRefund(...) in PostgreSQL
        ToolExecutionResult result = toolCallingManager.executeToolCalls(paused.prompt(), paused.response());

        // Pass model options on the final call as well so OllamaChatModel resolves modelName
        var finalOptions = OllamaChatOptions.builder()
                .model(modelName)
                .temperature(0.0)
                .build();

        ChatResponse finalResponse = chatModel.call(new Prompt(result.conversationHistory(), finalOptions));

        return Map.of(
                "status", "APPROVED_AND_REFUNDED",
                "message", finalResponse.getResult().getOutput().getText()
        );
    }
}