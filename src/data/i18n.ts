import { AppLanguage, DashboardSectionKey, MainTab } from '../types/mylife';

export interface Translations {
  appName: string;
  phaseBadge: string;
  nav: Record<MainTab, string>;
  greetingMorning: string;
  greetingSubtitle: string;
  previewNotice: string;
  previewEmptyNotice: string;
  previewLoadingNotice: string;
  previewErrorNotice: string;
  retryAction: string;
  loadSampleAction: string;
  dataStateLabel: string;
  dataStateOptions: {
    sample: string;
    empty: string;
    loading: string;
    error: string;
  };
  customizeDashboard: string;
  openAiAssistant: string;
  quickCapturePlaceholder: string;
  quickCaptureSave: string;
  quickCaptureSaved: string;
  quickCaptureCategories: {
    note: string;
    meal: string;
    task: string;
    prayer: string;
    expense: string;
  };
  sections: Record<DashboardSectionKey, string>;
  prayerLabels: Record<'fajr' | 'dhuhr' | 'asr' | 'maghrib' | 'isha', string>;
  prayerFooterNote: string;
  studySnapshot: {
    todayLabel: string;
    durationValue: string;
    nextItem: string;
    goalLabel: string;
  };
  nutritionSnapshot: {
    mealsLabel: string;
    waterLabel: string;
    note: string;
  };
  exerciseSnapshot: {
    activity: string;
    duration: string;
    note: string;
  };
  sleepSnapshot: {
    duration: string;
    window: string;
    moodLabel: string;
    moodValue: string;
  };
  financeSnapshot: {
    incomeLabel: string;
    expenseLabel: string;
    note: string;
  };
  insightText: string;
  insightCaveat: string;
  aiDrawer: {
    title: string;
    subtitle: string;
    inputPlaceholder: string;
    proposeButton: string;
    approveButton: string;
    cancelButton: string;
    emptyHistory: string;
    policyNote: string;
    pipelineTitle: string;
    samplePrompts: string[];
    offlinePreviewLabel: string;
  };
  settings: {
    title: string;
    subtitle: string;
    appearance: string;
    themeLight: string;
    themeDark: string;
    themeSystem: string;
    language: string;
    dashboardLayout: string;
    moveUp: string;
    moveDown: string;
    visible: string;
    hidden: string;
    resetLayout: string;
    regional: string;
    currency: string;
    weekStart: string;
    timeFormat: string;
    aiPrivacy: string;
    requireApproval: string;
    requireApprovalHint: string;
    appLock: string;
    appLockHint: string;
    projectTab: string;
    preferencesTab: string;
    roadmapTitle: string;
    androidTitle: string;
    androidNote: string;
  };
  shells: {
    plannerTitle: string;
    plannerDesc: string;
    studyTitle: string;
    studyDesc: string;
    lifeTitle: string;
    lifeDesc: string;
    allFilter: string;
    wellnessFilter: string;
    workFilter: string;
    growthFilter: string;
    scheduledIn: string;
    closeLabel: string;
    aiFullTitle: string;
    aiFullDesc: string;
  };
  emptyTaskText: string;
  noCapturesYet: string;
  capturesTitle: string;
  tasksRemainingSuffix: string;
  sampleDataTag: string;
  planner: {
    title: string;
    subtitle: string;
    tabs: {
      daily: string;
      weekly: string;
      monthly: string;
      yearly: string;
      routines: string;
      milestones: string;
    };
    addItem: string;
    editItem: string;
    deleteItem: string;
    saveItem: string;
    cancel: string;
    titlePlaceholder: string;
    notesPlaceholder: string;
    categoryLabel: string;
    priorityLabel: string;
    priorities: {
      high: string;
      medium: string;
      calm: string;
    };
    kindLabel: string;
    kinds: {
      task: string;
      appointment: string;
      reminder: string;
    };
    dateLabel: string;
    timeLabel: string;
    durationLabel: string;
    recurrenceLabel: string;
    recurrences: {
      none: string;
      daily: string;
      weekly: string;
      monthly: string;
      custom: string;
    };
    exactAlarmLabel: string;
    alarmNotice: string;
    carryForwardBtn: string;
    carryForwardTitle: string;
    carryForwardDesc: string;
    carryForwardConfirm: string;
    carryForwardEmpty: string;
    todayBtn: string;
    emptyDay: string;
    timeBlocksTitle: string;
    newRoutineBtn: string;
    routineNamePlaceholder: string;
    applyRoutineBtn: string;
    routineApplied: string;
    addRoutineStep: string;
    milestoneHierarchyNote: string;
    addMilestoneBtn: string;
    milestoneLevels: {
      yearly: string;
      quarterly: string;
      monthly: string;
      weekly: string;
      daily: string;
    };
    openCount: string;
    doneCount: string;
  };
}

export const TRANSLATIONS: Record<AppLanguage, Translations> = {
  en: {
    appName: 'MyLife OS',
    phaseBadge: 'Phase 1 · Foundation & UI',
    nav: {
      home: 'Home',
      planner: 'Planner',
      assistant: 'AI',
      study: 'Study',
      life: 'Life',
      settings: 'Settings',
    },
    greetingMorning: 'Good morning',
    greetingSubtitle: 'Calm overview of your day — built for quiet clarity.',
    previewNotice:
      'Preview mode uses clearly labeled sample data. Your quick captures, layout, theme, and language save locally.',
    previewEmptyNotice: 'No records are stored yet. Start with a quick capture or restore preview data.',
    previewLoadingNotice: 'Loading your local dashboard preferences…',
    previewErrorNotice: 'Sample error state: could not read local preview feed.',
    retryAction: 'Retry',
    loadSampleAction: 'Show sample preview',
    dataStateLabel: 'View state',
    dataStateOptions: {
      sample: 'Sample',
      empty: 'Empty',
      loading: 'Loading',
      error: 'Error',
    },
    customizeDashboard: 'Customize',
    openAiAssistant: 'Ask AI',
    quickCapturePlaceholder: 'Write a quick note, meal, task, or reminder…',
    quickCaptureSave: 'Capture',
    quickCaptureSaved: 'Saved locally',
    quickCaptureCategories: {
      note: 'Note',
      meal: 'Meal',
      task: 'Task',
      prayer: 'Prayer',
      expense: 'Expense',
    },
    sections: {
      overview: 'Daily Overview',
      quickCapture: 'Quick Capture',
      tasks: "Today's Tasks",
      schedule: 'Daily Schedule',
      reminders: 'Upcoming Reminders',
      study: 'Study Summary',
      nutrition: 'Nutrition & Meals',
      exercise: 'Exercise',
      sleepWellbeing: 'Sleep & Wellbeing',
      prayer: 'Prayer Check-In',
      finance: 'Finance Snapshot',
      insight: 'Daily Reflection Preview',
    },
    prayerLabels: {
      fajr: 'Fajr',
      dhuhr: 'Dhuhr',
      asr: 'Asr',
      maghrib: 'Maghrib',
      isha: 'Isha',
    },
    prayerFooterNote: 'Private check-in only — no score, streak pressure, or judgement.',
    studySnapshot: {
      todayLabel: 'Logged today',
      durationValue: '2h 15m',
      nextItem: 'Research Methods · Ch. 4',
      goalLabel: 'Academic roadmap: Phase 4',
    },
    nutritionSnapshot: {
      mealsLabel: '2 meals logged (breakfast, lunch)',
      waterLabel: '1.5 L water recorded',
      note: 'Calorie tracking remains optional.',
    },
    exerciseSnapshot: {
      activity: 'Evening walk planned',
      duration: '30 min · Light',
      note: 'Last session: Stretching (15 min)',
    },
    sleepSnapshot: {
      duration: '7h 20m',
      window: '23:10 – 06:30',
      moodLabel: 'Wellbeing check-in',
      moodValue: 'Steady & rested',
    },
    financeSnapshot: {
      incomeLabel: 'Month income',
      expenseLabel: 'Month expense',
      note: 'Manual offline ledger · Phase 5',
    },
    insightText:
      'Your preview schedule keeps a single deep study block in the morning and leaves room for lunch rest and an evening walk.',
    insightCaveat:
      'Preview reflection based on sample layout only. Live AI insights arrive in Phase 7 with explicit consent.',
    aiDrawer: {
      title: 'AI Assistant',
      subtitle: 'Phase 1 action-architecture preview (offline local simulation)',
      inputPlaceholder: 'Try: "I prayed Fajr" or "I ate rice and fish for lunch"',
      proposeButton: 'Preview Action',
      approveButton: 'Approve Preview',
      cancelButton: 'Cancel',
      emptyHistory: 'No preview actions recorded yet.',
      policyNote:
        'AI never modifies the database directly. Every change passes through intent recognition, validation, and user approval.',
      pipelineTitle: 'Action flow',
      samplePrompts: [
        'I prayed Fajr today. Mark it.',
        'I ate rice and fish for lunch. Log it.',
        'Remind me in five minutes.',
        'Move unfinished tasks to tomorrow.',
      ],
      offlinePreviewLabel: 'Offline Phase 1 preview — Gemini integration arrives in Phase 7.',
    },
    settings: {
      title: 'Settings',
      subtitle: 'Appearance, language, dashboard sections, and Phase 1 Android foundation.',
      appearance: 'Appearance',
      themeLight: 'Light',
      themeDark: 'Dark',
      themeSystem: 'System',
      language: 'Language',
      dashboardLayout: 'Dashboard Sections',
      moveUp: 'Move up',
      moveDown: 'Move down',
      visible: 'Shown',
      hidden: 'Hidden',
      resetLayout: 'Reset order',
      regional: 'Regional Preferences',
      currency: 'Currency',
      weekStart: 'Week starts on',
      timeFormat: 'Time format',
      aiPrivacy: 'AI & Privacy Policy',
      requireApproval: 'Require approval before plan or data changes',
      requireApprovalHint: 'Stored in DataStore on Android; applies across all future AI actions.',
      appLock: 'App Lock preference (Phase 8)',
      appLockHint: 'Biometric / PIN lock will be wired in Phase 8 alongside encrypted backups.',
      projectTab: 'Architecture & Log',
      preferencesTab: 'Preferences',
      roadmapTitle: 'Development Roadmap',
      androidTitle: 'Native Android Scaffold',
      androidNote:
        'The exportable Kotlin, Jetpack Compose, Material 3, Room, and DataStore project lives under /android in this workspace. Open /android in Android Studio to compile via Gradle.',
    },
    shells: {
      plannerTitle: 'Planner',
      plannerDesc:
        'Daily, weekly, monthly, and yearly planning with reusable routines, recurrence rules, and alarm permission handling are scheduled for Phase 2.',
      studyTitle: 'Study Workspace',
      studyDesc:
        'Courses, Pomodoro study timer, notes, exams, spaced-repetition flashcards, and research progression (Undergrad → Master’s → PhD) are scheduled for Phase 4.',
      lifeTitle: 'Life Modules',
      lifeDesc:
        'Twelve calm, independent modules housed here instead of crowding bottom navigation.',
      allFilter: 'All (12)',
      wellnessFilter: 'Health & Wellness',
      workFilter: 'Work & Finance',
      growthFilter: 'Growth & Reflection',
      scheduledIn: 'Scheduled',
      closeLabel: 'Close',
      aiFullTitle: 'Global AI Assistant & Action Engine',
      aiFullDesc:
        'Voice input, workspaces, document-grounded Q&A, and Gemini function calling are scheduled for Phase 7. Use the safe action preview below to inspect the approval workflow.',
    },
    emptyTaskText: 'No tasks to show in this state.',
    noCapturesYet: 'Your local quick captures will appear here.',
    capturesTitle: 'Saved locally',
    tasksRemainingSuffix: 'open',
    sampleDataTag: 'Sample data',
    planner: {
      title: 'Planner',
      subtitle: 'Daily time blocking, weekly and monthly planning, reusable routines, and approved carry-forward.',
      tabs: {
        daily: 'Daily',
        weekly: 'Weekly',
        monthly: 'Monthly',
        yearly: 'Yearly',
        routines: 'Routines',
        milestones: 'Roadmap',
      },
      addItem: 'New item',
      editItem: 'Edit item',
      deleteItem: 'Delete',
      saveItem: 'Save',
      cancel: 'Cancel',
      titlePlaceholder: 'Task, appointment, or reminder title…',
      notesPlaceholder: 'Optional notes or preparation details…',
      categoryLabel: 'Category',
      priorityLabel: 'Priority',
      priorities: { high: 'High', medium: 'Medium', calm: 'Calm' },
      kindLabel: 'Type',
      kinds: { task: 'Task', appointment: 'Appointment', reminder: 'Reminder' },
      dateLabel: 'Date',
      timeLabel: 'Time',
      durationLabel: 'Duration (min)',
      recurrenceLabel: 'Recurrence',
      recurrences: { none: 'Once', daily: 'Daily', weekly: 'Weekly', monthly: 'Monthly', custom: 'Custom' },
      exactAlarmLabel: 'Request exact alarm (Android 12+)',
      alarmNotice: 'On Android, exact-alarm delivery requires notification and exact-alarm permissions and reschedules after reboot. Delivery cannot be guaranteed under strict battery restrictions.',
      carryForwardBtn: 'Carry forward',
      carryForwardTitle: 'Move unfinished tasks forward',
      carryForwardDesc: 'Select unfinished tasks from earlier days to move to this date. Nothing is moved without your approval.',
      carryForwardConfirm: 'Move selected',
      carryForwardEmpty: 'No unfinished tasks from earlier dates.',
      todayBtn: 'Today',
      emptyDay: 'Nothing scheduled for this day yet.',
      timeBlocksTitle: 'Schedule & Time Blocks',
      newRoutineBtn: 'New routine',
      routineNamePlaceholder: 'Routine name (e.g. Weekend Reset)…',
      applyRoutineBtn: 'Apply to date',
      routineApplied: 'Applied to',
      addRoutineStep: 'Add step',
      milestoneHierarchyNote: 'Yearly goals → Quarterly milestones → Monthly plans → Weekly plans → Daily actions. Changes always require your approval.',
      addMilestoneBtn: 'Add milestone',
      milestoneLevels: { yearly: 'Yearly', quarterly: 'Quarterly', monthly: 'Monthly', weekly: 'Weekly', daily: 'Daily' },
      openCount: 'open',
      doneCount: 'done',
    },
  },
  bn: {
    appName: 'মাইলাইফ ওএস',
    phaseBadge: 'ফেজ ১ · ভিত্তি ও ইউআই',
    nav: {
      home: 'হোম',
      planner: 'প্ল্যানার',
      assistant: 'এআই',
      study: 'পড়াশোনা',
      life: 'জীবন',
      settings: 'সেটিংস',
    },
    greetingMorning: 'সুপ্রভাত',
    greetingSubtitle: 'আপনার দিনের শান্ত সারসংক্ষেপ — স্পষ্টতা ও স্বস্তির জন্য তৈরি।',
    previewNotice:
      'প্রিভিউ মোডে স্পষ্টভাবে চিহ্নিত নমুনা তথ্য ব্যবহৃত হচ্ছে। আপনার কুইক ক্যাপচার, লেআউট, থিম ও ভাষা লোকালি সংরক্ষিত হবে।',
    previewEmptyNotice: 'এখনো কোনো রেকর্ড সংরক্ষিত হয়নি। কুইক ক্যাপচার যোগ করুন বা নমুনা প্রিভিউ দেখুন।',
    previewLoadingNotice: 'লোকাল ড্যাশবোর্ড পছন্দ লোড হচ্ছে…',
    previewErrorNotice: 'নমুনা ত্রুটি অবস্থা: লোকাল প্রিভিউ ফিড পড়া যায়নি।',
    retryAction: 'আবার চেষ্টা',
    loadSampleAction: 'নমুনা প্রিভিউ দেখুন',
    dataStateLabel: 'ভিউ অবস্থা',
    dataStateOptions: {
      sample: 'নমুনা',
      empty: 'খালি',
      loading: 'লোডিং',
      error: 'ত্রুটি',
    },
    customizeDashboard: 'কাস্টমাইজ',
    openAiAssistant: 'এআই জিজ্ঞাসা',
    quickCapturePlaceholder: 'নোট, খাবার, কাজ বা রিমাইন্ডার দ্রুত লিখুন…',
    quickCaptureSave: 'সংরক্ষণ',
    quickCaptureSaved: 'লোকালি সংরক্ষিত',
    quickCaptureCategories: {
      note: 'নোট',
      meal: 'খাবার',
      task: 'কাজ',
      prayer: 'নামাজ',
      expense: 'খরচ',
    },
    sections: {
      overview: 'দিনের সারসংক্ষেপ',
      quickCapture: 'কুইক ক্যাপচার',
      tasks: 'আজকের কাজ',
      schedule: 'দিনের সময়সূচি',
      reminders: 'আসন্ন রিমাইন্ডার',
      study: 'পড়াশোনার সারসংক্ষেপ',
      nutrition: 'পুষ্টি ও খাবার',
      exercise: 'ব্যায়াম',
      sleepWellbeing: 'ঘুম ও মানসিক সুস্থতা',
      prayer: 'নামাজ চেক-ইন',
      finance: 'অর্থব্যবস্থাপনা',
      insight: 'দৈনিক ভাবনার প্রিভিউ',
    },
    prayerLabels: {
      fajr: 'ফজর',
      dhuhr: 'যোহর',
      asr: 'আসর',
      maghrib: 'মাগরিব',
      isha: 'ইশা',
    },
    prayerFooterNote: 'সম্পূর্ণ ব্যক্তিগত চেক-ইন — কোনো স্কোর বা বিচার ব্যবস্থা নেই।',
    studySnapshot: {
      todayLabel: 'আজ পড়া হয়েছে',
      durationValue: '২ ঘণ্টা ১৫ মি.',
      nextItem: 'গবেষণা পদ্ধতি · অধ্যায় ৪',
      goalLabel: 'একাডেমিক রোডম্যাপ: ফেজ ৪',
    },
    nutritionSnapshot: {
      mealsLabel: '২টি খাবার নথিভুক্ত (সকাল, দুপুর)',
      waterLabel: '১.৫ লিটার পানি',
      note: 'ক্যালরি হিসাব ঐচ্ছিক থাকবে।',
    },
    exerciseSnapshot: {
      activity: 'সন্ধ্যার হাঁটা পরিকল্পিত',
      duration: '৩০ মিনিট · হালকা',
      note: 'সর্বশেষ: স্ট্রেচিং (১৫ মিনিট)',
    },
    sleepSnapshot: {
      duration: '৭ ঘণ্টা ২০ মি.',
      window: '২৩:১০ – ০৬:৩০',
      moodLabel: 'সুস্থতার চেক-ইন',
      moodValue: 'স্থির ও বিশ্রামপ্রাপ্ত',
    },
    financeSnapshot: {
      incomeLabel: 'মাসিক আয়',
      expenseLabel: 'মাসিক ব্যয়',
      note: 'ম্যানুয়াল অফলাইন খাতা · ফেজ ৫',
    },
    insightText:
      'নমুনা সময়সূচিতে সকালে গভীর পড়াশোনার একটি সময় রাখা হয়েছে এবং দুপুরে বিশ্রাম ও সন্ধ্যায় হাঁটার সুযোগ রয়েছে।',
    insightCaveat:
      'এটি নমুনা লেআউটভিত্তিক প্রিভিউ। সম্মতিসহ আসল এআই বিশ্লেষণ ফেজ ৭-এ যুক্ত হবে।',
    aiDrawer: {
      title: 'এআই সহকারী',
      subtitle: 'ফেজ ১ অ্যাকশন আর্কিটেকচার প্রিভিউ (অফলাইন সিমুলেশন)',
      inputPlaceholder: 'লিখুন: "আমি ফজর পড়েছি" বা "দুপুরে ভাত ও মাছ খেয়েছি"',
      proposeButton: 'প্রস্তাব দেখুন',
      approveButton: 'অনুমোদন করুন',
      cancelButton: 'বাতিল',
      emptyHistory: 'এখনো কোনো প্রিভিউ অ্যাকশন নেই।',
      policyNote:
        'এআই সরাসরি ডাটাবেজ পরিবর্তন করে না। প্রতিটি কাজ যাচাই ও অনুমোদনের মাধ্যমে সম্পন্ন হয়।',
      pipelineTitle: 'অ্যাকশন প্রবাহ',
      samplePrompts: [
        'আজ ফজর পড়েছি। মার্ক করুন।',
        'দুপুরে ভাত ও মাছ খেয়েছি। লগ করুন।',
        'পাঁচ মিনিট পর মনে করিয়ে দিন।',
        'অসম্পূর্ণ কাজগুলো আগামীকালে সরান।',
      ],
      offlinePreviewLabel: 'অফলাইন ফেজ ১ প্রিভিউ — Gemini সংযোগ ফেজ ৭-এ যুক্ত হবে।',
    },
    settings: {
      title: 'সেটিংস',
      subtitle: 'চেহারা, ভাষা, ড্যাশবোর্ড সেকশন ও ফেজ ১ অ্যান্ড্রয়েড ভিত্তি।',
      appearance: 'চেহারা',
      themeLight: 'হালকা',
      themeDark: 'গাঢ়',
      themeSystem: 'সিস্টেম',
      language: 'ভাষা',
      dashboardLayout: 'ড্যাশবোর্ড সেকশন',
      moveUp: 'উপরে',
      moveDown: 'নিচে',
      visible: 'দৃশ্যমান',
      hidden: 'লুকানো',
      resetLayout: 'ক্রম রিসেট',
      regional: 'আঞ্চলিক পছন্দ',
      currency: 'মুদ্রা',
      weekStart: 'সপ্তাহের শুরু',
      timeFormat: 'সময়ের ফরম্যাট',
      aiPrivacy: 'এআই ও গোপনীয়তা নীতি',
      requireApproval: 'পরিকল্পনা বা তথ্য পরিবর্তনের আগে অনুমোদন চান',
      requireApprovalHint: 'অ্যান্ড্রয়েডে DataStore-এ সংরক্ষিত হয় এবং ভবিষ্যতের এআই কাজে প্রযোজ্য।',
      appLock: 'অ্যাপ লক পছন্দ (ফেজ ৮)',
      appLockHint: 'বায়োমেট্রিক/পিন লক ফেজ ৮-এ এনক্রিপ্টেড ব্যাকআপসহ যুক্ত হবে।',
      projectTab: 'আর্কিটেকচার ও লগ',
      preferencesTab: 'পছন্দসমূহ',
      roadmapTitle: 'উন্নয়ন রোডম্যাপ',
      androidTitle: 'নেটিভ অ্যান্ড্রয়েড প্রজেক্ট কাঠামো',
      androidNote:
        'এক্সপোর্টযোগ্য Kotlin, Jetpack Compose, Material 3, Room ও DataStore প্রজেক্টটি /android ফোল্ডারে রয়েছে।',
    },
    shells: {
      plannerTitle: 'প্ল্যানার',
      plannerDesc:
        'দৈনিক, সাপ্তাহিক, মাসিক ও বার্ষিক পরিকল্পনা, রুটিন এবং অ্যালার্ম অনুমতি ফেজ ২-এ তৈরি হবে।',
      studyTitle: 'পড়াশোনার কর্মক্ষেত্র',
      studyDesc:
        'কোর্স, পমোডোরো টাইমার, নোট, পরীক্ষা, ফ্ল্যাশকার্ড ও গবেষণা পরিকল্পনা ফেজ ৪-এ তৈরি হবে।',
      lifeTitle: 'জীবন মডিউল',
      lifeDesc: 'নিচের নেভিগেশন পরিষ্কার রাখতে ১২টি আলাদা মডিউল এখানে রাখা হয়েছে।',
      allFilter: 'সব (১২)',
      wellnessFilter: 'স্বাস্থ্য ও সুস্থতা',
      workFilter: 'কাজ ও অর্থ',
      growthFilter: 'লক্ষ্য ও প্রতিফলন',
      scheduledIn: 'নির্ধারিত',
      closeLabel: 'বন্ধ করুন',
      aiFullTitle: 'গ্লোবাল এআই সহকারী ও অ্যাকশন ইঞ্জিন',
      aiFullDesc:
        'ভয়েস ইনপুট, আলাদা ওয়ার্কস্পেস, ডকুমেন্ট বিশ্লেষণ ও Gemini সংযোগ ফেজ ৭-এ যুক্ত হবে।',
    },
    emptyTaskText: 'এই অবস্থায় দেখানোর মতো কোনো কাজ নেই।',
    noCapturesYet: 'আপনার লোকাল কুইক ক্যাপচার এখানে দেখা যাবে।',
    capturesTitle: 'লোকালি সংরক্ষিত',
    tasksRemainingSuffix: 'বাকি',
    sampleDataTag: 'নমুনা তথ্য',
    planner: {
      title: 'প্ল্যানার',
      subtitle: 'দৈনিক টাইম ব্লকিং, সাপ্তাহিক ও মাসিক পরিকল্পনা, রুটিন এবং অনুমোদনসহ কাজ স্থানান্তর।',
      tabs: {
        daily: 'দৈনিক',
        weekly: 'সাপ্তাহিক',
        monthly: 'মাসিক',
        yearly: 'বার্ষিক',
        routines: 'রুটিন',
        milestones: 'রোডম্যাপ',
      },
      addItem: 'নতুন আইটেম',
      editItem: 'সম্পাদনা',
      deleteItem: 'মুছে ফেলুন',
      saveItem: 'সংরক্ষণ',
      cancel: 'বাতিল',
      titlePlaceholder: 'কাজ, অ্যাপয়েন্টমেন্ট বা রিমাইন্ডারের শিরোনাম…',
      notesPlaceholder: 'ঐচ্ছিক নোট বা প্রস্তুতির তথ্য…',
      categoryLabel: 'বিভাগ',
      priorityLabel: 'অগ্রাধিকার',
      priorities: { high: 'উচ্চ', medium: 'মাঝারি', calm: 'শান্ত' },
      kindLabel: 'ধরন',
      kinds: { task: 'কাজ', appointment: 'অ্যাপয়েন্টমেন্ট', reminder: 'রিমাইন্ডার' },
      dateLabel: 'তারিখ',
      timeLabel: 'সময়',
      durationLabel: 'সময়কাল (মিনিট)',
      recurrenceLabel: 'পুনরাবৃত্তি',
      recurrences: { none: 'একবার', daily: 'প্রতিদিন', weekly: 'সাপ্তাহিক', monthly: 'মাসিক', custom: 'কাস্টম' },
      exactAlarmLabel: 'সঠিক অ্যালার্ম অনুরোধ (Android 12+)',
      alarmNotice: 'অ্যান্ড্রয়েডে সঠিক অ্যালার্মের জন্য নোটিফিকেশন ও এক্স্যাক্ট অ্যালার্ম অনুমতি প্রয়োজন এবং রিবুটের পর পুনরায় নির্ধারিত হয়।',
      carryForwardBtn: 'কাজ স্থানান্তর',
      carryForwardTitle: 'অসম্পূর্ণ কাজ এগিয়ে আনুন',
      carryForwardDesc: 'আগের দিনের অসম্পূর্ণ কাজগুলো নির্বাচন করে এই তারিখে আনুন। আপনার অনুমোদন ছাড়া কিছু সরানো হবে না।',
      carryForwardConfirm: 'নির্বাচিতগুলো সরান',
      carryForwardEmpty: 'আগের তারিখের কোনো অসম্পূর্ণ কাজ নেই।',
      todayBtn: 'আজ',
      emptyDay: 'এই দিনের জন্য এখনো কিছু নির্ধারিত হয়নি।',
      timeBlocksTitle: 'সময়সূচি ও টাইম ব্লক',
      newRoutineBtn: 'নতুন রুটিন',
      routineNamePlaceholder: 'রুটিনের নাম…',
      applyRoutineBtn: 'এই তারিখে প্রয়োগ করুন',
      routineApplied: 'প্রয়োগ হয়েছে',
      addRoutineStep: 'ধাপ যোগ করুন',
      milestoneHierarchyNote: 'বার্ষিক লক্ষ্য → ত্রৈমাসিক মাইলফলক → মাসিক → সাপ্তাহিক → দৈনিক কাজ। বড় পরিবর্তনে সর্বদা আপনার অনুমোদন প্রয়োজন।',
      addMilestoneBtn: 'মাইলফলক যোগ করুন',
      milestoneLevels: { yearly: 'বার্ষিক', quarterly: 'ত্রৈমাসিক', monthly: 'মাসিক', weekly: 'সাপ্তাহিক', daily: 'দৈনিক' },
      openCount: 'বাকি',
      doneCount: 'সম্পন্ন',
    },
  },
  ar: {
    appName: 'MyLife OS',
    phaseBadge: 'المرحلة ١ · الأساس والواجهة',
    nav: {
      home: 'الرئيسية',
      planner: 'المخطط',
      assistant: 'الذكاء',
      study: 'الدراسة',
      life: 'الحياة',
      settings: 'الإعدادات',
    },
    greetingMorning: 'صباح الخير',
    greetingSubtitle: 'نظرة هادئة على يومك — مصممة للوضوح والسكينة.',
    previewNotice:
      'وضع المعاينة يعرض بيانات تجريبية موضحة. تُحفظ ملاحظاتك السريعة وتخصيص الواجهة والثيم واللغة محليًا.',
    previewEmptyNotice: 'لا توجد سجلات محفوظة بعد. أضف ملاحظة سريعة أو اعرض البيانات التجريبية.',
    previewLoadingNotice: 'جارٍ تحميل تفضيلات لوحة التحكم المحلية…',
    previewErrorNotice: 'حالة خطأ تجريبية: تعذر قراءة بيانات المعاينة المحلية.',
    retryAction: 'إعادة المحاولة',
    loadSampleAction: 'عرض المعاينة',
    dataStateLabel: 'حالة العرض',
    dataStateOptions: {
      sample: 'تجريبي',
      empty: 'فارغ',
      loading: 'تحميل',
      error: 'خطأ',
    },
    customizeDashboard: 'تخصيص',
    openAiAssistant: 'اسأل الذكاء',
    quickCapturePlaceholder: 'اكتب ملاحظة أو وجبة أو مهمة أو تذكيرًا سريعًا…',
    quickCaptureSave: 'حفظ',
    quickCaptureSaved: 'محفوظ محليًا',
    quickCaptureCategories: {
      note: 'ملاحظة',
      meal: 'وجبة',
      task: 'مهمة',
      prayer: 'صلاة',
      expense: 'مصروف',
    },
    sections: {
      overview: 'ملخص اليوم',
      quickCapture: 'التقاط سريع',
      tasks: 'مهام اليوم',
      schedule: 'الجدول اليومي',
      reminders: 'التذكيرات القادمة',
      study: 'ملخص الدراسة',
      nutrition: 'التغذية والوجبات',
      exercise: 'التمارين',
      sleepWellbeing: 'النوم والعافية',
      prayer: 'متابعة الصلاة',
      finance: 'ملخص المالية',
      insight: 'تأمل اليوم التجريبي',
    },
    prayerLabels: {
      fajr: 'الفجر',
      dhuhr: 'الظهر',
      asr: 'العصر',
      maghrib: 'المغرب',
      isha: 'العشاء',
    },
    prayerFooterNote: 'متابعة خاصة فقط — بدون درجات أو أحكام أو ضغط.',
    studySnapshot: {
      todayLabel: 'المسجل اليوم',
      durationValue: '٢ س ١٥ د',
      nextItem: 'مناهج البحث · الفصل ٤',
      goalLabel: 'المسار الأكاديمي: المرحلة ٤',
    },
    nutritionSnapshot: {
      mealsLabel: 'وجبتان مسجلتان (فطور، غداء)',
      waterLabel: '١.٥ لتر ماء',
      note: 'حساب السعرات يبقى اختياريًا.',
    },
    exerciseSnapshot: {
      activity: 'مشي مسائي مخطط',
      duration: '٣٠ دقيقة · خفيف',
      note: 'آخر نشاط: إطالة (١٥ دقيقة)',
    },
    sleepSnapshot: {
      duration: '٧ س ٢٠ د',
      window: '٢٣:١٠ – ٠٦:٣٠',
      moodLabel: 'تسجيل العافية',
      moodValue: 'هادئ ومرتاح',
    },
    financeSnapshot: {
      incomeLabel: 'دخل الشهر',
      expenseLabel: 'مصروف الشهر',
      note: 'سجل يدوي بدون إنترنت · المرحلة ٥',
    },
    insightText:
      'يحافظ جدول المعاينة على فترة دراسة عميقة واحدة صباحًا ويترك مساحة للراحة والمشي المسائي.',
    insightCaveat:
      'تأمل تجريبي مبني على المعاينة فقط. التحليلات الذكية الفعلية تأتي في المرحلة ٧ بموافقتك.',
    aiDrawer: {
      title: 'المساعد الذكي',
      subtitle: 'معاينة بنية الإجراءات للمرحلة ١ (محاكاة محلية بدون إنترنت)',
      inputPlaceholder: 'جرّب: "صليت الفجر" أو "تناولت أرزًا وسمكًا للغداء"',
      proposeButton: 'معاينة الإجراء',
      approveButton: 'موافقة على المعاينة',
      cancelButton: 'إلغاء',
      emptyHistory: 'لا توجد إجراءات معاينة مسجلة بعد.',
      policyNote:
        'لا يعدّل الذكاء قاعدة البيانات مباشرة؛ يمر كل إجراء بالتعرف والتحقق وموافقة المستخدم.',
      pipelineTitle: 'تدفق الإجراء',
      samplePrompts: [
        'صليت الفجر اليوم. علّمها.',
        'تناولت أرزًا وسمكًا للغداء. سجّلها.',
        'ذكّرني بعد خمس دقائق.',
        'انقل المهام غير المكتملة للغد.',
      ],
      offlinePreviewLabel: 'معاينة محلية للمرحلة ١ — تكامل Gemini في المرحلة ٧.',
    },
    settings: {
      title: 'الإعدادات',
      subtitle: 'المظهر واللغة وأقسام الرئيسية وأساس مشروع Android.',
      appearance: 'المظهر',
      themeLight: 'فاتح',
      themeDark: 'داكن',
      themeSystem: 'النظام',
      language: 'اللغة',
      dashboardLayout: 'أقسام لوحة التحكم',
      moveUp: 'لأعلى',
      moveDown: 'لأسفل',
      visible: 'ظاهر',
      hidden: 'مخفي',
      resetLayout: 'إعادة الترتيب',
      regional: 'التفضيلات الإقليمية',
      currency: 'العملة',
      weekStart: 'بداية الأسبوع',
      timeFormat: 'تنسيق الوقت',
      aiPrivacy: 'سياسة الذكاء والخصوصية',
      requireApproval: 'طلب الموافقة قبل تعديل الخطط أو البيانات',
      requireApprovalHint: 'تُحفظ في DataStore على Android وتُطبق على جميع الإجراءات القادمة.',
      appLock: 'تفضيل قفل التطبيق (المرحلة ٨)',
      appLockHint: 'سيتم تفعيل القفل الحيوي/الرمز والنسخ الاحتياطي المشفر في المرحلة ٨.',
      projectTab: 'البنية والسجل',
      preferencesTab: 'التفضيلات',
      roadmapTitle: 'خارطة التطوير',
      androidTitle: 'هيكل مشروع Android الأصلي',
      androidNote:
        'يوجد مشروع Kotlin و Jetpack Compose و Material 3 و Room القابل للتصدير داخل مجلد /android.',
    },
    shells: {
      plannerTitle: 'المخطط',
      plannerDesc:
        'التخطيط اليومي والأسبوعي والشهري والسنوي والروتين المتكرر وإدارة التنبيهات مجدولة للمرحلة ٢.',
      studyTitle: 'مساحة الدراسة',
      studyDesc:
        'المقررات ومؤقت بومودورو والملاحظات والاختبارات والبطاقات التعليمية والبحث مجدولة للمرحلة ٤.',
      lifeTitle: 'وحدات الحياة',
      lifeDesc: 'اثنتا عشرة وحدة هادئة ومستقلة دون ازدحام شريط التنقل السفلي.',
      allFilter: 'الكل (١٢)',
      wellnessFilter: 'الصحة والعافية',
      workFilter: 'العمل والمالية',
      growthFilter: 'النمو والتأمل',
      scheduledIn: 'مجدول في',
      closeLabel: 'إغلاق',
      aiFullTitle: 'المساعد الذكي ومحرك الإجراءات',
      aiFullDesc:
        'الإدخال الصوتي ومساحات العمل وتحليل المستندات وربط Gemini مجدولة للمرحلة ٧.',
    },
    emptyTaskText: 'لا توجد مهام للعرض في هذه الحالة.',
    noCapturesYet: 'ستظهر ملاحظاتك السريعة المحفوظة محليًا هنا.',
    capturesTitle: 'محفوظ محليًا',
    tasksRemainingSuffix: 'مفتوحة',
    sampleDataTag: 'بيانات تجريبية',
    planner: {
      title: 'المخطط',
      subtitle: 'تخطيط يومي وأسبوعي وشهري مع فترات زمنية وروتين قابل لإعادة الاستخدام وترحيل بموافقة.',
      tabs: {
        daily: 'يومي',
        weekly: 'أسبوعي',
        monthly: 'شهري',
        yearly: 'سنوي',
        routines: 'الروتين',
        milestones: 'المسار',
      },
      addItem: 'إضافة عنصر',
      editItem: 'تعديل',
      deleteItem: 'حذف',
      saveItem: 'حفظ',
      cancel: 'إلغاء',
      titlePlaceholder: 'عنوان المهمة أو الموعد أو التذكير…',
      notesPlaceholder: 'ملاحظات اختيارية…',
      categoryLabel: 'الفئة',
      priorityLabel: 'الأولوية',
      priorities: { high: 'مرتفعة', medium: 'متوسطة', calm: 'هادئة' },
      kindLabel: 'النوع',
      kinds: { task: 'مهمة', appointment: 'موعد', reminder: 'تذكير' },
      dateLabel: 'التاريخ',
      timeLabel: 'الوقت',
      durationLabel: 'المدة (دقيقة)',
      recurrenceLabel: 'التكرار',
      recurrences: { none: 'مرة واحدة', daily: 'يوميًا', weekly: 'أسبوعيًا', monthly: 'شهريًا', custom: 'مخصص' },
      exactAlarmLabel: 'طلب منبه دقيق (Android 12+)',
      alarmNotice: 'يتطلب Android أذونات الإشعارات والمنبه الدقيق ويعيد الجدولة بعد إعادة التشغيل.',
      carryForwardBtn: 'ترحيل المهام',
      carryForwardTitle: 'ترحيل المهام غير المكتملة',
      carryForwardDesc: 'اختر المهام غير المكتملة من الأيام السابقة لنقلها إلى هذا اليوم بعد موافقتك.',
      carryForwardConfirm: 'نقل المحدد',
      carryForwardEmpty: 'لا توجد مهام غير مكتملة من أيام سابقة.',
      todayBtn: 'اليوم',
      emptyDay: 'لا يوجد جدول لهذا اليوم بعد.',
      timeBlocksTitle: 'الجدول والفترات الزمنية',
      newRoutineBtn: 'روتين جديد',
      routineNamePlaceholder: 'اسم الروتين…',
      applyRoutineBtn: 'تطبيق على التاريخ',
      routineApplied: 'تم التطبيق على',
      addRoutineStep: 'إضافة خطوة',
      milestoneHierarchyNote: 'الأهداف السنوية ← المعالم ربع السنوية ← الشهرية ← الأسبوعية ← اليومية. التغييرات تتطلب موافقتك.',
      addMilestoneBtn: 'إضافة معلم',
      milestoneLevels: { yearly: 'سنوي', quarterly: 'ربع سنوي', monthly: 'شهري', weekly: 'أسبوعي', daily: 'يومي' },
      openCount: 'مفتوحة',
      doneCount: 'مكتملة',
    },
  },
};
