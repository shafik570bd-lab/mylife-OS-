import {
  DashboardSectionConfig,
  LifeSubmodule,
  PrayerCheckIn,
  PreviewReminder,
  PreviewScheduleItem,
  PreviewTask,
} from '../types/mylife';

export const HERO_IMAGE_PATH = '/src/assets/images/calm_morning_sage_1798753039810.jpg';

export const DEFAULT_SECTIONS: DashboardSectionConfig[] = [
  { key: 'overview', visible: true },
  { key: 'quickCapture', visible: true },
  { key: 'tasks', visible: true },
  { key: 'schedule', visible: true },
  { key: 'study', visible: true },
  { key: 'nutrition', visible: true },
  { key: 'exercise', visible: true },
  { key: 'sleepWellbeing', visible: true },
  { key: 'prayer', visible: true },
  { key: 'finance', visible: true },
  { key: 'reminders', visible: true },
  { key: 'insight', visible: true },
];

export const SAMPLE_TASKS: PreviewTask[] = [
  {
    id: 't1',
    title: {
      en: 'Review Research Methods chapter 4 notes',
      bn: 'গবেষণা পদ্ধতি অধ্যায় ৪-এর নোট রিভিউ করুন',
      ar: 'مراجعة ملاحظات الفصل الرابع من مناهج البحث',
    },
    meta: {
      en: 'Study · Due 16:00',
      bn: 'পড়াশোনা · সময় ১৬:০০',
      ar: 'الدراسة · الموعد ١٦:٠٠',
    },
    priority: 'high',
    done: false,
  },
  {
    id: 't2',
    title: {
      en: 'Prepare algebra worksheet for evening tutoring',
      bn: 'সন্ধ্যার টিউশনির জন্য বীজগণিতের ওয়ার্কশিট তৈরি',
      ar: 'إعداد ورقة عمل الجبر لدرس المساء',
    },
    meta: {
      en: 'Tutoring · Due 18:30',
      bn: 'টিউশনি · সময় ১৮:৩০',
      ar: 'التدريس · الموعد ١٨:٣٠',
    },
    priority: 'medium',
    done: false,
  },
  {
    id: 't3',
    title: {
      en: '30-minute calm evening walk',
      bn: 'সন্ধ্যায় ৩০ মিনিট শান্ত হাঁটা',
      ar: 'مشي هادئ لمدة ٣٠ دقيقة مساءً',
    },
    meta: {
      en: 'Exercise · Flexible',
      bn: 'ব্যায়াম · নমনীয় সময়',
      ar: 'التمارين · وقت مرن',
    },
    priority: 'calm',
    done: true,
  },
  {
    id: 't4',
    title: {
      en: 'Record weekly grocery expense estimate',
      bn: 'সাপ্তাহিক বাজার খরচের হিসাব লিখুন',
      ar: 'تسجيل مصاريف البقالة الأسبوعية',
    },
    meta: {
      en: 'Finance · Today',
      bn: 'অর্থব্যবস্থাপনা · আজ',
      ar: 'المالية · اليوم',
    },
    priority: 'calm',
    done: false,
  },
];

export const SAMPLE_SCHEDULE: PreviewScheduleItem[] = [
  {
    id: 's1',
    time: '09:00 – 10:30',
    title: {
      en: 'Deep Reading & Annotation',
      bn: 'গভীর পাঠ ও নোট সংযোজন',
      ar: 'قراءة معمقة وتدوين ملاحظات',
    },
    context: {
      en: 'Study Workspace',
      bn: 'পড়াশোনা',
      ar: 'مساحة الدراسة',
    },
  },
  {
    id: 's2',
    time: '13:30 – 14:15',
    title: {
      en: 'Lunch & Rest Window',
      bn: 'দুপুরের খাবার ও বিশ্রাম',
      ar: 'الغداء وفترة الراحة',
    },
    context: {
      en: 'Nutrition · Recovery',
      bn: 'পুষ্টি · বিশ্রাম',
      ar: 'التغذية · التعافي',
    },
  },
  {
    id: 's3',
    time: '17:00 – 18:15',
    title: {
      en: 'Student Session — Calculus Basics',
      bn: 'ছাত্র সেশন — ক্যালকুলাস মূলনীতি',
      ar: 'جلسة تدريس — أساسيات التفاضل',
    },
    context: {
      en: 'Tutoring & Work',
      bn: 'টিউশনি ও কাজ',
      ar: 'التدريس والعمل',
    },
  },
  {
    id: 's4',
    time: '21:30 – 22:00',
    title: {
      en: 'Journal Reflection & Next-Day Prep',
      bn: 'ডায়েরি লেখা ও আগামীকালের প্রস্তুতি',
      ar: 'تدوين اليوميات والتحضير للغد',
    },
    context: {
      en: 'Evening Routine',
      bn: 'রাতের রুটিন',
      ar: 'روتين المساء',
    },
  },
];

export const SAMPLE_REMINDERS: PreviewReminder[] = [
  {
    id: 'r1',
    time: '15:00',
    label: {
      en: 'Refill water bottle',
      bn: 'পানির বোতল আবার পূর্ণ করুন',
      ar: 'إعادة ملء زجاجة الماء',
    },
    category: {
      en: 'Health',
      bn: 'স্বাস্থ্য',
      ar: 'الصحة',
    },
  },
  {
    id: 'r2',
    time: '16:45',
    label: {
      en: 'Review tutoring notes before session',
      bn: 'সেশনের আগে টিউশনির নোট দেখে নিন',
      ar: 'مراجعة ملاحظات الدرس قبل الجلسة',
    },
    category: {
      en: 'Tutoring',
      bn: 'টিউশনি',
      ar: 'التدريس',
    },
  },
  {
    id: 'r3',
    time: '22:15',
    label: {
      en: 'Wind down screen time for sleep',
      bn: 'ঘুমের আগে স্ক্রিন সময় কমান',
      ar: 'تقليل وقت الشاشة قبل النوم',
    },
    category: {
      en: 'Sleep',
      bn: 'ঘুম',
      ar: 'النوم',
    },
  },
];

export const SAMPLE_PRAYERS: PrayerCheckIn[] = [
  { key: 'fajr', time: '05:12', checked: true },
  { key: 'dhuhr', time: '12:08', checked: true },
  { key: 'asr', time: '15:46', checked: false },
  { key: 'maghrib', time: '17:21', checked: false },
  { key: 'isha', time: '18:42', checked: false },
];

export const LIFE_SUBMODULES: LifeSubmodule[] = [
  {
    id: 'health',
    phase: 'Phase 3',
    group: 'wellness',
    iconName: 'heart',
    title: { en: 'Health & Wellness', bn: 'স্বাস্থ্য ও সুস্থতা', ar: 'الصحة والعافية' },
    summary: {
      en: 'Personal physical history, symptoms, medication logs, and recovery notes.',
      bn: 'ব্যক্তিগত শারীরিক ইতিহাস, উপসর্গ, ওষুধের তালিকা ও সুস্থতার নোট।',
      ar: 'السجل الصحي الشخصي والأعراض والأدوية وملاحظات التعافي.',
    },
    plannedItems: {
      en: ['Illness episodes & dates', 'Self-reported severity', 'Appointments & weight'],
      bn: ['অসুস্থতার সময়কাল', 'নিজের মূল্যায়িত তীব্রতা', 'অ্যাপয়েন্টমেন্ট ও ওজন'],
      ar: ['نوبات المرض والتواريخ', 'الشدة المبلغ عنها ذاتيًا', 'المواعيد والوزن'],
    },
  },
  {
    id: 'nutrition',
    phase: 'Phase 3',
    group: 'wellness',
    iconName: 'utensils',
    title: { en: 'Nutrition', bn: 'পুষ্টি ও খাবার', ar: 'التغذية' },
    summary: {
      en: 'Fast meal logging for breakfast, lunch, dinner, snacks, and water intake.',
      bn: 'সকাল, দুপুর, রাতের খাবার, নাস্তা ও পানির দ্রুত হিসাব।',
      ar: 'تسجيل سريع للوجبات والماء دون إلزام حساب السعرات.',
    },
    plannedItems: {
      en: ['No mandatory calorie tracking', 'Optional photos & portions', 'Yearly meal consistency'],
      bn: ['ক্যালরি হিসাব বাধ্যতামূলক নয়', 'ঐচ্ছিক ছবি ও পরিমাণ', 'বাৎসরিক খাবারের ধারা'],
      ar: ['لا يوجد إلزام للسعرات', 'صور وحصص اختيارية', 'ملخص سنوي للوجبات'],
    },
  },
  {
    id: 'exercise',
    phase: 'Phase 3',
    group: 'wellness',
    iconName: 'activity',
    title: { en: 'Exercise', bn: 'ব্যায়াম ও চলাফেরা', ar: 'التمارين' },
    summary: {
      en: 'Walking, running, gym, home workouts, cycling, stretching, and custom activities.',
      bn: 'হাঁটা, দৌড়ানো, জিম, ঘরের ব্যায়াম, সাইক্লিং ও কাস্টম অ্যাক্টিভিটি।',
      ar: 'المشي والجري والجيم والتمارين المنزلية والأنشطة المخصصة.',
    },
    plannedItems: {
      en: ['Duration & distance', 'Intensity & notes', 'Monthly activity log'],
      bn: ['সময় ও দূরত্ব', 'তীব্রতা ও নোট', 'মাসিক অ্যাক্টিভিটি রিপোর্ট'],
      ar: ['المدة والمسافة', 'الشدة والملاحظات', 'سجل النشاط الشهري'],
    },
  },
  {
    id: 'sleep',
    phase: 'Phase 3',
    group: 'wellness',
    iconName: 'moon',
    title: { en: 'Sleep', bn: 'ঘুম ও বিশ্রাম', ar: 'النوم' },
    summary: {
      en: 'Bedtime, wake time, duration, sleep quality, tiredness, and rest days.',
      bn: 'ঘুমানোর সময়, জাগার সময়, গুণগত মান, ক্লান্তি ও বিশ্রামের দিন।',
      ar: 'وقت النوم والاستيقاظ والمدة وجودة النوم وأيام الراحة.',
    },
    plannedItems: {
      en: ['Nightly duration logs', 'Multi-month trends', 'Optional private records'],
      bn: ['প্রতিদিনের ঘুমের হিসাব', 'মাসভিত্তিক ধারা', 'সম্পূর্ণ ব্যক্তিগত ও ঐচ্ছিক'],
      ar: ['سجلات المدة اليومية', 'اتجاهات طويلة المدى', 'سجلات خاصة واختيارية'],
    },
  },
  {
    id: 'wellbeing',
    phase: 'Phase 3',
    group: 'wellness',
    iconName: 'smile',
    title: { en: 'Mental Wellbeing', bn: 'মানসিক সুস্থতা', ar: 'العافية النفسية' },
    summary: {
      en: 'Optional mood, stress, energy, motivation check-ins with private reflections.',
      bn: 'মনোভাব, চাপ, শক্তি ও প্রেরণার ঐচ্ছিক চেক-ইন এবং ব্যক্তিগত ভাবনা।',
      ar: 'تسجيل اختياري للمزاج والتوتر والطاقة والدافعية مع تأملات خاصة.',
    },
    plannedItems: {
      en: ['No clinical diagnoses', 'Gentle trend summaries', 'Private reflections'],
      bn: ['কোনো রোগ নির্ণয় নয়', 'নিরপেক্ষ ধারার সারসংক্ষেপ', 'ব্যক্তিগত প্রতিফলন'],
      ar: ['بدون تشخيصات طبية', 'ملخصات اتجاه هادئة', 'تأملات خاصة'],
    },
  },
  {
    id: 'tutoring',
    phase: 'Phase 5',
    group: 'work',
    iconName: 'briefcase',
    title: { en: 'Tutoring & Work', bn: 'টিউশনি ও কাজ', ar: 'التدريس والعمل' },
    summary: {
      en: 'Minimal student records, lesson schedules, attendance, homework, and payments.',
      bn: 'শিক্ষার্থীর সংক্ষিপ্ত তথ্য, ক্লাস সময়সূচি, উপস্থিতি, বাড়ির কাজ ও পেমেন্ট।',
      ar: 'بيانات طلاب مبسطة وجداول الحصص والحضور والواجبات والمدفوعات.',
    },
    plannedItems: {
      en: ['Lesson preparation notes', 'Payment records', 'Income summary link'],
      bn: ['ক্লাস প্রস্তুতির নোট', 'পেমেন্ট ইতিহাস', 'আয়ের সারসংক্ষেপ সংযোগ'],
      ar: ['ملاحظات تحضير الدرس', 'سجلات المدفوعات', 'ربط ملخص الدخل'],
    },
  },
  {
    id: 'finance',
    phase: 'Phase 5',
    group: 'work',
    iconName: 'wallet',
    title: { en: 'Finance', bn: 'ব্যক্তিগত অর্থব্যবস্থাপনা', ar: 'المالية الشخصية' },
    summary: {
      en: 'Offline-first manual income, expenses, budgets, savings goals, bills, and shopping.',
      bn: 'অফলাইন-ফার্স্ট আয়, ব্যয়, বাজেট, সঞ্চয় লক্ষ্য, বিল ও বাজার তালিকা।',
      ar: 'دخل ومصروفات وميزانيات وأهداف ادخار وفواتير وقوائم تسوق دون إنترنت.',
    },
    plannedItems: {
      en: ['No bank connection required', 'Monthly & yearly reports', 'Explicit confirmation edits'],
      bn: ['ব্যাংক সংযোগের প্রয়োজন নেই', 'মাসিক ও বার্ষিক প্রতিবেদন', 'নিশ্চিতকরণসহ পরিবর্তন'],
      ar: ['لا يتطلب ربط بنك', 'تقارير شهرية وسنوية', 'تأكيد صريح للتعديلات'],
    },
  },
  {
    id: 'goals',
    phase: 'Phase 5',
    group: 'growth',
    iconName: 'target',
    title: { en: 'Goals', bn: 'লক্ষ্য ও পরিকল্পনা', ar: 'الأهداف' },
    summary: {
      en: 'Short, medium, and long-term goals linked from yearly vision down to daily actions.',
      bn: 'স্বল্প, মধ্যম ও দীর্ঘমেয়াদী লক্ষ্য এবং ধাপে ধাপে প্রতিদিনের কাজের সংযোগ।',
      ar: 'أهداف قصيرة ومتوسطة وطويلة المدى مرتبطة بالخطط اليومية.',
    },
    plannedItems: {
      en: ['Academic & personal paths', 'Quarterly milestones', 'Approval before re-planning'],
      bn: ['একাডেমিক ও ব্যক্তিগত লক্ষ্য', 'ত্রৈমাসিক মাইলফলক', 'অনুমোদনসহ পরিবর্তন'],
      ar: ['مسارات دراسية وشخصية', 'معالم ربع سنوية', 'موافقة قبل التعديل'],
    },
  },
  {
    id: 'habits',
    phase: 'Phase 5',
    group: 'growth',
    iconName: 'repeat',
    title: { en: 'Habits', bn: 'অভ্যাস ও রুটিন', ar: 'العادات' },
    summary: {
      en: 'Flexible custom habits and completion history without shaming missed days.',
      bn: 'নমনীয় কাস্টম অভ্যাস ও সম্পন্ন করার ইতিহাস — কোনো অপরাধবোধের ভাষা নেই।',
      ar: 'عادات مرنة وسجل إنجاز بدون لغة لوم أو عقاب.',
    },
    plannedItems: {
      en: ['Custom recurrence rules', 'Neutral history tracking', 'Pause anytime'],
      bn: ['কাস্টম পুনরাবৃত্তি নিয়ম', 'নিরপেক্ষ ইতিহাস', 'যেকোনো সময় বিরতি'],
      ar: ['قواعد تكرار مخصصة', 'سجل محايد', 'إيقاف مؤقت بأي وقت'],
    },
  },
  {
    id: 'prayer',
    phase: 'Phase 5',
    group: 'growth',
    iconName: 'compass',
    title: { en: 'Prayer', bn: 'নামাজ ও ইবাদত', ar: 'الصلاة' },
    summary: {
      en: 'Five daily prayer times, private check-ins, Hijri calendar, Ramadan & Quran goals.',
      bn: 'পাঁচ ওয়াক্ত নামাজের সময়, ব্যক্তিগত চেক-ইন, হিজরি ক্যালেন্ডার ও রমজান ট্র্যাকিং।',
      ar: 'مواقيت الصلوات الخمس ومتابعة خاصة وتقويم هجري وأهداف رمضان والقرآن.',
    },
    plannedItems: {
      en: ['Configurable calc method', 'No faith score or judgement', 'Optional Adhan reminders'],
      bn: ['হিসাবের পদ্ধতি নির্বাচনযোগ্য', 'কোনো স্কোর বা বিচার নেই', 'ঐচ্ছিক আজান রিমাইন্ডার'],
      ar: ['طريقة حساب قابلة للتخصيص', 'لا توجد درجات أو أحكام', 'تنبيهات أذان اختيارية'],
    },
  },
  {
    id: 'journal',
    phase: 'Phase 5',
    group: 'growth',
    iconName: 'bookOpen',
    title: { en: 'Journal', bn: 'জার্নাল ও প্রতিফলন', ar: 'اليوميات' },
    summary: {
      en: 'Private daily notes, mood-linked reflections, weekly, monthly, and yearly reviews.',
      bn: 'ব্যক্তিগত দৈনিক নোট, মনোভাবভিত্তিক ভাবনা ও সাপ্তাহিক/মাসিক পর্যালোচনা।',
      ar: 'ملاحظات يومية خاصة وتأملات مرتبطة بالمزاج ومراجعات دورية.',
    },
    plannedItems: {
      en: ['Protected private entries', 'Mood context links', 'Annual review templates'],
      bn: ['সুরক্ষিত ব্যক্তিগত এন্ট্রি', 'মনোভাবের সংযোগ', 'বাৎসরিক পর্যালোচনা'],
      ar: ['إدخالات خاصة محمية', 'روابط المزاج', 'قوالب المراجعة السنوية'],
    },
  },
  {
    id: 'analytics',
    phase: 'Phase 6',
    group: 'growth',
    iconName: 'barChart',
    title: { en: 'Progress Analytics', bn: 'অগ্রগতি বিশ্লেষণ', ar: 'تحليلات التقدم' },
    summary: {
      en: 'Independent category reviews across months and years with zero misleading scores.',
      bn: 'কোনো বিভ্রান্তিকর মোট স্কোর ছাড়া প্রতিটি বিভাগের আলাদা মাসিক ও বার্ষিক বিশ্লেষণ।',
      ar: 'تقارير مستقلة لكل فئة عبر الأشهر والسنوات بدون درجة نجاح واحدة مضللة.',
    },
    plannedItems: {
      en: ['Daily to yearly reviews', 'Missing data ≠ failure', 'Unified personal timeline'],
      bn: ['দৈনিক থেকে বার্ষিক পর্যালোচনা', 'অনুপস্থিত তথ্য ব্যর্থতা নয়', 'সমন্বিত ব্যক্তিগত টাইমলাইন'],
      ar: ['مراجعات يومية إلى سنوية', 'غياب البيانات ليس فشلاً', 'خط زمني موحد'],
    },
  },
];

export const ROADMAP_PHASES = [
  { id: '1', label: 'Phase 1', title: 'Foundation & UI', status: 'Done' },
  { id: '2', label: 'Phase 2', title: 'Planner', status: 'Done' },
  { id: '3', label: 'Phase 3', title: 'Health & Wellness', status: 'Done' },
  { id: '4', label: 'Phase 4', title: 'Study', status: 'Done' },
  { id: '5', label: 'Phase 5', title: 'Life Modules', status: 'Done' },
  { id: '6', label: 'Phase 6', title: 'Analytics', status: 'Done' },
  { id: '7', label: 'Phase 7', title: 'Global AI', status: 'Done' },
  { id: '8', label: 'Phase 8', title: 'Settings & Security', status: 'Active' },
  { id: '9', label: 'Phase 9', title: 'Final QA & Release', status: 'Next' },
];
