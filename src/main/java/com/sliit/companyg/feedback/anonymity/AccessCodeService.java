package com.sliit.companyg.feedback.anonymity;

import com.sliit.companyg.feedback.domain.AccessCode;
import com.sliit.companyg.feedback.domain.FeedbackSession;
import com.sliit.companyg.feedback.domain.exception.DuplicateSubmissionException;
import com.sliit.companyg.feedback.domain.exception.InvalidAccessCodeException;
import com.sliit.companyg.feedback.repository.AccessCodeRepository;
import com.sliit.companyg.feedback.repository.SessionRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;


@Service
public class AccessCodeService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int SEGMENT_LENGTH = 4;

    private final AccessCodeRepository accessCodeRepository;
    private final SessionRepository sessionRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccessCodeService(
            AccessCodeRepository accessCodeRepository,
            SessionRepository sessionRepository) {
        this.accessCodeRepository = Objects.requireNonNull(accessCodeRepository, "accessCodeRepository must not be null");
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository must not be null");
    }

    public List<AccessCode> generateBatch(Long sessionId, int count) {
        if (sessionId == null || sessionId <= 0) {
            throw new IllegalArgumentException("sessionId must be positive");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("count must be positive");
        }
        FeedbackSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback session not found: " + sessionId));

        String prefix = session.getModule().getCode();
        Set<String> existing = new HashSet<>();
        for (AccessCode ac : accessCodeRepository.findBySessionId(sessionId)) {
            existing.add(ac.getCode());
        }

        List<AccessCode> batch = new ArrayList<>(count);
        while (batch.size() < count) {
            String candidate = prefix + "-" + randomSegment() + "-" + randomSegment();
            if (existing.add(candidate) && accessCodeRepository.findByCode(candidate).isEmpty()) {
                batch.add(new AccessCode(null, sessionId, candidate, false));
            }
        }
        return accessCodeRepository.saveAll(batch);
    }

    
    public void validateCode(Long sessionId, String rawCode) {
        if (sessionId == null || sessionId <= 0) {
            throw new InvalidAccessCodeException("Invalid feedback session");
        }
        if (rawCode == null || rawCode.isBlank()) {
            throw new InvalidAccessCodeException("Access code must not be blank");
        }
        String normalized = rawCode.trim().toUpperCase();
        AccessCode accessCode = accessCodeRepository.findByCode(normalized)
                .orElseThrow(() -> new InvalidAccessCodeException("Access code is invalid or unrecognized"));

        if (!sessionId.equals(accessCode.getSessionId())) {
            throw new InvalidAccessCodeException("Access code does not belong to this feedback session");
        }
        if (accessCode.isUsed()) {
            throw new DuplicateSubmissionException("This access code has already been used to submit feedback");
        }
    }

    
    public void redeemCode(Long sessionId, String rawCode) {
        validateCode(sessionId, rawCode);
        String normalized = rawCode.trim().toUpperCase();
        boolean redeemed = accessCodeRepository.markUsedIfUnused(sessionId, normalized);
        if (!redeemed) {
            throw new DuplicateSubmissionException("This access code has already been used to submit feedback");
        }
    }

    public int getRemainingUnusedCount(Long sessionId) {
        return accessCodeRepository.countUnusedBySessionId(sessionId);
    }

    
    private String randomSegment() {
        StringBuilder sb = new StringBuilder(SEGMENT_LENGTH);
        for (int i = 0; i < SEGMENT_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(secureRandom.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
