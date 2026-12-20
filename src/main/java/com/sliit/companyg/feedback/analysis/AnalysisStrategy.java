package com.sliit.companyg.feedback.analysis;

import com.sliit.companyg.feedback.domain.Answer;
import com.sliit.companyg.feedback.domain.Question;
import com.sliit.companyg.feedback.domain.QuestionAnalysis;

import java.util.List;


public interface AnalysisStrategy {
    QuestionAnalysis analyze(Question question, List<Answer> answers);
}
