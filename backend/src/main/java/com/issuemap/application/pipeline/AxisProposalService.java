package com.issuemap.application.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.issuemap.domain.issue.Axis;
import com.issuemap.domain.issue.AxisProposal;
import com.issuemap.domain.issue.AxisProposalStatus;
import com.issuemap.domain.issue.Issue;
import com.issuemap.domain.source.RawArticle;
import com.issuemap.infrastructure.llm.LlmRequest;
import com.issuemap.infrastructure.llm.LlmResponse;
import com.issuemap.infrastructure.llm.LlmRouter;
import com.issuemap.infrastructure.persistence.AxisProposalRepository;
import com.issuemap.infrastructure.persistence.AxisRepository;
import com.issuemap.infrastructure.persistence.IssueRepository;
import com.issuemap.infrastructure.persistence.RawArticleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AI가 이슈와 최근 기사들을 바탕으로 "축(axis)" 후보를 뽑아 axis_proposal에 PENDING으로 적재.
 * 사람이 approve 하면 axis 테이블에 실제 축이 생성되고, reject 하면 상태만 바뀐다.
 * finalize()는 이슈의 axes_finalized_at을 찍어서 다음 단계(분류·생성) 파이프라인의 게이트를 연다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AxisProposalService {

    private static final String TASK = "axis-propose";
    private static final int MAX_ARTICLES_FOR_PROMPT = 30;

    private final IssueRepository issueRepo;
    private final AxisRepository axisRepo;
    private final AxisProposalRepository proposalRepo;
    private final RawArticleRepository articleRepo;
    private final LlmRouter llm;
    private final ObjectMapper json = new ObjectMapper();

    /** Trigger a proposal run for an issue. Returns the newly-created PENDING rows. */
    @Transactional
    public List<AxisProposal> propose(Long issueId) {
        Issue issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found: " + issueId));

        List<RawArticle> articles = articleRepo.findRecent(PageRequest.of(0, MAX_ARTICLES_FOR_PROMPT));

        String prompt = buildPrompt(issue, articles);
        LlmResponse resp = llm.complete(LlmRequest.builder()
                .task(TASK)
                .systemPrompt("당신은 시사 이슈를 입체적으로 조망하는 편집자입니다. JSON만 반환하세요.")
                .userPrompt(prompt)
                .maxTokens(1800)
                .temperature(0.4)
                .build());

        List<ParsedAxis> parsed = parse(resp.getContent());
        List<AxisProposal> saved = new ArrayList<>();
        for (ParsedAxis p : parsed) {
            AxisProposal proposal = AxisProposal.builder()
                    .issueId(issueId)
                    .name(p.name)
                    .description(p.description)
                    .reason(p.reason)
                    .priority(p.priority)
                    .status(AxisProposalStatus.PENDING)
                    .aiModel(resp.getModel())
                    .build();
            saved.add(proposalRepo.save(proposal));
        }
        log.info("Proposed {} axes for issue {}", saved.size(), issueId);
        return saved;
    }

    @Transactional
    public Axis approve(Long proposalId, Long editorId) {
        AxisProposal p = proposalRepo.findById(proposalId)
                .orElseThrow(() -> new IllegalArgumentException("Proposal not found: " + proposalId));
        if (p.getStatus() != AxisProposalStatus.PENDING) {
            throw new IllegalStateException("Proposal is not pending: " + p.getStatus());
        }

        int nextOrder = nextOrderIndex(p.getIssueId());
        Axis axis = Axis.builder()
                .issueId(p.getIssueId())
                .name(p.getName())
                .description(p.getDescription())
                .orderIndex(nextOrder)
                .build();
        axis = axisRepo.save(axis);

        p.setStatus(AxisProposalStatus.APPROVED);
        p.setApprovedAxisId(axis.getId());
        p.setDecidedAt(Instant.now());
        p.setDecidedBy(editorId);
        proposalRepo.save(p);
        return axis;
    }

    @Transactional
    public void reject(Long proposalId, Long editorId, String note) {
        AxisProposal p = proposalRepo.findById(proposalId)
                .orElseThrow(() -> new IllegalArgumentException("Proposal not found: " + proposalId));
        if (p.getStatus() != AxisProposalStatus.PENDING) {
            throw new IllegalStateException("Proposal is not pending: " + p.getStatus());
        }
        p.setStatus(AxisProposalStatus.REJECTED);
        p.setDecidedAt(Instant.now());
        p.setDecidedBy(editorId);
        p.setNote(note);
        proposalRepo.save(p);
    }

    @Transactional
    public Axis addManualAxis(Long issueId, String name, String description) {
        Axis axis = Axis.builder()
                .issueId(issueId)
                .name(name)
                .description(description)
                .orderIndex(nextOrderIndex(issueId))
                .build();
        return axisRepo.save(axis);
    }

    @Transactional
    public Issue finalizeAxes(Long issueId) {
        Issue issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found: " + issueId));
        List<Axis> axes = axisRepo.findByIssueIdOrderByOrderIndexAsc(issueId);
        if (axes.isEmpty()) {
            throw new IllegalStateException("최소 1개 이상의 축이 승인되어 있어야 확정할 수 있습니다");
        }
        issue.setAxesFinalizedAt(Instant.now());
        return issueRepo.save(issue);
    }

    @Transactional
    public Issue unlockAxes(Long issueId) {
        Issue issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new IllegalArgumentException("Issue not found: " + issueId));
        issue.setAxesFinalizedAt(null);
        return issueRepo.save(issue);
    }

    @Transactional(readOnly = true)
    public List<AxisProposal> list(Long issueId) {
        return proposalRepo.findByIssueIdOrderByPriorityAscCreatedAtAsc(issueId);
    }

    private int nextOrderIndex(Long issueId) {
        return axisRepo.findByIssueIdOrderByOrderIndexAsc(issueId).stream()
                .mapToInt(a -> a.getOrderIndex() == null ? 0 : a.getOrderIndex())
                .max().orElse(0) + 1;
    }

    private String buildPrompt(Issue issue, List<RawArticle> articles) {
        String template;
        try {
            template = new String(
                    new ClassPathResource("prompts/axis_propose.txt").getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load axis_propose prompt", e);
        }

        StringBuilder list = new StringBuilder();
        int i = 1;
        for (RawArticle a : articles) {
            list.append(i++).append(". ").append(a.getTitle() == null ? "(제목 없음)" : a.getTitle());
            if (a.getPublishedAt() != null) {
                list.append(" [").append(a.getPublishedAt()).append("]");
            }
            if (a.getContentText() != null && !a.getContentText().isBlank()) {
                String snippet = a.getContentText().strip();
                if (snippet.length() > 240) snippet = snippet.substring(0, 240) + "...";
                list.append("\n   ").append(snippet.replace("\n", " "));
            }
            list.append("\n");
        }
        if (articles.isEmpty()) {
            list.append("(아직 수집된 기사가 없습니다. 이슈 설명만 바탕으로 축을 제안하세요.)");
        }

        return template
                .replace("{{issueTitle}}", safe(issue.getTitle()))
                .replace("{{issueDescription}}", safe(issue.getDescription()))
                .replace("{{articleCount}}", String.valueOf(articles.size()))
                .replace("{{articleList}}", list.toString());
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }

    private List<ParsedAxis> parse(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("LLM이 빈 응답을 반환했습니다");
        }
        String trimmed = stripFence(content.strip());
        try {
            JsonNode root = json.readTree(trimmed);
            if (!root.isArray()) {
                throw new IllegalStateException("LLM 응답이 JSON 배열이 아닙니다");
            }
            List<ParsedAxis> out = new ArrayList<>();
            Set<Integer> seenPriorities = new HashSet<>();
            int fallback = 1;
            for (JsonNode n : root) {
                String name = text(n, "name");
                String description = text(n, "description");
                String reason = text(n, "reason");
                int priority = n.hasNonNull("priority") ? n.get("priority").asInt(fallback) : fallback;
                while (!seenPriorities.add(priority)) priority++;
                if (name == null || name.isBlank()) continue;
                if (reason == null || reason.isBlank()) reason = "(AI가 이유를 제공하지 않음)";
                out.add(new ParsedAxis(name.trim(), description, reason, priority));
                fallback++;
            }
            out.sort(Comparator.comparingInt(p -> p.priority));
            if (out.isEmpty()) throw new IllegalStateException("파싱된 축이 없습니다");
            return out;
        } catch (IOException e) {
            throw new IllegalStateException("LLM 응답 파싱 실패: " + e.getMessage() + "\n응답: " + trimmed, e);
        }
    }

    private static String stripFence(String s) {
        if (s.startsWith("```")) {
            int nl = s.indexOf('\n');
            if (nl > 0) s = s.substring(nl + 1);
            if (s.endsWith("```")) s = s.substring(0, s.length() - 3);
        }
        return s.strip();
    }

    private static String text(JsonNode n, String field) {
        return n.hasNonNull(field) ? n.get(field).asText() : null;
    }

    private record ParsedAxis(String name, String description, String reason, int priority) {}
}
