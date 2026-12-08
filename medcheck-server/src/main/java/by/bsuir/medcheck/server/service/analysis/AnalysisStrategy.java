package by.bsuir.medcheck.server.service.analysis;

import java.util.List;

public interface AnalysisStrategy {

    List<AnalysisFinding> analyze(AnalysisContext context);
}