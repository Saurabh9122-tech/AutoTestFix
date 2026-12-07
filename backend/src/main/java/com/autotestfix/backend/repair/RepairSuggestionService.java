package com.autotestfix.backend.repair;

import com.autotestfix.backend.ai.AiDtos.AiRequest;
import com.autotestfix.backend.ai.AiDtos.DiagnosisResponse;
import com.autotestfix.backend.ai.AiDtos.PatchResponse;
import com.autotestfix.backend.ai.AiServiceClient;
import com.autotestfix.backend.localization.FaultLocalizationResult;
import com.autotestfix.backend.localization.FaultLocalizationService;
import com.autotestfix.backend.localization.TestLocalization;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RepairSuggestionService {

    public static final String NOTE =
            "These patches are proposals only. Nothing has been applied to the repository "
                    + "and nothing is verified yet.";

    public record Suggestion(
            String testClass,
            String testMethod,
            DiagnosisResponse diagnosis,
            PatchResponse patch) {
    }

    public record RepairSuggestions(
            String repositoryPath,
            String analysisCategory,
            String note,
            List<Suggestion> suggestions) {
    }

    private final FaultLocalizationService localizationService;
    private final AiServiceClient aiClient;

    public RepairSuggestionService(FaultLocalizationService localizationService,
                                   AiServiceClient aiClient) {
        this.localizationService = localizationService;
        this.aiClient = aiClient;
    }

    /**
     * Runs tests, localizes faults, then asks the AI service for a diagnosis and a patch.
     *
     * @throws IllegalArgumentException if the repository path is invalid (HTTP 400)
     * @throws com.autotestfix.backend.ai.AiServiceException if the AI service fails (HTTP 503)
     */
    public RepairSuggestions suggest(String repositoryPath) {
        FaultLocalizationResult localization = localizationService.localize(repositoryPath);

        List<Suggestion> suggestions = new ArrayList<>();
        for (TestLocalization test : localization.localizations()) {
            AiRequest request = new AiRequest(
                    test.testClass(),
                    test.testMethod(),
                    test.exceptionType(),
                    test.exceptionMessage(),
                    List.of(),
                    test.suspects());
            DiagnosisResponse diagnosis = aiClient.diagnose(request);
            PatchResponse patch = aiClient.patch(request);
            suggestions.add(new Suggestion(test.testClass(), test.testMethod(), diagnosis, patch));
        }
        return new RepairSuggestions(localization.repositoryPath(),
                localization.analysisCategory(), NOTE, suggestions);
    }
}