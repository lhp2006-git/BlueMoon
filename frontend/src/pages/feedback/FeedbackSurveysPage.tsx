import { useEffect, useState } from 'react';
import {
  feedbackService,
  type FeedbackCategory,
  type FeedbackResponseDto,
  type FeedbackStatus,
  type SurveyDto,
  type SurveyResponseDto,
} from '@/services/feedbackService';
import { useAuth } from '@/hooks/useAuth';

export function FeedbackSurveysPage() {
  const { user } = useAuth();
  const isStaff = Boolean(user?.roles?.some((r) => r === 'ADMIN' || r === 'MANAGER'));

  const [feedbackList, setFeedbackList] = useState<FeedbackResponseDto[]>([]);
  const [surveys, setSurveys] = useState<SurveyDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [category, setCategory] = useState<FeedbackCategory>('SERVICE_QUALITY');
  const [subject, setSubject] = useState('');
  const [content, setContent] = useState('');
  const [answerMap, setAnswerMap] = useState<Record<number, string>>({});
  const [replyMap, setReplyMap] = useState<Record<number, string>>({});
  const [surveyResultsMap, setSurveyResultsMap] = useState<Record<number, SurveyResponseDto[]>>({});

  const [surveyTitle, setSurveyTitle] = useState('');
  const [surveyDescription, setSurveyDescription] = useState('');
  const [surveyDays, setSurveyDays] = useState(7);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [fbList, surveyList] = await Promise.all([
        isStaff ? feedbackService.listAllFeedback() : feedbackService.listMyFeedback(),
        feedbackService.listAvailableSurveys(),
      ]);
      setFeedbackList(fbList);
      setSurveys(surveyList);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải dữ liệu góp ý & khảo sát');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, [isStaff]);

  const handleSubmitFeedback = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await feedbackService.submitFeedback({ category, subject, content });
      setSubject('');
      setContent('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gửi góp ý thất bại');
    }
  };

  const handleSubmitSurvey = async (surveyId: number) => {
    const answer = answerMap[surveyId]?.trim();
    if (!answer) return;
    setError(null);
    try {
      await feedbackService.submitSurveyResponse(surveyId, answer);
      setAnswerMap((prev) => ({ ...prev, [surveyId]: '' }));
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gửi khảo sát thất bại');
    }
  };

  const handleReplyFeedback = async (feedbackId: number) => {
    const reply = replyMap[feedbackId]?.trim();
    if (!reply) return;
    setError(null);
    try {
      await feedbackService.addReply(feedbackId, reply);
      setReplyMap((prev) => ({ ...prev, [feedbackId]: '' }));
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gửi phản hồi thất bại');
    }
  };

  const handleStatusChange = async (feedbackId: number, status: FeedbackStatus) => {
    setError(null);
    try {
      await feedbackService.updateFeedbackStatus(feedbackId, status);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Cập nhật trạng thái thất bại');
    }
  };

  const handleViewSurveyResults = async (surveyId: number) => {
    setError(null);
    try {
      const results = await feedbackService.getSurveyResults(surveyId);
      setSurveyResultsMap((prev) => ({ ...prev, [surveyId]: results }));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải kết quả khảo sát');
    }
  };

  const handleCreateSurvey = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const now = new Date();
      const end = new Date(now.getTime() + surveyDays * 24 * 60 * 60 * 1000);
      await feedbackService.createSurvey({
        title: surveyTitle,
        description: surveyDescription.trim() || undefined,
        startAt: now.toISOString(),
        endAt: end.toISOString(),
        status: 'OPEN',
      });
      setSurveyTitle('');
      setSurveyDescription('');
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Tạo khảo sát thất bại');
    }
  };

  return (
    <div className="space-y-6 p-6">
      <div>
        <h1 className="text-2xl font-bold text-heading">Góp ý & Khảo sát cư dân</h1>
        <p className="text-sm text-muted">
          Gửi ý kiến đóng góp chất lượng dịch vụ và tham gia các khảo sát từ Ban quản lý.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-error/25 bg-error-bg px-4 py-3 text-sm text-error">
          {error}
        </div>
      )}

      {isStaff ? (
        <form
          onSubmit={handleCreateSurvey}
          className="space-y-4 rounded-xl border border-border bg-white p-5 shadow-sm"
        >
          <h2 className="text-lg font-semibold text-heading">Tạo khảo sát mới</h2>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            <input
              type="text"
              required
              placeholder="Tiêu đề khảo sát"
              value={surveyTitle}
              onChange={(e) => setSurveyTitle(e.target.value)}
              className="md:col-span-2 rounded-lg border border-border px-3 py-2 text-sm"
            />
            <select
              value={surveyDays}
              onChange={(e) => setSurveyDays(Number(e.target.value))}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            >
              <option value={3}>Mở trong 3 ngày</option>
              <option value={7}>Mở trong 7 ngày</option>
              <option value={14}>Mở trong 14 ngày</option>
              <option value={30}>Mở trong 30 ngày</option>
            </select>
          </div>
          <textarea
            rows={2}
            placeholder="Mô tả / Câu hỏi khảo sát..."
            value={surveyDescription}
            onChange={(e) => setSurveyDescription(e.target.value)}
            className="w-full rounded-lg border border-border px-3 py-2 text-sm"
          />
          <button
            type="submit"
            className="rounded-lg bg-success px-4 py-2 text-sm font-medium text-white hover:bg-success/90"
          >
            Tạo khảo sát
          </button>
        </form>
      ) : (
        <form
          onSubmit={handleSubmitFeedback}
          className="space-y-4 rounded-xl border border-border bg-white p-5 shadow-sm"
        >
          <h2 className="text-lg font-semibold text-heading">Gửi góp ý mới</h2>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as FeedbackCategory)}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            >
              <option value="SERVICE_QUALITY">Chất lượng dịch vụ</option>
              <option value="SECURITY">An ninh</option>
              <option value="CLEANLINESS">Vệ sinh</option>
              <option value="FACILITY">Tiện ích chung</option>
              <option value="OTHER">Khác</option>
            </select>
            <input
              type="text"
              required
              placeholder="Tiêu đề góp ý"
              value={subject}
              onChange={(e) => setSubject(e.target.value)}
              className="rounded-lg border border-border px-3 py-2 text-sm"
            />
          </div>
          <textarea
            required
            rows={3}
            placeholder="Nội dung chi tiết..."
            value={content}
            onChange={(e) => setContent(e.target.value)}
            className="w-full rounded-lg border border-border px-3 py-2 text-sm"
          />
          <button
            type="submit"
            className="rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary-dark"
          >
            Gửi góp ý
          </button>
        </form>
      )}

      <div className="rounded-xl border border-border bg-white p-5 shadow-sm">
        <h2 className="mb-4 text-lg font-semibold text-heading">
          {isStaff ? 'Danh sách góp ý toàn hệ thống' : 'Góp ý của tôi'}
        </h2>
        {loading ? (
          <p className="text-sm text-muted">Đang tải...</p>
        ) : feedbackList.length === 0 ? (
          <p className="text-sm text-muted">Chưa có góp ý nào.</p>
        ) : (
          <div className="space-y-3">
            {feedbackList
              .filter((fb) => fb.status !== 'CLOSED')
              .map((fb) => (
              <div key={fb.feedbackId} className="rounded-lg border border-border p-4 text-sm">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-heading">{fb.subject}</span>
                  {isStaff ? (
                    <select
                      value={fb.status}
                      onChange={(e) => void handleStatusChange(fb.feedbackId, e.target.value as FeedbackStatus)}
                      className="rounded border border-border bg-white px-2 py-0.5 text-xs font-medium text-body"
                    >
                      <option value="OPEN">OPEN</option>
                      <option value="IN_REVIEW">IN_REVIEW</option>
                      <option value="RESOLVED">RESOLVED</option>
                      <option value="CLOSED">CLOSED</option>
                    </select>
                  ) : (
                    <span className="rounded bg-surface-muted px-2 py-0.5 text-xs font-medium text-body">
                      {fb.status}
                    </span>
                  )}
                </div>
                <p className="mt-1 text-body">{fb.content}</p>
                {fb.responses.length > 0 && (
                  <div className="mt-3 space-y-1 border-t border-border pt-2 text-xs text-muted">
                    {fb.responses.map((r) => (
                      <div key={r.responseId}>
                        <span className="font-medium text-body">{r.respondedByName}:</span>{' '}
                        {r.responseContent}
                      </div>
                    ))}
                  </div>
                )}
                {isStaff && (
                  <div className="mt-3 flex gap-2 border-t border-border pt-3">
                    <input
                      type="text"
                      placeholder="Nhập phản hồi của Ban quản lý..."
                      value={replyMap[fb.feedbackId] ?? ''}
                      onChange={(e) =>
                        setReplyMap((prev) => ({ ...prev, [fb.feedbackId]: e.target.value }))
                      }
                      className="flex-1 rounded-lg border border-border px-3 py-1.5 text-sm"
                    />
                    <button
                      type="button"
                      onClick={() => void handleReplyFeedback(fb.feedbackId)}
                      className="rounded-lg bg-primary px-3 py-1.5 text-sm font-medium text-white hover:bg-primary-dark"
                    >
                      Trả lời
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="rounded-xl border border-border bg-white p-5 shadow-sm">
        <h2 className="mb-4 text-lg font-semibold text-heading">Khảo sát đang mở</h2>
        {surveys.length === 0 ? (
          <p className="text-sm text-muted">Hiện không có khảo sát nào đang mở.</p>
        ) : (
          <div className="space-y-4">
            {surveys.map((s) => (
              <div key={s.surveyId} className="rounded-lg border border-border p-4 text-sm">
                <div className="flex items-center justify-between">
                  <div className="font-semibold text-heading">{s.title}</div>
                  {isStaff && (
                    <button
                      type="button"
                      onClick={() => void handleViewSurveyResults(s.surveyId)}
                      className="rounded bg-surface-muted px-2.5 py-1 text-xs font-medium text-body hover:bg-border"
                    >
                      Xem kết quả
                    </button>
                  )}
                </div>
                {s.description && <p className="mt-1 text-body">{s.description}</p>}
                {isStaff && surveyResultsMap[s.surveyId] && (
                  <div className="mt-3 space-y-1 rounded bg-surface-muted p-3 text-xs text-body">
                    <div className="font-semibold text-heading">
                      Tổng số phản hồi: {surveyResultsMap[s.surveyId].length}
                    </div>
                    {surveyResultsMap[s.surveyId].map((r) => (
                      <div key={r.surveyResponseId}>• {r.answerPayload}</div>
                    ))}
                  </div>
                )}
                {!isStaff && (
                  <div className="mt-3 flex gap-2">
                    <input
                      type="text"
                      placeholder="Nhập câu trả lời khảo sát..."
                      value={answerMap[s.surveyId] ?? ''}
                      onChange={(e) =>
                        setAnswerMap((prev) => ({ ...prev, [s.surveyId]: e.target.value }))
                      }
                      className="flex-1 rounded-lg border border-border px-3 py-1.5 text-sm"
                    />
                    <button
                      type="button"
                      onClick={() => void handleSubmitSurvey(s.surveyId)}
                      className="rounded-lg bg-success px-3 py-1.5 text-sm font-medium text-white hover:bg-success/90"
                    >
                      Gửi khảo sát
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
