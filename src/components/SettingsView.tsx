import React, { useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Download,
  Eye,
  EyeOff,
  FolderCode,
  Lock,
  RotateCcw,
  Shield,
  Trash2,
  Upload,
} from 'lucide-react';
import { Translations } from '../data/i18n';
import { ROADMAP_PHASES } from '../data/sampleData';
import {
  AppLanguage,
  AppThemeMode,
  DashboardSectionConfig,
  DashboardSectionKey,
  UserPreferences,
} from '../types/mylife';
import {
  clearLocalPin,
  hasConfiguredPin,
  isValidPinFormat,
  saveLocalPin,
  verifyLocalPin,
} from '../utils/appLock';

interface SettingsViewProps {
  t: Translations;
  preferences: UserPreferences;
  onUpdatePreferences: (patch: Partial<UserPreferences>) => void;
  sections: DashboardSectionConfig[];
  onToggleSection: (key: DashboardSectionKey) => void;
  onMoveSection: (key: DashboardSectionKey, direction: 'up' | 'down') => void;
  onResetLayout: () => void;
  onClearAiLog: () => void;
  aiActionCount: number;
  storageKeyCount: number;
  onExportBackup: () => Record<string, unknown>;
  onImportBackup: (rawJson: string) => { ok: boolean; message: string; restoredKeys: number };
  onResetAllData: () => void;
  onLockNow: () => void;
}

const ANDROID_FILES = [
  'android/settings.gradle.kts',
  'android/build.gradle.kts',
  'android/gradle/libs.versions.toml',
  'android/app/build.gradle.kts',
  'android/app/src/main/AndroidManifest.xml',
  'android/app/src/main/java/com/mylifeos/app/MyLifeApplication.kt',
  'android/app/src/main/java/com/mylifeos/app/MainActivity.kt',
  'android/app/src/main/java/com/mylifeos/app/ui/theme/Color.kt',
  'android/app/src/main/java/com/mylifeos/app/ui/theme/Theme.kt',
  'android/app/src/main/java/com/mylifeos/app/data/local/MyLifeDatabase.kt (v5)',
  'android/app/src/main/java/com/mylifeos/app/data/local/EntitiesAndDaos.kt',
  'android/app/src/main/java/com/mylifeos/app/data/local/PlannerEntitiesAndDaos.kt',
  'android/app/src/main/java/com/mylifeos/app/data/local/HealthEntitiesAndDaos.kt',
  'android/app/src/main/java/com/mylifeos/app/data/local/StudyEntitiesAndDaos.kt',
  'android/app/src/main/java/com/mylifeos/app/data/local/LifeModulesEntitiesAndDaos.kt',
  'android/app/src/main/java/com/mylifeos/app/data/preferences/UserPreferencesRepository.kt',
  'android/app/src/main/java/com/mylifeos/app/planner/PlannerAlarmScheduler.kt',
  'android/app/src/main/java/com/mylifeos/app/planner/BootReceiver.kt',
  'android/app/src/main/java/com/mylifeos/app/analytics/AnalyticsAggregationEngine.kt',
  'android/app/src/main/java/com/mylifeos/app/ai/AiAssistantService.kt',
  'android/app/src/main/java/com/mylifeos/app/security/AppLockManager.kt',
  'android/app/src/main/res/values/strings.xml (EN)',
  'android/app/src/main/res/values-bn/strings.xml (BN)',
  'android/app/src/main/res/values-ar/strings.xml (AR RTL)',
  'android/app/src/test/java/com/mylifeos/app/PreferencesTest.kt',
  'android/app/src/test/java/com/mylifeos/app/AnalyticsAggregationTest.kt',
  'android/DEVELOPMENT_LOG.md',
];

const ANDROID_PERMISSIONS_SUMMARY = [
  { name: 'POST_NOTIFICATIONS', purpose: 'Task, routine, and optional prayer reminders (requested only when reminders are enabled).' },
  { name: 'SCHEDULE_EXACT_ALARM', purpose: 'Optional exact user-facing alarms in Planner (degrades gracefully to standard WorkManager reminders).' },
  { name: 'RECEIVE_BOOT_COMPLETED', purpose: 'Restores scheduled reminders automatically after device restart.' },
  { name: 'USE_BIOMETRIC', purpose: 'Optional device biometric/PIN unlock for MyLife OS via Android BiometricPrompt.' },
  { name: 'Storage Access Framework', purpose: 'User-picked local JSON backups and optional meal photos with zero broad storage access.' },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  t,
  preferences,
  onUpdatePreferences,
  sections,
  onToggleSection,
  onMoveSection,
  onResetLayout,
  onClearAiLog,
  aiActionCount,
  storageKeyCount,
  onExportBackup,
  onImportBackup,
  onResetAllData,
  onLockNow,
}) => {
  const [subTab, setSubTab] = useState<'prefs' | 'security' | 'architecture'>('prefs');
  const [pinConfigured, setPinConfigured] = useState<boolean>(() => hasConfiguredPin());
  const [newPin, setNewPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [currentPin, setCurrentPin] = useState('');
  const [pinMessage, setPinMessage] = useState<string | null>(null);
  const [backupMessage, setBackupMessage] = useState<{ ok: boolean; text: string } | null>(null);
  const [resetConfirmOpen, setResetConfirmOpen] = useState(false);
  const [resetText, setResetText] = useState('');
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const handleSetPin = async (e: React.FormEvent) => {
    e.preventDefault();
    setPinMessage(null);
    if (!isValidPinFormat(newPin)) {
      setPinMessage('PIN must be 4 to 8 digits.');
      return;
    }
    if (newPin !== confirmPin) {
      setPinMessage('PIN confirmation does not match.');
      return;
    }
    await saveLocalPin(newPin);
    setPinConfigured(true);
    setNewPin('');
    setConfirmPin('');
    onUpdatePreferences({ appLockPreview: true });
    setPinMessage('Local PIN enabled (stored only as a salted SHA-256 hash).');
  };

  const handleRemovePin = async (e: React.FormEvent) => {
    e.preventDefault();
    setPinMessage(null);
    const valid = await verifyLocalPin(currentPin);
    if (!valid) {
      setPinMessage('Current PIN is incorrect.');
      setCurrentPin('');
      return;
    }
    clearLocalPin();
    setPinConfigured(false);
    setCurrentPin('');
    onUpdatePreferences({ appLockPreview: false });
    setPinMessage('App Lock PIN removed.');
  };

  const handleDownloadBackup = () => {
    const payload = onExportBackup();
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `mylife-os-backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
    setBackupMessage({ ok: true, text: `Exported ${storageKeyCount} local record groups to JSON.` });
  };

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const result = onImportBackup(text);
      setBackupMessage({ ok: result.ok, text: result.message });
      if (result.ok) {
        window.setTimeout(() => window.location.reload(), 650);
      }
    } catch {
      setBackupMessage({ ok: false, text: 'Could not read the selected file.' });
    } finally {
      if (fileInputRef.current) fileInputRef.current.value = '';
    }
  };

  const handleConfirmReset = () => {
    if (resetText.trim() !== 'RESET') return;
    onResetAllData();
    window.location.reload();
  };

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 pb-5 border-b border-[var(--border-hairline)]">
        <div>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[var(--text-primary)]">
            {t.settings.title}
          </h1>
          <p className="text-sm text-[var(--text-secondary)] mt-1.5">{t.settings.subtitle}</p>
        </div>

        <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-[var(--bg-subtle)] self-start">
          <button
            type="button"
            onClick={() => setSubTab('prefs')}
            className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
              subTab === 'prefs'
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            {t.settings.preferencesTab}
          </button>
          <button
            type="button"
            onClick={() => setSubTab('security')}
            className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
              subTab === 'security'
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            Security &amp; Backup
          </button>
          <button
            type="button"
            onClick={() => setSubTab('architecture')}
            className={`min-h-[36px] px-3.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
              subTab === 'architecture'
                ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                : 'text-[var(--text-secondary)]'
            }`}
          >
            {t.settings.projectTab}
          </button>
        </div>
      </div>

      {subTab === 'prefs' ? (
        <div className="space-y-5">
          {/* Appearance & Language */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.settings.appearance}
              </h2>
              <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[var(--bg-subtle)]">
                {([
                  { id: 'light', label: t.settings.themeLight },
                  { id: 'dark', label: t.settings.themeDark },
                  { id: 'system', label: t.settings.themeSystem },
                ] as Array<{ id: AppThemeMode; label: string }>).map((mode) => (
                  <button
                    key={mode.id}
                    type="button"
                    onClick={() => onUpdatePreferences({ themeMode: mode.id })}
                    className={`min-h-[38px] rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                      preferences.themeMode === mode.id
                        ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    {mode.label}
                  </button>
                ))}
              </div>
              <p className="text-xs text-[var(--text-muted)]">Calm Sage &amp; Teal (#155F52 / #258E80)</p>
            </section>

            <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.settings.language}
              </h2>
              <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl bg-[var(--bg-subtle)]">
                {([
                  { id: 'en', label: 'English' },
                  { id: 'bn', label: 'বাংলা' },
                  { id: 'ar', label: 'العربية' },
                ] as Array<{ id: AppLanguage; label: string }>).map((lang) => (
                  <button
                    key={lang.id}
                    type="button"
                    onClick={() => onUpdatePreferences({ language: lang.id })}
                    className={`min-h-[38px] rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                      preferences.language === lang.id
                        ? 'bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-xs'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    {lang.label}
                  </button>
                ))}
              </div>
              <p className="text-xs text-[var(--text-muted)]">
                Arabic switches layout direction to RTL automatically.
              </p>
            </section>
          </div>

          {/* Regional */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              {t.settings.regional}
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <label className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                <span>{t.settings.currency}</span>
                <select
                  value={preferences.currency}
                  onChange={(e) =>
                    onUpdatePreferences({
                      currency: e.target.value as UserPreferences['currency'],
                    })
                  }
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                >
                  <option value="BDT">BDT (৳)</option>
                  <option value="USD">USD ($)</option>
                  <option value="EUR">EUR (€)</option>
                  <option value="SAR">SAR (ر.س)</option>
                </select>
              </label>

              <label className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                <span>{t.settings.weekStart}</span>
                <select
                  value={preferences.weekStart}
                  onChange={(e) =>
                    onUpdatePreferences({
                      weekStart: e.target.value as UserPreferences['weekStart'],
                    })
                  }
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                >
                  <option value="Saturday">Saturday</option>
                  <option value="Sunday">Sunday</option>
                  <option value="Monday">Monday</option>
                </select>
              </label>

              <label className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                <span>{t.settings.timeFormat}</span>
                <select
                  value={preferences.timeFormat}
                  onChange={(e) =>
                    onUpdatePreferences({
                      timeFormat: e.target.value as UserPreferences['timeFormat'],
                    })
                  }
                  className="w-full min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm text-[var(--text-primary)]"
                >
                  <option value="12h">12-hour</option>
                  <option value="24h">24-hour</option>
                </select>
              </label>
            </div>
          </section>

          {/* Dashboard Customization */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <div className="flex items-center justify-between gap-2 pb-2 border-b border-[var(--border-hairline)]">
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.settings.dashboardLayout}
              </h2>
              <button
                type="button"
                onClick={onResetLayout}
                className="min-h-[34px] px-3 rounded-lg bg-[var(--bg-subtle)] text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)] inline-flex items-center gap-1.5"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>{t.settings.resetLayout}</span>
              </button>
            </div>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {sections.map((section, idx) => (
                <li
                  key={section.key}
                  className="py-2.5 flex items-center justify-between gap-3"
                >
                  <span
                    className={`text-sm ${
                      section.visible ? 'text-[var(--text-primary)]' : 'text-[var(--text-muted)] line-through'
                    }`}
                  >
                    {t.sections[section.key]}
                  </span>
                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      disabled={idx === 0}
                      onClick={() => onMoveSection(section.key, 'up')}
                      className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg border border-[var(--border-hairline)] text-[var(--text-secondary)] disabled:opacity-35 hover:bg-[var(--bg-subtle)]"
                      aria-label={t.settings.moveUp}
                    >
                      <ArrowUp className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      disabled={idx === sections.length - 1}
                      onClick={() => onMoveSection(section.key, 'down')}
                      className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg border border-[var(--border-hairline)] text-[var(--text-secondary)] disabled:opacity-35 hover:bg-[var(--bg-subtle)]"
                      aria-label={t.settings.moveDown}
                    >
                      <ArrowDown className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleSection(section.key)}
                      className={`min-h-[36px] px-2.5 rounded-lg border text-xs font-medium inline-flex items-center gap-1.5 transition-colors ${
                        section.visible
                          ? 'border-[var(--accent-primary)] bg-[var(--bg-accent-soft)] text-[var(--accent-primary)]'
                          : 'border-[var(--border-hairline)] text-[var(--text-muted)]'
                      }`}
                    >
                      {section.visible ? (
                        <Eye className="w-3.5 h-3.5" />
                      ) : (
                        <EyeOff className="w-3.5 h-3.5" />
                      )}
                      <span className="hidden sm:inline">
                        {section.visible ? t.settings.visible : t.settings.hidden}
                      </span>
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          </section>

          {/* AI & Privacy Policy */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              {t.settings.aiPrivacy}
            </h2>
            <label className="flex items-start justify-between gap-4 cursor-pointer">
              <div>
                <div className="text-sm text-[var(--text-primary)]">{t.settings.requireApproval}</div>
                <div className="text-xs text-[var(--text-muted)] mt-0.5">
                  {t.settings.requireApprovalHint}
                </div>
              </div>
              <input
                type="checkbox"
                checked={preferences.aiRequireApproval}
                onChange={(e) => onUpdatePreferences({ aiRequireApproval: e.target.checked })}
                className="mt-1 w-5 h-5 accent-[var(--accent-primary)] shrink-0"
              />
            </label>
            <label className="flex items-start justify-between gap-4 cursor-pointer border-t border-[var(--border-hairline)] pt-4">
              <div>
                <div className="text-sm text-[var(--text-primary)]">{t.settings.appLock}</div>
                <div className="text-xs text-[var(--text-muted)] mt-0.5">
                  {t.settings.appLockHint}
                </div>
              </div>
              <input
                type="checkbox"
                checked={preferences.appLockPreview}
                onChange={(e) => onUpdatePreferences({ appLockPreview: e.target.checked })}
                className="mt-1 w-5 h-5 accent-[var(--accent-primary)] shrink-0"
              />
            </label>
          </section>
        </div>
      ) : subTab === 'security' ? (
        <div className="space-y-5">
          {/* App Lock */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="space-y-1">
                <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                  <Lock className="w-4 h-4 text-[var(--accent-primary)]" />
                  Optional App Lock
                </h2>
                <p className="text-xs text-[var(--text-secondary)] max-w-xl leading-relaxed">
                  Protect this browser preview with a local 4–8 digit PIN stored only as a salted
                  SHA-256 hash. On Android, MyLife OS delegates authentication to native
                  BiometricPrompt &amp; device credentials.
                </p>
              </div>
              {pinConfigured && (
                <button
                  type="button"
                  onClick={onLockNow}
                  className="min-h-[38px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-1.5"
                >
                  <Lock className="w-3.5 h-3.5" />
                  <span>Lock now</span>
                </button>
              )}
            </div>

            {!pinConfigured ? (
              <form onSubmit={(e) => void handleSetPin(e)} className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
                <input
                  type="password"
                  inputMode="numeric"
                  maxLength={8}
                  value={newPin}
                  onChange={(e) => setNewPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="New PIN (4–8 digits)"
                  className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm font-mono text-[var(--text-primary)]"
                />
                <input
                  type="password"
                  inputMode="numeric"
                  maxLength={8}
                  value={confirmPin}
                  onChange={(e) => setConfirmPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="Confirm PIN"
                  className="min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm font-mono text-[var(--text-primary)]"
                />
                <button
                  type="submit"
                  className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium"
                >
                  Enable PIN Lock
                </button>
              </form>
            ) : (
              <form onSubmit={(e) => void handleRemovePin(e)} className="flex flex-col sm:flex-row gap-3 pt-1">
                <input
                  type="password"
                  inputMode="numeric"
                  maxLength={8}
                  value={currentPin}
                  onChange={(e) => setCurrentPin(e.target.value.replace(/\D/g, ''))}
                  placeholder="Enter current PIN to disable"
                  className="flex-1 min-h-[42px] px-3 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-sm font-mono text-[var(--text-primary)]"
                />
                <button
                  type="submit"
                  className="min-h-[42px] px-4 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                >
                  Disable PIN Lock
                </button>
              </form>
            )}
            {pinMessage && <p className="text-xs text-[var(--accent-primary)]">{pinMessage}</p>}
          </section>

          {/* Local Backup & Restore */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <div className="space-y-1">
              <h2 className="text-sm font-semibold text-[var(--text-primary)] inline-flex items-center gap-2">
                <Shield className="w-4 h-4 text-[var(--accent-primary)]" />
                Local Backup &amp; Restore ({storageKeyCount} record groups)
              </h2>
              <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
                Export all Planner, Health, Study, Life Modules, Preferences, and AI log data to a
                local JSON file. Imports are validated strictly against known MyLife OS record keys
                before writing. Nothing is uploaded to any server.
              </p>
            </div>
            <div className="flex flex-wrap gap-3">
              <button
                type="button"
                onClick={handleDownloadBackup}
                className="min-h-[42px] px-4 rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-xs font-medium inline-flex items-center gap-2"
              >
                <Download className="w-4 h-4" />
                <span>Export Backup (.json)</span>
              </button>
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="min-h-[42px] px-4 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-xs font-medium text-[var(--text-primary)] inline-flex items-center gap-2 hover:border-[var(--accent-primary)]"
              >
                <Upload className="w-4 h-4" />
                <span>Restore Backup (.json)</span>
              </button>
              <input
                ref={fileInputRef}
                type="file"
                accept="application/json,.json"
                onChange={(e) => void handleFileChange(e)}
                className="hidden"
              />
            </div>
            {backupMessage && (
              <p
                className={`text-xs ${
                  backupMessage.ok ? 'text-[var(--accent-primary)]' : 'text-red-600 dark:text-red-400'
                }`}
              >
                {backupMessage.text}
              </p>
            )}
          </section>

          {/* AI Log & Android Permissions */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-[var(--border-hairline)]">
              <div>
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">AI Action History</h2>
                <p className="text-xs text-[var(--text-muted)] tabular-nums mt-0.5">
                  {aiActionCount} local log {aiActionCount === 1 ? 'entry' : 'entries'}
                </p>
              </div>
              <button
                type="button"
                disabled={aiActionCount === 0}
                onClick={onClearAiLog}
                className="min-h-[38px] px-3.5 rounded-xl border border-[var(--border-hairline)] text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)] disabled:opacity-40"
              >
                Clear AI Log
              </button>
            </div>

            <div className="space-y-2.5">
              <h3 className="text-xs font-semibold text-[var(--text-primary)]">
                Native Android Permissions Plan
              </h3>
              <ul className="divide-y divide-[var(--border-hairline)]">
                {ANDROID_PERMISSIONS_SUMMARY.map((perm) => (
                  <li key={perm.name} className="py-2.5 space-y-0.5">
                    <div className="text-xs font-mono text-[var(--accent-primary)]">{perm.name}</div>
                    <p className="text-xs text-[var(--text-secondary)]">{perm.purpose}</p>
                  </li>
                ))}
              </ul>
            </div>
          </section>

          {/* Explicit Data Reset Safeguard */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-red-300/60 dark:border-red-900/60 p-5 space-y-3">
            <h2 className="text-sm font-semibold text-red-700 dark:text-red-400 inline-flex items-center gap-2">
              <Trash2 className="w-4 h-4" />
              Reset All Local Data
            </h2>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
              Clears all saved browser records and restores default seed samples. Consider exporting
              a JSON backup first.
            </p>
            {!resetConfirmOpen ? (
              <button
                type="button"
                onClick={() => setResetConfirmOpen(true)}
                className="min-h-[40px] px-4 rounded-xl border border-red-300 dark:border-red-800 text-xs font-medium text-red-700 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/30"
              >
                Reset Local Data…
              </button>
            ) : (
              <div className="flex flex-col sm:flex-row gap-2.5 pt-1">
                <input
                  type="text"
                  value={resetText}
                  onChange={(e) => setResetText(e.target.value)}
                  placeholder="Type RESET to confirm"
                  className="flex-1 min-h-[42px] px-3 rounded-xl border border-red-300 dark:border-red-800 bg-[var(--bg-canvas)] text-sm font-mono text-[var(--text-primary)]"
                />
                <button
                  type="button"
                  disabled={resetText.trim() !== 'RESET'}
                  onClick={handleConfirmReset}
                  className="min-h-[42px] px-4 rounded-xl bg-red-600 text-white text-xs font-medium disabled:opacity-40"
                >
                  Confirm Full Reset
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setResetConfirmOpen(false);
                    setResetText('');
                  }}
                  className="min-h-[42px] px-4 rounded-xl border border-[var(--border-hairline)] text-xs font-medium text-[var(--text-secondary)]"
                >
                  Cancel
                </button>
              </div>
            )}
          </section>
        </div>
      ) : (
        <div className="space-y-5">
          {/* Native Android Scaffold */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <div className="flex items-center gap-2">
              <FolderCode className="w-5 h-5 text-[var(--accent-primary)]" />
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                {t.settings.androidTitle}
              </h2>
            </div>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
              {t.settings.androidNote}
            </p>
            <ul className="divide-y divide-[var(--border-hairline)] border-t border-[var(--border-hairline)] mt-2">
              {ANDROID_FILES.map((file) => (
                <li
                  key={file}
                  className="py-2 text-xs font-mono text-[var(--text-secondary)] break-all"
                >
                  {file}
                </li>
              ))}
            </ul>
          </section>

          {/* 9-Phase Roadmap */}
          <section className="rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-5 space-y-3">
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              {t.settings.roadmapTitle}
            </h2>
            <ul className="divide-y divide-[var(--border-hairline)]">
              {ROADMAP_PHASES.map((phase) => (
                <li key={phase.id} className="py-2.5 flex items-center justify-between gap-4">
                  <div>
                    <span className="text-xs font-mono text-[var(--text-muted)] me-2">
                      {phase.label}
                    </span>
                    <span className="text-sm text-[var(--text-primary)]">{phase.title}</span>
                  </div>
                  <span
                    className={`text-xs ${
                      phase.status === 'Active'
                        ? 'text-[var(--accent-primary)] font-medium'
                        : 'text-[var(--text-muted)]'
                    }`}
                  >
                    {phase.status}
                  </span>
                </li>
              ))}
            </ul>
          </section>
        </div>
      )}
    </div>
  );
};
