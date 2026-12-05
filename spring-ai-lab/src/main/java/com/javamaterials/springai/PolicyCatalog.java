package com.javamaterials.springai;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class PolicyCatalog {
    static final Policy CANCELLATION = new Policy("cancel-v1",
        "Orders can be cancelled before dispatch.",
        Set.of("cancel", "cancelled", "cancellation", "dispatch"));
    private static final Policy RETURNS = new Policy("returns-v1",
        "Unused items can be returned within 14 days.",
        Set.of("return", "returns", "unused"));
    private static final List<Policy> POLICIES = List.of(CANCELLATION, RETURNS);

    private PolicyCatalog() {}

    static List<Policy> search(String question) {
        Set<String> terms = Arrays.stream(question.toLowerCase(Locale.ROOT).split("[^a-z]+"))
            .filter(word -> !word.isBlank()).collect(Collectors.toSet());
        return POLICIES.stream()
            .filter(policy -> policy.keywords().stream().anyMatch(terms::contains))
            .toList();
    }

    record Policy(String id, String text, Set<String> keywords) {}
}
