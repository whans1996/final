// Tailwind 이전 확인 (CD-1a AC9, CD-1b AC1). 옮긴 파일에 scoped 스타일·별칭 변수·16진 색이 남지 않았는지 원문으로 본다.
// 이 배열이 이전 대상의 정본이다. 관리자 챌린지 5개는 #243 PR, A 화면 80개는 AM-1이 넣었다.
// 의도된 scoped 스타일(그래프 Vue Flow 덮기·코드 하이라이트·보상 애니메이션)은 넣지 않는다 (AM-1 5절).
import { describe, expect, it } from 'vitest'

const sources = import.meta.glob(
  [
    '../views/concept/ConceptListView.vue',
    '../views/concept/ConceptDetailView.vue',
    '../components/concept/CodeBlock.vue',
    '../components/concept/ConceptAppearances.vue',
    '../components/concept/ConceptCard.vue',
    '../components/concept/ConceptFilterBar.vue',
    '../components/concept/ConceptReviews.vue',
    '../components/concept/MarkdownBody.vue',
    '../components/concept/ReviewForm.vue',
    '../components/concept/StarRating.vue',
    '../components/concept/UserWishes.vue',
    // WP-13a 카드 학습·공개 분석
    '../components/concept/LearningStatusBadge.vue',
    '../components/concept/ConceptStatusChips.vue',
    '../components/concept/ConceptScopeTabs.vue',
    '../components/concept/ConceptNoteSection.vue',
    '../components/concept/ConceptCheckQuiz.vue',
    '../components/showcase/PublicAnalysisRow.vue',
    '../components/user/UserPublicAnalyses.vue',
    '../views/showcase/ShowcaseView.vue',
    '../components/concept/WishButton.vue',
    // WP-13b: 가입·설정 화면 부품
    '../components/common/PasswordInput.vue',
    '../components/settings/PasswordChangeSection.vue',
    '../components/settings/SessionSection.vue',
    '../components/settings/NotificationSettingsSection.vue',
    '../components/community/PostBody.vue',
    '../views/NotificationsView.vue',
    '../views/community/PeopleView.vue',
    '../components/people/PersonRow.vue',
    '../components/community/ReportDialog.vue',
    '../views/admin/AdminCommunityReportsView.vue',
    // UC-2 R1 퀴즈 문항 신고
    '../views/admin/AdminQuizReportsView.vue',
    '../components/quiz/QuizQuestionReport.vue',
    // O-1a AC13~AC15 (#448) 관리자 가입 초대
    '../views/admin/AdminSignupInvitesView.vue',
    // CD-1b: B 나머지 화면 24개 + 공통 셸 3개
    '../views/LoginView.vue',
    '../views/SignupView.vue',
    '../views/MySettingsView.vue',
    '../views/UserProfileView.vue',
    '../views/UserFollowsView.vue',
    '../views/community/FeedView.vue',
    '../views/community/PostDetailView.vue',
    '../views/community/PostListView.vue',
    '../views/community/PostWriteView.vue',
    '../views/admin/concept/AdminConceptEditView.vue',
    '../views/admin/concept/AdminConceptListView.vue',
    '../components/community/AttachmentPicker.vue',
    '../components/community/BoardTabs.vue',
    '../components/community/CommentForm.vue',
    '../components/community/CommentItem.vue',
    '../components/community/PostAttachment.vue',
    '../components/community/PostComments.vue',
    '../components/community/PostRow.vue',
    '../components/follow/FollowSummary.vue',
    '../components/follow/FollowUserItem.vue',
    '../components/feed/FeedItem.vue',
    '../components/concept/admin/AdminConceptForm.vue',
    '../components/concept/admin/AdminConceptStatusTabs.vue',
    '../components/concept/admin/AdminConceptTable.vue',
    '../layouts/AdminLayout.vue',
    '../components/admin/ReportTabs.vue',
    '../views/NotFoundView.vue',
    '../views/SharedLinkView.vue',
    '../views/admin/challenge/AdminChallengeListView.vue',
    '../views/admin/challenge/AdminChallengeEditView.vue',
    '../components/challenge/admin/AdminChallengeForm.vue',
    '../components/challenge/admin/AdminChallengeStatusTabs.vue',
    '../components/challenge/admin/AdminChallengeTable.vue',
    // AM-1: 남은 A 파일 35개 (AC1)
    '../components/analysis/AnalysisConceptsTab.vue',
    '../components/analysis/AnalysisFlowCard.vue',
    '../components/analysis/AnalysisFlowsTab.vue',
    '../components/analysis/AnalysisManagePanel.vue',
    '../components/analysis/AnalysisShareLinks.vue',
    '../components/analysis/AnalysisOverviewTab.vue',
    '../components/analysis/AnalysisStatusBadge.vue',
    '../components/analysis/AnalysisStructureTab.vue',
    '../components/analysis/CodeQaPanel.vue',
    '../components/analysis/CodeQaThreadList.vue',
    '../components/analysis/CodeQaAnswerText.vue', // UX-17 AC36
    '../components/analysis/CodeQaPresets.vue',
    '../components/analysis/CodeQaCitations.vue',
    '../components/analysis/FilePath.vue',
    '../components/analysis/MethodBadge.vue',
    '../components/challenge/ChallengeCard.vue',
    '../components/challenge/ChallengeProgressPath.vue',
    '../components/challenge/ChallengeJoinPanel.vue',
    '../components/challenge/ChallengeProgressBar.vue',
    '../components/challenge/ChallengeProgressNotice.vue',
    '../components/challenge/MyChallengeList.vue',
    '../components/challenge/UserChallenges.vue',
    '../components/recommendation/RecommendationCard.vue',
    '../components/recommendation/RecommendationList.vue',
    '../components/reviewplan/ReviewPlanAddButton.vue',
    '../components/reviewplan/ReviewPlanItem.vue',
    '../components/team/InviteCodeBox.vue',
    '../components/team/MemberUnderstandingTable.vue',
    '../components/team/TeamAnalysisList.vue',
    '../components/team/TeamCard.vue',
    '../components/team/WeakSpots.vue',
    '../components/team/TeamChallengeForm.vue',
    '../components/team/TeamChallengeList.vue',
    '../components/team/TeamChallengeProgress.vue',
    '../components/team/TeamForm.vue',
    '../components/team/TeamMemberList.vue',
    '../views/challenge/ChallengeDetailView.vue',
    '../views/challenge/ChallengeListView.vue',
    '../views/dashboard/DashboardView.vue',
    '../views/reviewplan/ReviewPlanView.vue',
    '../views/team/TeamListView.vue',
    '../views/team/TeamUnderstandingView.vue',
    // WP-10 팀 현황 (SC-41)
    '../views/team/TeamStatusView.vue',
    '../components/team/TeamStatusSummary.vue',
    '../components/team/TeamMemberStatusList.vue',
    '../components/team/OwnershipMap.vue',
    '../components/team/PeerQuestionPanel.vue',
    '../components/team/PeerQuestionForm.vue',
    '../components/team/MemberStatusDrawer.vue',
    // AM-1: 기능 PR에서 이미 옮긴 A 파일 45개 (AC2, 회귀 방지)
    '../views/AnalysisDetailView.vue',
    // FR-1a 분석 방 네 개와 방 틀
    '../views/analysis/rooms/OverviewRoom.vue',
    '../views/analysis/rooms/MapRoom.vue',
    '../views/analysis/rooms/LearnRoom.vue',
    '../views/analysis/rooms/TalkRoom.vue',
    '../components/analysis/room/RoomLayout.vue',
    '../components/analysis/room/JourneyRail.vue',
    '../components/analysis/room/SideDrawer.vue',
    '../components/analysis/room/DrawerConceptCard.vue',
    '../components/analysis/room/FactBadge.vue',
    // FR-1d AC50 개념 그림·AC52 작은 지도 (#591)
    '../components/analysis/room/ConceptPicto.vue',
    '../components/analysis/flow/FlowMiniMap.vue',
    '../components/analysis/AnalysisProgressPanel.vue',
    '../views/AnalysisListView.vue',
    '../views/AnalysisRequestView.vue',
    '../views/QuizView.vue',
    '../views/WrongNoteView.vue',
    '../views/interview/InterviewHomeView.vue',
    '../views/interview/ProjectInterviewView.vue',
    '../views/project/ProjectDetailView.vue',
    '../views/project/ProjectListView.vue',
    '../views/team/TeamDetailView.vue',
    '../views/team/TeamProjectView.vue',
    '../components/analysis/AnalysisFilesTab.vue',
    '../components/analysis/ResultHeaderBar.vue',
    '../components/analysis/ProjectGlance.vue',
    '../components/analysis/AnalysisProgressSteps.vue',
    '../components/analysis/AnalysisQuizTab.vue',
    '../components/analysis/CodeViewer.vue',
    '../components/analysis/FileExplainRequest.vue',
    '../components/analysis/UnselectedFileList.vue',
    '../components/analysis/LevelSwitcher.vue',
    '../components/analysis/LevelMissingNote.vue',
    '../components/analysis/ExplanationParagraph.vue',
    '../views/admin/AdminExplanationReportsView.vue',
    '../components/dashboard/LearningSummaryPanel.vue',
    '../components/dashboard/NcsProgressPanel.vue',
    '../components/coverletter/CoverLetterEvidencePanel.vue',
    '../components/coverletter/CoverLetterHistory.vue',
    '../components/coverletter/CoverLetterInput.vue',
    '../components/coverletter/CoverLetterJobMatch.vue',
    '../components/coverletter/CoverLetterMaterial.vue',
    '../components/coverletter/CoverLetterQuestions.vue',
    '../components/coverletter/CoverLetterResult.vue',
    '../components/coverletter/CoverLetterSentence.vue',
    '../components/coverletter/CoverLetterStrengths.vue',
    '../components/coverletter/CoverLetterTab.vue',
    // FR-1f 자소서 ↔ 면접·공고 스킬 대조·개발 뉴스 (SC-47)
    '../components/coverletter/ConsistencyMark.vue',
    '../components/coverletter/CoverLetterInterview.vue',
    '../components/job/JobPostingSkills.vue',
    '../components/news/NewsRow.vue',
    '../views/news/NewsView.vue',
    '../components/interview/EvidenceLinks.vue',
    '../components/interview/InterviewAnswerBox.vue',
    '../components/interview/InterviewAnswerHistory.vue',
    '../components/interview/InterviewFeedback.vue',
    '../components/interview/InterviewQuestionCard.vue',
    '../components/interview/InterviewTab.vue',
    '../components/interview/InterviewUpdateNotice.vue',
    '../components/interview/PitchScriptCard.vue',
    '../components/interview/PitchTab.vue',
    '../components/interview/PortfolioExportButton.vue',
    '../components/interview/RehearsalMode.vue',
    '../components/interview/RehearsalSummary.vue',
    '../components/interview/TechChoiceList.vue',
    '../components/project/LatestCommitBadge.vue',
    '../components/project/ProjectVersionList.vue',
    '../components/quiz/QuizAttemptHistory.vue',
    '../components/quiz/QuizQuestion.vue',
    '../components/quiz/WrongNoteItem.vue',
    '../components/reviewplan/NcsPlanAdder.vue',
    '../components/team/ModuleUnderstandingBars.vue',
    '../components/team/NcsUnderstandingBars.vue',
    '../components/team/OwnershipPicker.vue',
    '../components/team/TeamAnalysisPicker.vue',
    '../components/team/TeamProjectList.vue',
    '../components/team/TeamProjectMembersTable.vue',
    '../components/team/TeamShareLevelPicker.vue',
    '../components/usage/AiRemainingNote.vue',
    '../components/usage/AiUsagePanel.vue',
    // WP-8 직무 (새 화면 조각)
    '../components/job/JobPicker.vue',
    '../components/job/JobMapPanel.vue',
    '../components/job/JobFocusNote.vue',
    '../components/job/JobBadge.vue',
    '../components/job/CareerGoalForm.vue',
    '../components/team/TeamJobDistribution.vue',
    '../components/team/TeamHeatmap.vue',
    '../components/team/MyRadar.vue',
    '../components/team/TeamAuthorsPanel.vue',
    '../components/team/TeamMapOverlay.vue',
    // WP-7 학습 루프
    '../views/reviewplan/TodayReviewView.vue',
    '../components/reviewplan/GradeButtons.vue',
    '../components/quiz/QuizNextActions.vue',
    '../components/dashboard/OnboardingSteps.vue',
    '../components/dashboard/TodayPath.vue', // NU-3 AC15·AC16 (WP-7b AC27 TodayPanel을 흡수)
    '../components/dashboard/MyProjectsPanel.vue', // NU-3 AC17
    '../components/dashboard/LearningCalendar.vue',
    '../components/settings/LearningGoalSection.vue', // WP-7b AC25
    '../components/quiz/QuizQuestionManager.vue', // WP-7b AC19
    '../components/quiz/EvidenceLink.vue', // NU-3 AC4
    // UX-7 입문자 UX: 새 화면 부품
    '../components/analysis/SampleQuiz.vue', // #589 (지운 JourneyBar 자리, #582)
    '../components/analysis/PracticeTasks.vue', // AC89
    '../components/analysis/AnalysisPortfolioButton.vue', // AC90
    '../components/analysis/QuizOneByOne.vue',
    '../components/analysis/map/StudyMapList.vue',
    '../components/replay/FlowSequence.vue',
    '../components/project/ProjectAnalysisStatus.vue',
    '../components/common/GlossaryTerm.vue',
    '../components/concept/ConceptDiagram.vue',
    '../views/concept/ConceptTrackView.vue',
    '../components/concept/ConceptTrackRow.vue',
    '../views/help/HelpStartView.vue',
    '../views/help/HelpMapView.vue',
    '../views/help/HelpGlossaryView.vue',
    '../components/job/CareerRolePicker.vue',
    '../components/dashboard/CareerReadinessPanel.vue',
    '../components/dashboard/StartGuideCard.vue',
    // FR-1b 체험·3질문·말풍선 도움말 (CoachMark는 등장 애니메이션 <style>이 있어 넣지 않는다)
    '../views/onboarding/TrialView.vue',
    '../views/onboarding/WelcomeView.vue',
    '../components/onboarding/ChoiceCards.vue',
    '../components/onboarding/CoachHost.vue',
    // UX-17 길잡이 안내·프로젝트 고르기
    '../components/onboarding/GuideTour.vue',
    '../components/shell/GuideButton.vue',
    '../components/dashboard/ProjectChooser.vue',
  ],
  { query: '?raw', import: 'default', eager: true },
)

const FORBIDDEN = [
  { name: '<style> 블록', pattern: /<style[\s>]/ },
  { name: '별칭 변수 --color-primary', pattern: /--color-primary\b/ },
  { name: '별칭 변수 --color-background', pattern: /--color-background\b/ },
  { name: '별칭 변수 --space-*', pattern: /--space-/ },
  { name: '별칭 변수 --radius', pattern: /--radius\b/ },
  {
    name: '16진 색',
    pattern: /#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})(?![0-9A-Za-z_-])/,
  },
]

// 주석의 이슈 번호(#206)가 3자리 16진 색으로 잡히지 않게 주석을 빼고 본다 (CD-1b)
const withoutComments = (source) =>
  source
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .replace(/^\s*\/\/.*$/gm, '')

describe('Tailwind 이전 (CD-1a AC9, CD-1b AC1, AM-1 AC1·AC2)', () => {
  it('CD-1b AC1 16진 색 검사는 3·4·6·8자리 색을 잡고 이슈 번호·id는 넘긴다', () => {
    const hex = FORBIDDEN.find(({ name }) => name === '16진 색').pattern
    for (const color of ['#fff', '#ffff', '#a1b2c3', '#a1b2c3d4']) {
      expect({ color, hit: hex.test(`color: ${color};`) }).toEqual({ color, hit: true })
    }
    for (const text of ['#12345', '#main', '#a1b2c3d4e', 'href="#top"']) {
      expect({ text, hit: hex.test(text) }).toEqual({ text, hit: false })
    }
  })

  it('AC9·CD-1b AC1·#243·AM-1 AC2·WP-6·WP-8·WP-13a·WP-13b·WP-7·WP-7b·WP-10·WP-9·O-1a·WP-15·UC-2·NU-1h·NU-3·AX-1·UX-4·UX-7·FR-1a·FR-1h·FR-1b·FR-1d·FR-1f·UX-17 대상 238개 파일을 모두 읽는다', () => {
    expect(Object.keys(sources)).toHaveLength(238)
  })

  for (const [path, source] of Object.entries(sources)) {
    it(`AC9·AC1 ${path.replace('../', '')}에 scoped 스타일·별칭 변수·16진 색이 없다`, () => {
      const found = FORBIDDEN.filter(({ pattern }) => pattern.test(withoutComments(source))).map(
        ({ name }) => name,
      )
      expect(found).toEqual([])
    })
  }
})

// NU-1h 리뷰: 화면 제목·숫자 글자 크기는 임의 값(text-[34px] 등) 대신 글자 크기 토큰을 쓴다
describe('NU-1h 글자 크기 토큰 (reviewer)', () => {
  const ARBITRARY_TEXT_SIZE = /\btext-\[\d/
  for (const path of [
    '../views/LoginView.vue',
    '../views/community/PostDetailView.vue',
    '../views/UserProfileView.vue',
  ]) {
    it(`NU1h AC-H1·AC-H2 ${path.replace('../', '')}의 글자 크기는 임의 값 대신 토큰을 쓴다 (reviewer)`, () => {
      expect(sources[path]).toBeTruthy()
      expect(withoutComments(sources[path])).not.toMatch(ARBITRARY_TEXT_SIZE)
    })
  }
})
