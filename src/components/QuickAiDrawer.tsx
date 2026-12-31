import React, { useState } from 'react';
import {
  X,
  ArrowRight,
  ShieldCheck,
  Check,
  Ban,
  Sparkles,
  Loader2,
  AlertCircle,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import { AiActionLogItem, AppLanguage } from '../types/mylife';

export interface AiCompactContext {
  todayIso: string;
  currency: string;
  openTasksCount: number;
  completedTasksToday: number;
  studyMinutesToday: number;
  mealsToday: number;
  waterMlToday: number;
  prayersCheckedToday: number;
  monthIncome: number;
  monthExpense: number;
  recentSleepMinutes: number | null;
  upcomingTaskTitles: string[];
}

export interface AiActionProposal {
  intent: string;
  reply: string;
  proposedAction: string;
  approvalPolicy: AiActionLogItem['approvalPolicy'];
  payload: Record<string, string | number | boolean | null>;
}

export interface AiWorkbenchProps {
  t: Translations;
  language: AppLanguage;
  requireApproval: boolean;
  actionLog: AiActionLogItem[];
  context: AiCompactContext;
  onExecuteAction: (proposal: AiActionProposal) => string;
  onAppendLog: (entry: Omit<AiActionLogItem, 'id' | 'timestamp'>) => void;
}

interface PendingState extends AiActionProposal {
  prompt: string;
}

export const AiActionWorkbench: React.FC<AiWorkbenchProps> = ({
  t,
  language,
  requireApproval,
  actionLog,
  context,
  onExecuteAction,
  onAppendLog,
}) => {
  const [input, setInput] = useState('');
  const [pending, setPending] = useState<PendingState | null>(null);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [lastOutcome, setLastOutcome] = useState<string | null>(null);

  const handlePropose = async (raw?: string) => {
    const text = (raw ?? input).trim();
    if (!text || loading) return;
    setLoading(true);
    setErrorMsg(null);
    setLastOutcome(null);
    setPending(null);

    try {
      const response = await fetch('/api/ai/assist', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          prompt: text,
          language,
          context,
        }),
      });
      const json = (await response.json().catch(() => ({}))) as {
        ok?: boolean;
        error?: string;
        proposal?: AiActionProposal;
      };

      if (!response.ok || !json.proposal) {
        setErrorMsg(
          json.error || 'Could not reach the AI assistant right now. Please try again.'
        );
        return;
      }

      if (!raw) setInput('');
      setPending({
        prompt: text,
        ...json.proposal,
      });
    } catch {
      setErrorMsg(
        'Network error while contacting the AI assistant server. Ensure the app server is running.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleApprove = () => {
    if (!pending) return;

    if (pending.intent === 'data.deleteRecords') {
      setLastOutcome(
        'For safety, deletions cannot be executed by AI. Open the relevant module to delete with explicit confirmation.'
      );
      onAppendLog({
        prompt: pending.prompt,
        intent: pending.intent,
        proposedAction: 'Blocked deletion request — redirected to module confirmation',
        approvalPolicy: 'strong_confirm',
        status: 'cancelled',
      });
      setPending(null);
      return;
    }

    const resultMessage = onExecuteAction(pending);
    setLastOutcome(resultMessage);
    onAppendLog({
      prompt: pending.prompt,
      intent: pending.intent,
      proposedAction: resultMessage,
      approvalPolicy: pending.approvalPolicy,
      status: 'approved_preview',
    });
    setPending(null);
  };

  const handleCancel = () => {
    if (!pending) return;
    onAppendLog({
      prompt: pending.prompt,
      intent: pending.intent,
      proposedAction: pending.proposedAction,
      approvalPolicy: pending.approvalPolicy,
      status: 'cancelled',
    });
    setPending(null);
    setLastOutcome('Proposal cancelled — no local data was changed.');
  };

  const isAnswerOnly = pending?.intent === 'assistant.answer';
  const isDeleteBlocked = pending?.intent === 'data.deleteRecords';

  return (
    <div className="space-y-5">
      {/* Architecture & privacy note */}
      <div className="rounded-2xl bg-[var(--bg-accent-soft)] border border-[var(--border-hairline)] p-4 sm:p-5 space-y-2.5">
        <div className="flex items-center gap-2 text-xs font-medium text-[var(--accent-primary)]">
          <ShieldCheck className="w-4 h-4 shrink-0" />
          <span>Phase 7 · Global AI · Approval-Gated Actions</span>
        </div>
        <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
          {t.aiDrawer.policyNote} Only compact daily counts and your prompt are sent to the server;
          private journal bodies and student notes are never attached automatically.
        </p>
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-[11px] font-mono text-[var(--text-secondary)] pt-1">
          <span>Prompt</span>
          <ArrowRight className="w-3 h-3 opacity-60 rtl:rotate-180" />
          <span>Intent</span>
          <ArrowRight className="w-3 h-3 opacity-60 rtl:rotate-180" />
          <span>Proposal</span>
          <ArrowRight className="w-3 h-3 opacity-60 rtl:rotate-180" />
          <span>{requireApproval ? 'Approval' : 'Policy'}</span>
          <ArrowRight className="w-3 h-3 opacity-60 rtl:rotate-180" />
          <span>Live Store</span>
        </div>
      </div>

      {/* Prompt input */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          void handlePropose();
        }}
        className="flex flex-col sm:flex-row gap-2.5"
      >
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          disabled={loading}
          placeholder={t.aiDrawer.inputPlaceholder}
          className="flex-1 min-h-[44px] px-3.5 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-[var(--accent-primary)] disabled:opacity-60"
        />
        <button
          type="submit"
          disabled={loading || !input.trim()}
          className="min-h-[44px] px-5 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium inline-flex items-center justify-center gap-2 hover:opacity-92 transition-opacity whitespace-nowrap shrink-0 disabled:opacity-55"
        >
          {loading ? (
            <Loader2 className="w-4 h-4 animate-spin" />
          ) : (
            <Sparkles className="w-4 h-4" />
          )}
          <span>{loading ? 'Thinking…' : t.aiDrawer.proposeButton}</span>
        </button>
      </form>

      {/* Sample command triggers */}
      <div className="flex flex-wrap gap-2">
        {t.aiDrawer.samplePrompts.map((sample) => (
          <button
            key={sample}
            type="button"
            disabled={loading}
            onClick={() => void handlePropose(sample)}
            className="min-h-[34px] px-3 rounded-lg bg-[var(--bg-subtle)] hover:bg-[var(--bg-accent-soft)] text-xs text-[var(--text-secondary)] hover:text-[var(--accent-primary)] transition-colors text-start disabled:opacity-55"
          >
            {sample}
          </button>
        ))}
      </div>

      {/* Explicit error feedback (never masked) */}
      {errorMsg && (
        <div
          role="alert"
          className="rounded-2xl border border-amber-500/40 bg-amber-50/70 dark:bg-amber-950/30 p-4 flex items-start gap-3 text-xs text-[var(--text-primary)]"
        >
          <AlertCircle className="w-4 h-4 text-amber-600 dark:text-amber-400 shrink-0 mt-0.5" />
          <p className="leading-relaxed">{errorMsg}</p>
        </div>
      )}

      {/* Result feedback after approve/cancel */}
      {lastOutcome && !pending && (
        <div className="rounded-2xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] px-4 py-3 text-xs text-[var(--text-primary)]">
          {lastOutcome}
        </div>
      )}

      {/* Active proposal card */}
      {pending && (
        <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--accent-primary)] p-5 space-y-3">
          <div className="flex items-center justify-between gap-2 text-xs text-[var(--text-muted)]">
            <span className="font-mono text-[var(--accent-primary)]">{pending.intent}</span>
            <span>
              {isDeleteBlocked
                ? 'Strong confirmation · Blocked'
                : pending.approvalPolicy === 'confirm'
                ? 'Confirmation required'
                : isAnswerOnly
                ? 'Read-only answer'
                : 'Low-risk action'}
            </span>
          </div>
          <p className="text-sm text-[var(--text-primary)] leading-relaxed">{pending.reply}</p>
          {!isAnswerOnly && (
            <p className="text-xs text-[var(--text-secondary)] pt-2 border-t border-[var(--border-hairline)] leading-relaxed">
              {pending.proposedAction}
            </p>
          )}
          <div className="flex flex-wrap items-center gap-2.5 pt-1">
            {isAnswerOnly ? (
              <button
                type="button"
                onClick={() => {
                  onAppendLog({
                    prompt: pending.prompt,
                    intent: pending.intent,
                    proposedAction: pending.reply.slice(0, 140),
                    approvalPolicy: 'low_risk',
                    status: 'approved_preview',
                  });
                  setPending(null);
                }}
                className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
              >
                <Check className="w-4 h-4" />
                <span>Dismiss</span>
              </button>
            ) : (
              <>
                <button
                  type="button"
                  onClick={handleApprove}
                  className="min-h-[40px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                >
                  <Check className="w-4 h-4" />
                  <span>{isDeleteBlocked ? 'Keep Safe & Close' : 'Approve & Apply'}</span>
                </button>
                <button
                  type="button"
                  onClick={handleCancel}
                  className="min-h-[40px] px-4 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] text-xs font-medium inline-flex items-center gap-1.5 hover:bg-[var(--bg-subtle)]"
                >
                  <Ban className="w-3.5 h-3.5" />
                  <span>{t.aiDrawer.cancelButton}</span>
                </button>
              </>
            )}
          </div>
        </div>
      )}

      {/* Local action history */}
      <div className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5">
        <h3 className="text-xs font-semibold text-[var(--text-primary)] pb-2.5 border-b border-[var(--border-hairline)]">
          Action History (local log)
        </h3>
        {actionLog.length === 0 ? (
          <p className="text-xs text-[var(--text-muted)] pt-3">{t.aiDrawer.emptyHistory}</p>
        ) : (
          <ul className="divide-y divide-[var(--border-hairline)]">
            {actionLog.map((entry) => (
              <li key={entry.id} className="py-3 space-y-0.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-mono text-[var(--accent-primary)] truncate">
                    {entry.intent}
                  </span>
                  <span className="text-[11px] text-[var(--text-muted)] tabular-nums shrink-0">
                    {entry.status === 'approved_preview' ? 'Applied' : 'Cancelled'} ·{' '}
                    {entry.timestamp}
                  </span>
                </div>
                <p className="text-xs text-[var(--text-secondary)] truncate">{entry.prompt}</p>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
};

interface QuickAiDrawerProps extends AiWorkbenchProps {
  open: boolean;
  onClose: () => void;
}

export const QuickAiDrawer: React.FC<QuickAiDrawerProps> = ({
  open,
  onClose,
  ...workbenchProps
}) => {
  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end lg:items-center justify-center bg-black/45 backdrop-blur-xs p-0 lg:p-6"
      role="dialog"
      aria-modal="true"
      aria-label={workbenchProps.t.aiDrawer.title}
      onClick={onClose}
    >
      <div
        className="w-full lg:max-w-2xl max-h-[88vh] overflow-y-auto rounded-t-3xl lg:rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 sm:p-6 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="w-10 h-1 rounded-full bg-[var(--border-hairline)] mx-auto mb-4 lg:hidden" />
        <div className="flex items-start justify-between gap-4 pb-4 border-b border-[var(--border-hairline)] mb-5">
          <div>
            <h2 className="text-lg font-semibold text-[var(--text-primary)]">
              {workbenchProps.t.aiDrawer.title}
            </h2>
            <p className="text-xs text-[var(--text-muted)] mt-0.5">
              {workbenchProps.t.aiDrawer.subtitle}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-subtle)]"
            aria-label={workbenchProps.t.shells.closeLabel}
          >
            <X className="w-5 h-5" />
          </button>
        </div>
        <AiActionWorkbench {...workbenchProps} />
      </div>
    </div>
  );
};
