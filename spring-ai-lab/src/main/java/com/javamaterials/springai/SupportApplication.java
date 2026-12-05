package com.javamaterials.springai;

import java.time.Duration;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@SpringBootApplication
public class SupportApplication {
    public static void main(String[] args) {
        SpringApplication.run(SupportApplication.class, args);
    }
}

@RestController
@RequestMapping("/api/support")
class SupportController {
    private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(20);
    private static final String SYSTEM = """
        You are an order support assistant for a fictional store.
        If supplied policy evidence is insufficient, say so.
        Answer concisely and do not invent order status.
        """;

    private final ChatClient chatClient;
    private final PolicyTools policyTools = new PolicyTools();

    SupportController(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM).build();
    }

    @PostMapping("/ask")
    Mono<Answer> ask(@Valid @RequestBody Question request) {
        return Mono.fromCallable(() -> new Answer(
                chatClient.prompt().user(request.text()).call().content()))
            .subscribeOn(Schedulers.boundedElastic())
            .timeout(RESPONSE_TIMEOUT);
    }

    @PostMapping("/triage")
    Mono<Triage> triage(@Valid @RequestBody Question request) {
        return Mono.fromCallable(() -> {
            Triage result = chatClient.prompt()
                .system("Classify support messages as CANCELLATION, RETURNS or OTHER. Write a short summary.")
                .user(request.text())
                .call().entity(Triage.class);
            if (result == null || result.category() == null
                    || result.summary() == null || result.summary().isBlank()) {
                throw new IllegalStateException("The model returned incomplete triage data.");
            }
            return result;
        }).subscribeOn(Schedulers.boundedElastic()).timeout(RESPONSE_TIMEOUT);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ServerSentEvent<String>> stream(@Valid @RequestBody Question request) {
        return chatClient.prompt().user(request.text()).stream().content()
            .timeout(RESPONSE_TIMEOUT)
            .map(text -> ServerSentEvent.builder(text).event("delta").build())
            .concatWithValues(ServerSentEvent.builder("complete").event("done").build());
    }

    @PostMapping("/grounded")
    Mono<GroundedAnswer> grounded(@Valid @RequestBody Question request) {
        List<PolicyCatalog.Policy> evidence = PolicyCatalog.search(request.text());
        if (evidence.isEmpty()) {
            return Mono.just(new GroundedAnswer("No matching policy was found.", List.of()));
        }
        String context = evidence.stream()
            .map(policy -> policy.id() + ": " + policy.text())
            .reduce((left, right) -> left + "\n" + right).orElseThrow();
        List<String> sources = evidence.stream().map(PolicyCatalog.Policy::id).toList();
        return Mono.fromCallable(() -> {
            String text = chatClient.prompt()
                .system(SYSTEM + "\nUse only the following fictional store policy evidence:\n" + context)
                .user(request.text()).call().content();
            return new GroundedAnswer(text, sources);
        }).subscribeOn(Schedulers.boundedElastic()).timeout(RESPONSE_TIMEOUT);
    }

    @PostMapping("/with-tools")
    Mono<Answer> withTools(@Valid @RequestBody Question request) {
        return Mono.fromCallable(() -> new Answer(chatClient.prompt()
                .user(request.text()).tools(policyTools).call().content()))
            .subscribeOn(Schedulers.boundedElastic()).timeout(RESPONSE_TIMEOUT);
    }

    record Question(@NotBlank @Size(max = 1000) String text) {}
    record Answer(String answer) {}
    record GroundedAnswer(String answer, List<String> retrievedSourceIds) {}
    public enum Category { CANCELLATION, RETURNS, OTHER }
    public record Triage(Category category, String summary) {}

    public static final class PolicyTools {
        @Tool(description = "Read the fictional store's public order cancellation policy.")
        public String cancellationPolicy() {
            return PolicyCatalog.CANCELLATION.text();
        }
    }
}
