import 'dotenv/config';
import crypto from 'node:crypto';
import express from 'express';
import path from 'node:path';
import { existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { createServer as createViteServer } from 'vite';
import { GoogleGenAI } from '@google/genai';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const ALLOWED_INTENTS = [
  'planner.addTask',
  'planner.addReminder',
  'study.logSession',
  'study.saveNote',
  'nutrition.logMeal',
  'nutrition.logWater',
  'exercise.logSession',
  'finance.addTransaction',
  'goal.updateProgress',
  'prayer.markCheckIn',
  'journal.addEntry',
  'app.navigate',
  'data.deleteRecords',
  'assistant.answer',
] as const;

type AllowedIntent = (typeof ALLOWED_INTENTS)[number];

const ALLOWED_POLICIES = ['low_risk', 'confirm', 'strong_confirm'] as const;

interface AssistResponseShape {
  intent: AllowedIntent;
  reply: string;
  proposedAction: string;
  approvalPolicy: (typeof ALLOWED_POLICIES)[number];
  payload: Record<string, string | number | boolean | null>;
}

const SYSTEM_INSTRUCTION = `You are the Global AI Assistant for MyLife OS, a calm, privacy-focused personal life operating system.
You translate the user's natural-language message (in English, Bengali, or Arabic) into ONE structured JSON response.

Strict domain & safety rules:
1. Respond in the same language as the user's prompt (or the requested UI language if ambiguous).
2. NEVER invent Quranic verses, Hadith, or religious rulings. Never calculate a faith score.
3. NEVER provide medical or mental health diagnoses.
4. NEVER use shaming language about missed habits, tasks, prayers, or calories.
5. NEVER invent a single combined "overall life score".
6. For any request to delete/wipe/erase records, set intent to "data.deleteRecords" and approvalPolicy to "strong_confirm" (never execute deletions automatically).
7. For financial entries ("finance.addTransaction"), always set approvalPolicy to "confirm".
8. Keep replies concise, calm, practical, and honest based only on the compact context provided.

Allowed intents and payload fields:
- "planner.addTask": { title, date (YYYY-MM-DD), dueTime (HH:mm or null), category, priority ("high"|"medium"|"low"), kind ("task"|"appointment"|"event") }
- "planner.addReminder": { title, date (YYYY-MM-DD), dueTime (HH:mm), category, priority ("high"|"medium"|"low") }
- "study.logSession": { topic, durationMinutes (number), mode ("focus"|"pomodoro"|"revision") }
- "study.saveNote": { title, content }
- "nutrition.logMeal": { slot ("breakfast"|"lunch"|"dinner"|"snack"), description }
- "nutrition.logWater": { amountMl (number) }
- "exercise.logSession": { type ("walking"|"running"|"gym"|"home_workout"|"stretching"|"cycling"|"sports"|"custom"), durationMinutes (number), intensity ("light"|"moderate"|"vigorous") }
- "finance.addTransaction": { kind ("income"|"expense"), category, description, amount (number) }
- "goal.updateProgress": { title, progressPct (number 0-100) }
- "prayer.markCheckIn": { prayerKey ("fajr"|"dhuhr"|"asr"|"maghrib"|"isha") }
- "journal.addEntry": { kind ("daily"|"gratitude"|"weekly"|"monthly"|"note"), title, body }
- "app.navigate": { route ("home"|"planner"|"study"|"life"|"analytics"|"settings") }
- "data.deleteRecords": { target (string) }
- "assistant.answer": {} (for Q&A, summaries, or advice)`;

const RESPONSE_SCHEMA = {
  type: 'object',
  properties: {
    intent: {
      type: 'string',
      enum: [...ALLOWED_INTENTS],
    },
    reply: {
      type: 'string',
      description: 'Brief, calm answer or explanation of the proposed action.',
    },
    proposedAction: {
      type: 'string',
      description: 'Human-readable summary of the exact action to execute after approval.',
    },
    approvalPolicy: {
      type: 'string',
      enum: [...ALLOWED_POLICIES],
    },
    payloadJson: {
      type: 'string',
      description: 'JSON object string containing the structured parameters for the selected intent.',
    },
  },
  required: ['intent', 'reply', 'proposedAction', 'approvalPolicy', 'payloadJson'],
};

function sanitizeContext(raw: unknown): string {
  if (!raw || typeof raw !== 'object') return 'No context supplied.';
  const obj = raw as Record<string, unknown>;
  const safeSlice = {
    todayIso: typeof obj.todayIso === 'string' ? obj.todayIso.slice(0, 16) : '',
    currency: typeof obj.currency === 'string' ? obj.currency.slice(0, 8) : 'BDT',
    openTasksCount: typeof obj.openTasksCount === 'number' ? obj.openTasksCount : 0,
    completedTasksToday: typeof obj.completedTasksToday === 'number' ? obj.completedTasksToday : 0,
    studyMinutesToday: typeof obj.studyMinutesToday === 'number' ? obj.studyMinutesToday : 0,
    mealsToday: typeof obj.mealsToday === 'number' ? obj.mealsToday : 0,
    waterMlToday: typeof obj.waterMlToday === 'number' ? obj.waterMlToday : 0,
    prayersCheckedToday: typeof obj.prayersCheckedToday === 'number' ? obj.prayersCheckedToday : 0,
    monthIncome: typeof obj.monthIncome === 'number' ? obj.monthIncome : 0,
    monthExpense: typeof obj.monthExpense === 'number' ? obj.monthExpense : 0,
    recentSleepMinutes: typeof obj.recentSleepMinutes === 'number' ? obj.recentSleepMinutes : null,
    upcomingTaskTitles: Array.isArray(obj.upcomingTaskTitles)
      ? obj.upcomingTaskTitles.filter((t): t is string => typeof t === 'string').slice(0, 6)
      : [],
  };
  return JSON.stringify(safeSlice);
}

function getGeminiClient(): GoogleGenAI | null {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey || apiKey === 'MY_GEMINI_API_KEY') return null;
  return new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { 'User-Agent': 'aistudio-build' } },
  });
}

function parseAiOutput(rawText: string): AssistResponseShape {
  const parsed = JSON.parse(rawText) as Record<string, unknown>;
  const intentRaw = typeof parsed.intent === 'string' ? parsed.intent : 'assistant.answer';
  const intent: AllowedIntent = (ALLOWED_INTENTS as readonly string[]).includes(intentRaw)
    ? (intentRaw as AllowedIntent)
    : 'assistant.answer';

  const policyRaw = typeof parsed.approvalPolicy === 'string' ? parsed.approvalPolicy : 'confirm';
  let approvalPolicy: (typeof ALLOWED_POLICIES)[number] = (
    ALLOWED_POLICIES as readonly string[]
  ).includes(policyRaw)
    ? (policyRaw as (typeof ALLOWED_POLICIES)[number])
    : 'confirm';

  // Enforce server-side policy invariants regardless of model output
  if (intent === 'data.deleteRecords') {
    approvalPolicy = 'strong_confirm';
  } else if (
    (intent === 'finance.addTransaction' ||
      intent === 'journal.addEntry' ||
      intent === 'prayer.markCheckIn') &&
    approvalPolicy === 'low_risk'
  ) {
    approvalPolicy = 'confirm';
  }

  let payload: Record<string, string | number | boolean | null> = {};
  if (typeof parsed.payloadJson === 'string' && parsed.payloadJson.trim()) {
    try {
      const candidate = JSON.parse(parsed.payloadJson);
      if (candidate && typeof candidate === 'object' && !Array.isArray(candidate)) {
        for (const [k, v] of Object.entries(candidate)) {
          if (
            typeof v === 'string' ||
            typeof v === 'number' ||
            typeof v === 'boolean' ||
            v === null
          ) {
            payload[k] = typeof v === 'string' ? v.slice(0, 500) : v;
          }
        }
      }
    } catch {
      payload = {};
    }
  }

  return {
    intent,
    reply: typeof parsed.reply === 'string' ? parsed.reply.slice(0, 1200) : 'Proposal ready.',
    proposedAction:
      typeof parsed.proposedAction === 'string'
        ? parsed.proposedAction.slice(0, 400)
        : 'Review before applying.',
    approvalPolicy,
    payload,
  };
}

class UpstreamTimeoutError extends Error {
  constructor(message = 'Upstream AI request timed out.') {
    super(message);
    this.name = 'UpstreamTimeoutError';
  }
}

async function withTimeout<T>(promise: Promise<T>, timeoutMs: number): Promise<T> {
  let timer: ReturnType<typeof setTimeout> | undefined;
  try {
    return await Promise.race([
      promise,
      new Promise<never>((_, reject) => {
        timer = setTimeout(() => reject(new UpstreamTimeoutError()), timeoutMs);
      }),
    ]);
  } finally {
    if (timer !== undefined) clearTimeout(timer);
  }
}

function mapUpstreamError(err: unknown): { status: number; message: string } {
  if (err instanceof UpstreamTimeoutError) {
    return {
      status: 504,
      message: 'AI service timed out. Please try again or continue in offline mode.',
    };
  }
  const raw = err instanceof Error ? err.message : String(err);
  const lower = raw.toLowerCase();
  if (lower.includes('timed out') || lower.includes('timeout')) {
    return {
      status: 504,
      message: 'AI service timed out. Please try again or continue in offline mode.',
    };
  }
  if (lower.includes('429') || lower.includes('resource_exhausted') || lower.includes('quota')) {
    return {
      status: 429,
      message:
        'AI rate limit reached. Please wait briefly or verify billing/quota in Settings > Secrets.',
    };
  }
  if (lower.includes('403') || lower.includes('api_key_invalid') || lower.includes('permission_denied')) {
    return {
      status: 403,
      message:
        'The configured Gemini API key could not be authorized. Please check Settings > Secrets.',
    };
  }
  if (lower.includes('404') || lower.includes('not_found')) {
    return {
      status: 502,
      message: 'The AI model endpoint returned not found. Please try again shortly.',
    };
  }
  return {
    status: 502,
    message: 'Unable to reach the AI assistant service right now. Please try again.',
  };
}

function sanitizeHistory(raw: unknown): string {
  if (!Array.isArray(raw)) return '';
  const turns = raw
    .slice(-4)
    .map((item) => {
      if (!item || typeof item !== 'object') return null;
      const obj = item as Record<string, unknown>;
      const role = obj.role === 'assistant' ? 'assistant' : 'user';
      const text = typeof obj.text === 'string' ? obj.text.trim().slice(0, 260) : '';
      return text ? `${role}: ${text}` : null;
    })
    .filter((v): v is string => Boolean(v));
  return turns.length > 0 ? `\nRecent conversation context:\n${turns.join('\n')}` : '';
}

function isAuthorized(req: express.Request): boolean {
  const configuredToken = process.env.AI_BACKEND_TOKEN?.trim();
  if (!configuredToken) return true;
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) return false;
  const provided = authHeader.slice('Bearer '.length).trim();
  const expectedBuf = Buffer.from(configuredToken, 'utf8');
  const providedBuf = Buffer.from(provided, 'utf8');
  if (expectedBuf.length !== providedBuf.length) return false;
  return crypto.timingSafeEqual(expectedBuf, providedBuf);
}

const rateBuckets = new Map<string, { count: number; resetAtMs: number }>();
function checkRateLimit(clientKey: string, limit = 30, windowMs = 60_000): boolean {
  const now = Date.now();
  const current = rateBuckets.get(clientKey);
  if (!current || current.resetAtMs <= now) {
    rateBuckets.set(clientKey, { count: 1, resetAtMs: now + windowMs });
    if (rateBuckets.size > 500) {
      for (const [k, v] of rateBuckets) {
        if (v.resetAtMs <= now) rateBuckets.delete(k);
      }
    }
    return true;
  }
  if (current.count >= limit) return false;
  current.count += 1;
  return true;
}

async function startServer() {
  const app = express();
  app.set('trust proxy', 1);
  const port = Number(process.env.PORT || 3000);

  app.disable('x-powered-by');
  app.use(express.json({ limit: '64kb' }));

  app.get('/api/health', (_req, res) => {
    res.json({
      ok: true,
      aiConfigured: Boolean(getGeminiClient()),
      authRequired: Boolean(process.env.AI_BACKEND_TOKEN?.trim()),
      model: 'gemini-helium',
    });
  });

  app.post('/api/ai/assist', async (req, res) => {
    try {
      if (!isAuthorized(req)) {
        res.status(401).json({ error: 'Unauthorized request.' });
        return;
      }
      const clientKey = req.ip || 'unknown';
      if (!checkRateLimit(clientKey)) {
        res.status(429).json({ error: 'Too many AI requests. Please wait a minute and try again.' });
        return;
      }

      const body = req.body as Record<string, unknown> | undefined;
      const prompt = typeof body?.prompt === 'string' ? body.prompt.trim() : '';
      const language =
        body?.language === 'bn' || body?.language === 'ar' || body?.language === 'en'
          ? body.language
          : 'en';

      if (!prompt) {
        res.status(400).json({ error: 'Please enter a prompt or question.' });
        return;
      }
      if (prompt.length > 1000) {
        res.status(400).json({ error: 'Prompt must be 1,000 characters or fewer.' });
        return;
      }

      const ai = getGeminiClient();
      if (!ai) {
        res.status(503).json({
          error:
            'Gemini API key is not configured yet. Add GEMINI_API_KEY in Settings > Secrets to enable live AI proposals.',
        });
        return;
      }

      const contextJson = sanitizeContext(body?.context);
      const historyBlock = sanitizeHistory(body?.history);
      const userInput = `UI Language: ${language}\nCompact local life summary (read-only counts): ${contextJson}${historyBlock}\n\nUser request: ${prompt}`;

      let interaction;
      let lastErr: unknown;
      for (let attempt = 0; attempt < 2; attempt++) {
        try {
          interaction = await withTimeout(
            ai.interactions.create({
              model: 'gemini-helium',
              input: userInput,
              system_instruction: SYSTEM_INSTRUCTION,
              store: false,
              response_format: {
                type: 'text',
                mime_type: 'application/json',
                schema: RESPONSE_SCHEMA,
              },
            }),
            20_000,
          );
          lastErr = undefined;
          break;
        } catch (err) {
          lastErr = err;
          if (err instanceof UpstreamTimeoutError) {
            break;
          }
          if (attempt === 0) {
            await new Promise((r) => setTimeout(r, 450));
          }
        }
      }

      if (lastErr || !interaction) {
        const mapped = mapUpstreamError(lastErr);
        res.status(mapped.status).json({ error: mapped.message });
        return;
      }

      const outputText = interaction.output_text?.trim();
      if (!outputText) {
        res.status(502).json({ error: 'AI returned an empty response. Please try again.' });
        return;
      }

      const proposal = parseAiOutput(outputText);
      res.json({ ok: true, proposal });
    } catch (err) {
      console.error('[api/ai/assist] Error:', err instanceof Error ? err.message : err);
      const mapped = mapUpstreamError(err);
      res.status(mapped.status).json({ error: mapped.message });
    }
  });

  const distDir = path.resolve(__dirname, 'dist');
  const isProd = process.env.NODE_ENV === 'production' && existsSync(distDir);

  if (isProd) {
    app.use(express.static(distDir));
    app.get(/^(?!\/api\/).*/, (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  } else {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`MyLife OS server listening on http://localhost:${port}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
