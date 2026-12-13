import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { expertService } from '../../services/expertService';
import Alert from '../../components/Alert';
import { SkeletonCardGrid } from '../../components/Skeleton';
import { MicButton, SpeakButton, VoicePrivacyNote } from '../../components/VoiceButtons';
import { Send, ArrowLeft, User } from 'lucide-react';
import { formatDateTime } from '../../utils/formatters';

const ExpertQueryDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const lang = i18n.language || 'en';

  const [query, setQuery] = useState(null);
  const [responseText, setResponseText] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchDetail = async () => {
      try {
        const data = await expertService.getQueryById(id);
        setQuery(data);
        if (data.response) {
          setResponseText(data.response);
        }
      } catch {
        setError(t('expert.loadDetailError'));
      } finally {
        setLoading(false);
      }
    };

    fetchDetail();
  }, [id, t]);

  const handleSubmitResponse = async (e) => {
    e.preventDefault();
    if (!responseText.trim()) return;

    setError('');
    setMessage('');
    setSubmitting(true);

    try {
      const updated = await expertService.respondToQuery(id, responseText.trim());
      setQuery(updated);
      setMessage(t('expert.publishSuccess'));
    } catch {
      setError(t('expert.publishError'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <SkeletonCardGrid count={2} columns="grid-cols-1" />;
  if (!query) return <Alert type="error" message={t('expert.notFound')} />;

  return (
    <div className="max-w-4xl space-y-6">
      <button
        type="button"
        onClick={() => navigate('/expert/queries')}
        className="flex items-center gap-1.5 text-xs font-semibold text-slate-300 hover:text-white transition-colors min-h-11"
      >
        <ArrowLeft className="w-4 h-4" />
        <span>{t('expert.backToQueries')}</span>
      </button>

      {message && <Alert type="success" message={message} onClose={() => setMessage('')} />}
      {error && <Alert type="error" message={error} onClose={() => setError('')} />}

      <div className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-800 pb-4">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-400 flex items-center justify-center shrink-0">
              <User className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <h3 className="text-base font-bold text-white truncate">{query.farmer?.name}</h3>
              <p className="text-xs text-slate-400 truncate">{query.farmer?.email}</p>
            </div>
          </div>
          <span className="text-xs text-slate-400">{formatDateTime(query.createdAt, lang)}</span>
        </div>

        <div>
          <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
            <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
              {t('expert.farmerQuestionLabel')}
            </span>
            <SpeakButton text={query.question} />
          </div>
          <p className="text-white text-base font-medium bg-slate-950 p-4 rounded-xl border border-slate-800/80 leading-relaxed">
            {query.question}
          </p>
        </div>
      </div>

      <form onSubmit={handleSubmitResponse} className="bg-slate-900/80 rounded-2xl p-6 border border-slate-800 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <label htmlFor="expert-solution-input" className="block text-xs font-semibold text-slate-300 uppercase tracking-wider">
            {t('expert.solutionLabel')}
          </label>
          <MicButton
            disabled={submitting}
            onTranscript={(text) => setResponseText((prev) => (prev ? `${prev} ${text}` : text))}
            onVoiceError={(msg) => setError(msg)}
          />
        </div>
        <textarea
          id="expert-solution-input"
          rows={6}
          required
          value={responseText}
          onChange={(e) => setResponseText(e.target.value)}
          className="w-full p-4 bg-slate-950 border border-slate-800 rounded-xl text-white text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 placeholder-slate-500 leading-relaxed"
          placeholder={t('expert.solutionPlaceholder')}
        />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <VoicePrivacyNote />
          <button
            type="submit"
            disabled={submitting || !responseText.trim()}
            className="flex items-center gap-2 px-5 min-h-11 bg-blue-600 hover:bg-blue-500 text-white font-semibold rounded-xl text-sm shadow-lg shadow-blue-950 transition-colors disabled:opacity-50"
          >
            <Send className="w-4 h-4" />
            <span>{submitting ? t('expert.publishingBtn') : t('expert.publishBtn')}</span>
          </button>
        </div>
      </form>
    </div>
  );
};

export default ExpertQueryDetail;
