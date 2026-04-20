export interface IssueSummary {
  id: number;
  slug: string;
  title: string;
  description: string | null;
  updatedAt: string;
}

export interface Axis {
  id: number;
  name: string;
  description: string | null;
  orderIndex: number;
}

export interface Citation {
  rawArticleId: number;
  quote: string;
  footnoteKey: string | null;
  sourceName: string | null;
  url: string | null;
}

export interface EssayUpdate {
  id: number;
  summary: string;
  bodyMarkdown: string;
  eventAt: string | null;
  publishedAt: string | null;
  citations: Citation[];
}

export interface EssaySection {
  id: number;
  axisId: number;
  bodyMarkdown: string;
  citations: Citation[];
  updates: EssayUpdate[];
}

export interface EssayBase {
  id: number;
  version: number;
  publishedAt: string | null;
  introMarkdown: string | null;
  sections: EssaySection[];
}

export interface IssueDetail {
  id: number;
  slug: string;
  title: string;
  description: string | null;
  axes: Axis[];
  essayBase: EssayBase | null;
  lastUpdatedAt: string;
}

export type ReviewContentType = 'UPDATE' | 'BASE_REWRITE';
export type ReviewStatus = 'PENDING' | 'APPROVED' | 'EDITED_APPROVED' | 'REJECTED';

export interface ReviewItem {
  id: number;
  contentType: ReviewContentType;
  contentRefId: number;
  issueId: number;
  axisId: number | null;
  aiDraftMarkdown: string;
  aiSummary: string | null;
  aiConfidenceScore: number | null;
  flagReasons: string[];
  status: ReviewStatus;
  createdAt: string;
  resolvedAt: string | null;
}

export type SourceType = 'RSS' | 'YOUTUBE' | 'BLOG';

export interface Source {
  id: number;
  type: SourceType;
  name: string;
  url: string;
  externalRef: string | null;
  credibilityTier: string;
  language: string;
  isActive: boolean;
  lastCrawledAt: string | null;
  lastError: string | null;
}

export interface Issue {
  id: number;
  slug: string;
  title: string;
  description: string | null;
  status: 'ACTIVE' | 'ARCHIVED';
  axesFinalizedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export type AxisProposalStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface AxisProposal {
  id: number;
  issueId: number;
  name: string;
  description: string | null;
  reason: string;
  priority: number;
  status: AxisProposalStatus;
  aiModel: string | null;
  approvedAxisId: number | null;
  createdAt: string;
  decidedAt: string | null;
  note: string | null;
}

export type PipelineStage =
  | 'AXIS_PROPOSAL'
  | 'AXIS_FINALIZE'
  | 'CLASSIFICATION'
  | 'ESSAY_BASE'
  | 'REVIEW'
  | 'LIVE';

export interface PipelineStatus {
  sources: { activeCount: number };
  articles: { totalArticles: number; linkedToIssue: number };
  axes: {
    approvedCount: number;
    pendingCount: number;
    rejectedCount: number;
    finalizedAt: string | null;
  };
  essayBase: { version: number | null; status: string | null };
  review: { pendingCount: number };
  currentStage: PipelineStage;
}
