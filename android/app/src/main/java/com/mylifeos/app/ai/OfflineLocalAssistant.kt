package com.mylifeos.app.ai

import java.time.LocalDate

/**
 * Deterministic, pure-Kotlin Offline Local AI assistant.
 *
 * Works with zero internet connection and zero downloaded model weights.
 * Supports English, Bengali (বাংলা), and Arabic (العربية) queries, local Room searches,
 * summaries, navigation commands, and validated action proposals.
 * Never fabricates religious texts/rulings, medical advice, or remote Gemini responses.
 */
class OfflineLocalAssistant {

    fun respond(
        prompt: String,
        languageCode: String,
        snapshot: LocalDataSnapshot
    ): AiActionProposal {
        val clean = prompt.trim()
        val normalized = normalizeDigits(clean).lowercase()
        val lang = when (languageCode) {
            "bn", "ar" -> languageCode
            else -> detectScriptLanguage(clean)
        }

        // 1. Delete / wipe requests — ALWAYS strong_confirm, never executed automatically
        if (matchesAny(normalized, DELETE_KEYWORDS)) {
            val target = extractAfterKeywords(clean, DELETE_STRIP_PREFIXES).ifBlank { "selected records" }
            return AiPolicyEngine.enforce(
                AiActionProposal(
                    intent = AiIntent.DATA_DELETE_RECORDS,
                    reply = localized(
                        lang,
                        en = "Offline policy: deletions are never executed automatically. Please confirm carefully if you wish to proceed in the relevant module.",
                        bn = "অফলাইন নীতি: কোনো তথ্য স্বয়ংক্রিয়ভাবে মুছে ফেলা হয় না। অনুগ্রহ করে সংশ্লিষ্ট মডিউল থেকে নিশ্চিত করুন।",
                        ar = "سياسة العمل دون إنترنت: لا يتم حذف السجلات تلقائيًا. يرجى التأكيد يدويًا من القسم المناسب."
                    ),
                    proposedAction = "Review deletion request for: $target",
                    approvalPolicy = AiApprovalPolicy.STRONG_CONFIRM,
                    payload = mapOf("target" to target.take(120)),
                    source = AiSource.OFFLINE_LOCAL
                )
            )
        }

        // 2. Navigation commands
        detectNavigationRoute(normalized)?.let { route ->
            val label = route.replaceFirstChar { it.uppercase() }
            return AiActionProposal(
                intent = AiIntent.APP_NAVIGATE,
                reply = localized(
                    lang,
                    en = "Opening $label.",
                    bn = "$label খোলা হচ্ছে।",
                    ar = "جارٍ فتح $label."
                ),
                proposedAction = "Navigate to $label",
                approvalPolicy = AiApprovalPolicy.LOW_RISK,
                payload = mapOf("route" to route),
                source = AiSource.OFFLINE_LOCAL
            )
        }

        // 3. Action draft proposals (create/log/record/add/save/remind)
        parseWaterAction(normalized, lang)?.let { return it }
        parsePrayerCheckInAction(normalized, lang)?.let { return it }
        parseFinanceAction(clean, normalized, snapshot.currency, lang)?.let { return it }
        parseReminderAction(clean, normalized, snapshot.todayIso, lang)?.let { return it }
        parseStudySessionAction(clean, normalized, lang)?.let { return it }
        parseStudyNoteAction(clean, normalized, lang)?.let { return it }
        parseExerciseAction(normalized, lang)?.let { return it }
        parseMealAction(clean, normalized, lang)?.let { return it }
        parseJournalAction(clean, normalized, lang)?.let { return it }
        parseGoalUpdateAction(clean, normalized, snapshot, lang)?.let { return it }
        parseTaskAction(clean, normalized, snapshot.todayIso, lang)?.let { return it }

        // 4. Local read/search/summary queries against Room snapshot
        if (matchesAny(normalized, WATER_QUERY_KEYWORDS)) {
            return answerWaterToday(snapshot, lang)
        }
        if (matchesAny(normalized, PRAYER_KEYWORDS)) {
            return answerPrayerHistory(snapshot, lang)
        }
        if (matchesAny(normalized, FINANCE_KEYWORDS)) {
            return answerFinanceSummary(snapshot, lang)
        }
        if (matchesAny(normalized, ASSIGNMENT_KEYWORDS)) {
            return answerUnfinishedAssignments(snapshot, lang)
        }
        if (matchesAny(normalized, UPCOMING_EVENT_KEYWORDS)) {
            return answerUpcomingEvents(snapshot, lang)
        }
        if (matchesAny(normalized, STUDY_SUMMARY_KEYWORDS)) {
            return answerStudySummary(snapshot, lang)
        }
        if (matchesAny(normalized, HABIT_KEYWORDS)) {
            return answerHabitProgress(snapshot, lang)
        }
        if (matchesAny(normalized, GOAL_KEYWORDS)) {
            return answerActiveGoals(snapshot, lang)
        }
        if (matchesAny(normalized, NOTE_SEARCH_KEYWORDS)) {
            val query = extractSearchTerm(clean, NOTE_QUERY_STRIP)
            return answerNotesSearch(snapshot, query, lang)
        }
        if (matchesAny(normalized, TASK_KEYWORDS)) {
            val isTodayQuery = matchesAny(normalized, TODAY_KEYWORDS)
            return answerTasksLookup(snapshot, todayOnly = isTodayQuery, lang = lang)
        }
        if (matchesAny(normalized, SEARCH_KEYWORDS)) {
            val query = extractSearchTerm(clean, GENERAL_SEARCH_STRIP)
            return answerGlobalSearch(snapshot, query, lang)
        }

        // 5. Honest offline fallback answer (never pretends Gemini is online)
        return answerOfflineHelp(snapshot, lang)
    }

    // --- Local Query / Summary Handlers ---

    private fun answerTasksLookup(snapshot: LocalDataSnapshot, todayOnly: Boolean, lang: String): AiActionProposal {
        val list = if (todayOnly) {
            snapshot.tasks.filter { it.dateIso == snapshot.todayIso || (!it.done && it.recurrence == "daily") }
        } else {
            snapshot.tasks.filter { !it.done }
        }.sortedWith(compareBy({ it.done }, { it.dateIso }, { it.dueTime ?: "99:99" }))

        val reply = if (list.isEmpty()) {
            localized(
                lang,
                en = if (todayOnly) "You have no tasks scheduled for today (${snapshot.todayIso})." else "You have no open tasks right now.",
                bn = if (todayOnly) "আজকের (${snapshot.todayIso}) কোনো কাজ নির্ধারিত নেই।" else "বর্তমানে কোনো অসমাপ্ত কাজ নেই।",
                ar = if (todayOnly) "لا توجد مهام مجدولة لليوم (${snapshot.todayIso})." else "لا توجد مهام مفتوحة حاليًا."
            )
        } else {
            val header = if (todayOnly) {
                localized(lang, "Today's tasks (${list.size}):", "আজকের কাজ (${list.size}):", "مهام اليوم (${list.size}):")
            } else {
                localized(lang, "Open tasks (${list.size}):", "অসমাপ্ত কাজ (${list.size}):", "المهام المفتوحة (${list.size}):")
            }
            val lines = list.take(8).joinToString("\n") { t ->
                val mark = if (t.done) "✓" else "○"
                val time = t.dueTime?.let { " • $it" }.orEmpty()
                "$mark ${t.title} (${t.dateIso}$time, ${t.priority})"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerUnfinishedAssignments(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val openAcademic = snapshot.academicItems.filter { !it.completed }.sortedBy { it.dueDateIso }
        val reply = if (openAcademic.isEmpty()) {
            localized(
                lang,
                en = "No unfinished assignments or exams found in your local Study records.",
                bn = "আপনার স্টাডি রেকর্ডে কোনো অসমাপ্ত অ্যাসাইনমেন্ট বা পরীক্ষা নেই।",
                ar = "لا توجد واجبات أو اختبارات غير مكتملة في سجلات الدراسة المحلية."
            )
        } else {
            val header = localized(
                lang,
                "Unfinished academic items (${openAcademic.size}):",
                "অসমাপ্ত অ্যাসাইনমেন্ট/পরীক্ষা (${openAcademic.size}):",
                "المهام الدراسية غير المكتملة (${openAcademic.size}):"
            )
            val lines = openAcademic.take(8).joinToString("\n") {
                "• ${it.title} (${it.kind}, due ${it.dueDateIso})"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerUpcomingEvents(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val upcoming = snapshot.tasks.filter {
            !it.done && (it.kind == "appointment" || it.kind == "event" || it.kind == "reminder") &&
                it.dateIso >= snapshot.todayIso
        }.sortedWith(compareBy({ it.dateIso }, { it.dueTime ?: "99:99" }))

        val reply = if (upcoming.isEmpty()) {
            localized(
                lang,
                en = "No upcoming appointments, events, or reminders scheduled.",
                bn = "কোনো আসন্ন অ্যাপয়েন্টমেন্ট, ইভেন্ট বা রিমাইন্ডার নেই।",
                ar = "لا توجد مواعيد أو فعاليات أو تذكيرات قادمة."
            )
        } else {
            val header = localized(
                lang,
                "Upcoming events & reminders (${upcoming.size}):",
                "আসন্ন ইভেন্ট ও রিমাইন্ডার (${upcoming.size}):",
                "الفعاليات والتذكيرات القادمة (${upcoming.size}):"
            )
            val lines = upcoming.take(8).joinToString("\n") {
                "• ${it.title} — ${it.dateIso}${it.dueTime?.let { tm -> " $tm" }.orEmpty()} (${it.kind})"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerNotesSearch(snapshot: LocalDataSnapshot, query: String, lang: String): AiActionProposal {
        val q = query.trim().lowercase()
        val matches = if (q.isEmpty()) {
            snapshot.studyNotes.take(8)
        } else {
            snapshot.studyNotes.filter {
                it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
            }.take(8)
        }
        val reply = if (matches.isEmpty()) {
            localized(
                lang,
                en = if (q.isEmpty()) "You have no saved study notes yet." else "No study notes matched \"$query\".",
                bn = if (q.isEmpty()) "এখনও কোনো স্টাডি নোট সংরক্ষিত নেই।" else "\"$query\" সম্পর্কিত কোনো নোট পাওয়া যায়নি।",
                ar = if (q.isEmpty()) "لا توجد ملاحظات دراسية محفوظة بعد." else "لم يتم العثور على ملاحظات تطابق \"$query\"."
            )
        } else {
            val header = localized(
                lang,
                "Study notes found (${matches.size}):",
                "পাওয়া স্টাডি নোট (${matches.size}):",
                "الملاحظات الدراسية المطابقة (${matches.size}):"
            )
            val lines = matches.joinToString("\n") { n ->
                val snippet = n.content.replace("\n", " ").take(90)
                "• ${n.title}: $snippet"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerGlobalSearch(snapshot: LocalDataSnapshot, query: String, lang: String): AiActionProposal {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return answerOfflineHelp(snapshot, lang)

        val taskHits = snapshot.tasks.filter { it.title.lowercase().contains(q) || it.notes?.lowercase()?.contains(q) == true }.take(4)
        val noteHits = snapshot.studyNotes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(4)
        val readingHits = snapshot.readingItems.filter { it.title.lowercase().contains(q) || it.author?.lowercase()?.contains(q) == true }.take(3)
        val total = taskHits.size + noteHits.size + readingHits.size

        val reply = if (total == 0) {
            localized(
                lang,
                en = "No local tasks, notes, or reading items matched \"$query\".",
                bn = "\"$query\" সম্পর্কিত কোনো কাজ, নোট বা বই পাওয়া যায়নি।",
                ar = "لا توجد نتائج محلية تطابق \"$query\"."
            )
        } else {
            buildString {
                append(localized(lang, "Local matches for \"$query\":", "\"$query\" এর ফলাফল:", "نتائج البحث عن \"$query\":"))
                taskHits.forEach { append("\n• [Task] ${it.title} (${it.dateIso})") }
                noteHits.forEach { append("\n• [Note] ${it.title}") }
                readingHits.forEach { append("\n• [Reading] ${it.title} (${it.currentPage}/${it.totalPages}p)") }
            }
        }
        return answerProposal(reply)
    }

    private fun answerStudySummary(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val today = runCatching { LocalDate.parse(snapshot.todayIso) }.getOrNull() ?: LocalDate.now()
        val weekStart = today.minusDays(6).toString()
        val weekSessions = snapshot.studySessions.filter { it.dateIso in weekStart..snapshot.todayIso }
        val totalMinutes = weekSessions.sumOf { it.durationMinutes }
        val todayMinutes = weekSessions.filter { it.dateIso == snapshot.todayIso }.sumOf { it.durationMinutes }
        val topTopics = weekSessions.groupBy { it.topic }
            .mapValues { (_, items) -> items.sumOf { it.durationMinutes } }
            .entries.sortedByDescending { it.value }
            .take(3)
            .joinToString(", ") { "${it.key} (${it.value}m)" }

        val reply = localized(
            lang,
            en = "Study summary (last 7 days): $totalMinutes min across ${weekSessions.size} session(s). Today: $todayMinutes min." +
                if (topTopics.isNotBlank()) " Top topics: $topTopics." else "",
            bn = "পড়াশোনার সারাংশ (গত ৭ দিন): ${weekSessions.size}টি সেশনে মোট $totalMinutes মিনিট। আজ: $todayMinutes মিনিট।" +
                if (topTopics.isNotBlank()) " প্রধান বিষয়: $topTopics।" else "",
            ar = "ملخص الدراسة (آخر 7 أيام): $totalMinutes دقيقة في ${weekSessions.size} جلسة. اليوم: $todayMinutes دقيقة." +
                if (topTopics.isNotBlank()) " أبرز المواضيع: $topTopics." else ""
        )
        return answerProposal(reply)
    }

    private fun answerFinanceSummary(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val monthPrefix = snapshot.todayIso.take(7)
        val monthTx = snapshot.transactions.filter { it.dateIso.startsWith(monthPrefix) }
        val income = monthTx.filter { it.kind == "income" }.sumOf { it.amount }
        val expense = monthTx.filter { it.kind == "expense" }.sumOf { it.amount }
        val net = income - expense
        val topCategories = monthTx.filter { it.kind == "expense" }
            .groupBy { it.category }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
            .take(3)
            .joinToString(", ") { "${it.key}: ${formatAmount(it.value)}" }

        val reply = localized(
            lang,
            en = "Finance ($monthPrefix): Income ${formatAmount(income)} ${snapshot.currency} • Expenses ${formatAmount(expense)} ${snapshot.currency} • Net ${formatAmount(net)} ${snapshot.currency}." +
                if (topCategories.isNotBlank()) "\nTop expense categories: $topCategories." else "",
            bn = "আর্থিক সারাংশ ($monthPrefix): আয় ${formatAmount(income)} ${snapshot.currency} • খরচ ${formatAmount(expense)} ${snapshot.currency} • নিট ${formatAmount(net)} ${snapshot.currency}।" +
                if (topCategories.isNotBlank()) "\nশীর্ষ খরচের খাত: $topCategories।" else "",
            ar = "ملخص المالية ($monthPrefix): الدخل ${formatAmount(income)} ${snapshot.currency} • المصروفات ${formatAmount(expense)} ${snapshot.currency} • الصافي ${formatAmount(net)} ${snapshot.currency}." +
                if (topCategories.isNotBlank()) "\nأبرز فئات المصروفات: $topCategories." else ""
        )
        return answerProposal(reply)
    }

    private fun answerWaterToday(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val todayLogs = snapshot.waterLogs.filter { it.dateIso == snapshot.todayIso }
        val totalMl = todayLogs.sumOf { it.amountMl }
        val reply = localized(
            lang,
            en = "Water recorded today (${snapshot.todayIso}): $totalMl ml across ${todayLogs.size} entry(ies).",
            bn = "আজ (${snapshot.todayIso}) মোট পানি লগ করা হয়েছে: $totalMl মিলি (${todayLogs.size}টি এন্ট্রি)।",
            ar = "الماء المسجل اليوم (${snapshot.todayIso}): $totalMl مل عبر ${todayLogs.size} سجل."
        )
        return answerProposal(reply)
    }

    private fun answerHabitProgress(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        if (snapshot.habits.isEmpty()) {
            return answerProposal(
                localized(lang, "No habits are configured yet.", "এখনও কোনো অভ্যাস যোগ করা হয়নি।", "لم تتم إضافة عادات بعد.")
            )
        }
        val today = runCatching { LocalDate.parse(snapshot.todayIso) }.getOrNull() ?: LocalDate.now()
        val last7 = (0L..6L).map { today.minusDays(it).toString() }.toSet()
        val lines = snapshot.habits.take(8).joinToString("\n") { h ->
            val dates = h.completedDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val recent = dates.count { it in last7 }
            val todayDone = if (snapshot.todayIso in dates) "✓" else "○"
            "$todayDone ${h.name}: $recent / 7 recent check-ins"
        }
        val header = localized(lang, "Gentle habit progress:", "অভ্যাসের অগ্রগতি:", "تقدم العادات:")
        return answerProposal("$header\n$lines")
    }

    private fun answerActiveGoals(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val active = snapshot.goals.filter { it.progressPct < 100 }
        val reply = if (active.isEmpty()) {
            localized(lang, "No active (incomplete) goals found.", "কোনো চলমান লক্ষ্য নেই।", "لا توجد أهداف نشطة حاليًا.")
        } else {
            val header = localized(
                lang,
                "Active goals (${active.size}):",
                "চলমান লক্ষ্য (${active.size}):",
                "الأهداف النشطة (${active.size}):"
            )
            val lines = active.take(8).joinToString("\n") {
                "• ${it.title} (${it.progressPct}%, ${it.horizon})"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerPrayerHistory(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val grouped = snapshot.prayerLogs.groupBy { it.dateIso }.entries.sortedByDescending { it.key }.take(7)
        val reply = if (grouped.isEmpty()) {
            localized(
                lang,
                en = "No private prayer check-ins recorded yet. You can check in manually in Home or Life.",
                bn = "এখনও কোনো ব্যক্তিগত নামাজের চেক-ইন সংরক্ষিত নেই।",
                ar = "لا توجد تسجيلات صلاة خاصة بعد."
            )
        } else {
            val header = localized(
                lang,
                en = "Recent private prayer check-ins (no faith score):",
                bn = "সাম্প্রতিক ব্যক্তিগত নামাজের চেক-ইন:",
                ar = "سجل الصلاة الخاص الأخير:"
            )
            val lines = grouped.joinToString("\n") { (date, items) ->
                val checked = items.filter { it.checked }.joinToString(", ") {
                    it.prayerKey.replaceFirstChar { c -> c.uppercase() }
                }.ifBlank { "None checked" }
                "• $date: $checked"
            }
            "$header\n$lines"
        }
        return answerProposal(reply)
    }

    private fun answerOfflineHelp(snapshot: LocalDataSnapshot, lang: String): AiActionProposal {
        val openTasks = snapshot.tasks.count { !it.done }
        val waterToday = snapshot.waterLogs.filter { it.dateIso == snapshot.todayIso }.sumOf { it.amountMl }
        val reply = localized(
            lang,
            en = "I'm currently in Offline Local mode (no remote Gemini connection). I can read your local Room data ($openTasks open tasks, $waterToday ml water today) and draft validated actions.\nTry: \"Show my tasks for today\", \"Find my unfinished assignments\", \"Summarize my study sessions this week\", \"Show my expenses this month\", \"Log 250 ml water\", or \"Open Planner\".",
            bn = "আমি বর্তমানে অফলাইন লোকাল মোডে আছি (রিমোট Gemini সংযুক্ত নয়)। আপনার লোকাল ডেটা (${openTasks}টি অসমাপ্ত কাজ, আজ $waterToday মিলি পানি) থেকে তথ্য দিতে এবং কাজের খসড়া তৈরি করতে পারি।\nচেষ্টা করুন: \"আজকের কাজ দেখাও\", \"এই মাসের খরচ দেখাও\", \"২৫০ মিলি পানি লগ করো\", বা \"Planner খোলো\"।",
            ar = "أنا أعمل حاليًا في الوضع المحلي دون إنترنت (غير متصل بـ Gemini). يمكنني قراءة بياناتك المحلية ($openTasks مهام مفتوحة، $waterToday مل ماء اليوم) واقتراح إجراءات.\nجرّب: \"أظهر مهامي اليوم\"، \"ملخص الدراسة هذا الأسبوع\"، \"سجل 250 مل ماء\"، أو \"افتح المخطط\"."
        )
        return answerProposal(reply)
    }

    // --- Action Draft Parsers ---

    private fun parseWaterAction(normalized: String, lang: String): AiActionProposal? {
        val mentionsWater = matchesAny(normalized, listOf("water", "পানি", "ماء"))
        val isWaterAction = matchesAny(normalized, listOf("log", "add", "drink", "drank", "লগ", "যোগ", "খেয়েছি", "سجل", "اشرب", "أضف"))
        val isWaterQuery = matchesAny(normalized, listOf("how much", "show", "total", "summary", "কত", "দেখাও", "সারাংশ", "كم", "أظهر", "ملخص"))
        if (!mentionsWater || !isWaterAction || isWaterQuery) {
            return null
        }
        val ml = Regex("(\\d{2,4})\\s*(?:ml|মিলি|مل)?").find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: if (normalized.contains("liter") || normalized.contains("লিটার") || normalized.contains("لتر")) 1000 else 250
        val safeMl = ml.coerceIn(50, 5000)
        return AiActionProposal(
            intent = AiIntent.NUTRITION_LOG_WATER,
            reply = localized(lang, "Prepared a water log of $safeMl ml.", "$safeMl মিলি পানি লগের খসড়া তৈরি হয়েছে।", "تم تجهيز سجل ماء بمقدار $safeMl مل."),
            proposedAction = "Log $safeMl ml of water for today",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("amountMl" to safeMl.toString()),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parsePrayerCheckInAction(normalized: String, lang: String): AiActionProposal? {
        val prayerKey = when {
            normalized.contains("fajr") || normalized.contains("ফজর") || normalized.contains("الفجر") -> "fajr"
            normalized.contains("dhuhr") || normalized.contains("zuhr") || normalized.contains("যোহর") || normalized.contains("যুহর") || normalized.contains("الظهر") -> "dhuhr"
            normalized.contains("asr") || normalized.contains("আসর") || normalized.contains("العصر") -> "asr"
            normalized.contains("maghrib") || normalized.contains("মাগরিব") || normalized.contains("المغرب") -> "maghrib"
            normalized.contains("isha") || normalized.contains("এশা") || normalized.contains("العشاء") -> "isha"
            else -> return null
        }
        val isAction = matchesAny(normalized, listOf("mark", "check", "log", "done", "prayed", "পড়েছি", "চেক", "লগ", "سجل", "صليت", "حدد"))
        if (!isAction) return null
        val display = prayerKey.replaceFirstChar { it.uppercase() }
        return AiPolicyEngine.enforce(
            AiActionProposal(
                intent = AiIntent.PRAYER_MARK_CHECK_IN,
                reply = localized(
                    lang,
                    "Please confirm before recording your private $display check-in.",
                    "$display নামাজের ব্যক্তিগত চেক-ইন সংরক্ষণের আগে নিশ্চিত করুন।",
                    "يرجى التأكيد قبل تسجيل صلاة $display الخاصة."
                ),
                proposedAction = "Record private check-in for $display",
                approvalPolicy = AiApprovalPolicy.CONFIRM,
                payload = mapOf("prayerKey" to prayerKey),
                source = AiSource.OFFLINE_LOCAL
            )
        )
    }

    private fun parseFinanceAction(clean: String, normalized: String, currency: String, lang: String): AiActionProposal? {
        val isExpense = matchesAny(normalized, listOf("spent", "spend", "expense", "bought", "paid", "খরচ", "কিনলাম", "দিয়েছি", "صرفت", "مصروف", "دفعت"))
        val isIncome = matchesAny(normalized, listOf("earned", "income", "received", "salary", "আয়", "বেতন", "পেয়েছি", "دخل", "راتب", "استلمت"))
        if (!isExpense && !isIncome) return null
        // Avoid matching summary questions like "show my expenses"
        if (matchesAny(normalized, listOf("show", "summary", "how much", "total", "দেখাও", "সারাংশ", "কত", "أظهر", "ملخص", "كم"))) {
            return null
        }
        val amount = Regex("(\\d+(?:\\.\\d{1,2})?)").find(normalized)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            ?: return null
        if (amount <= 0.0) return null
        val kind = if (isIncome && !isExpense) "income" else "expense"
        val description = clean.take(120)
        return AiPolicyEngine.enforce(
            AiActionProposal(
                intent = AiIntent.FINANCE_ADD_TRANSACTION,
                reply = localized(
                    lang,
                    "Prepared a $kind entry of ${formatAmount(amount)} $currency. Confirmation is required for all finance changes.",
                    "${formatAmount(amount)} $currency এর একটি ${if (kind == "income") "আয়" else "খরচ"} এন্ট্রি প্রস্তুত। নিশ্চিত করা বাধ্যতামূলক।",
                    "تم تجهيز عملية ${if (kind == "income") "دخل" else "مصروف"} بقيمة ${formatAmount(amount)} $currency. يتطلب تأكيدًا."
                ),
                proposedAction = "Add $kind: ${formatAmount(amount)} $currency — $description",
                approvalPolicy = AiApprovalPolicy.CONFIRM,
                payload = mapOf(
                    "kind" to kind,
                    "amount" to formatAmount(amount),
                    "category" to if (kind == "income") "General" else "Living",
                    "description" to description
                ),
                source = AiSource.OFFLINE_LOCAL
            )
        )
    }

    private fun parseReminderAction(clean: String, normalized: String, todayIso: String, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("remind me", "add reminder", "set reminder", "রিমাইন্ডার", "মনে করিয়ে", "ذكرني", "تذكير"))) {
            return null
        }
        val time = extractTime(normalized) ?: return null
        val title = extractAfterKeywords(clean, listOf("remind me to", "remind me about", "remind me", "add reminder", "set reminder", "ذكرني بـ", "ذكرني"))
            .replace(Regex("\\bat\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "Reminder" }
        val dateIso = if (normalized.contains("tomorrow") || normalized.contains("আগামীকাল") || normalized.contains("غدا") || normalized.contains("غدًا")) {
            runCatching { LocalDate.parse(todayIso).plusDays(1).toString() }.getOrDefault(todayIso)
        } else todayIso

        return AiActionProposal(
            intent = AiIntent.PLANNER_ADD_REMINDER,
            reply = localized(lang, "Prepared reminder \"$title\" for $dateIso at $time.", "$dateIso তারিখ $time-এ \"$title\" রিমাইন্ডার প্রস্তুত।", "تم تجهيز تذكير \"$title\" بتاريخ $dateIso الساعة $time."),
            proposedAction = "Create reminder: $title on $dateIso at $time",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("title" to title, "date" to dateIso, "dueTime" to time, "category" to "Personal", "priority" to "medium"),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parseStudySessionAction(clean: String, normalized: String, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("studied", "log study", "study session", "পড়েছি", "স্টাডি সেশন", "পড়াশোনা লগ", "درست", "سجل جلسة دراسة"))) {
            return null
        }
        if (matchesAny(normalized, listOf("show", "summary", "summarize", "how much", "total", "দেখাও", "সারাংশ", "কত", "أظهر", "ملخص", "كم"))) {
            return null
        }
        val mins = extractMinutes(normalized) ?: 25
        val topic = extractAfterKeywords(clean, listOf("studied", "log study session", "log study", "study session", "about", "on", "درست"))
            .replace(Regex("\\bfor\\s+\\d+\\s*(?:min|mins|minutes|hour|hours|hr|hrs)\\b", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "General Study" }
        return AiActionProposal(
            intent = AiIntent.STUDY_LOG_SESSION,
            reply = localized(lang, "Prepared study session: \"$topic\" for $mins min.", "স্টাডি সেশন প্রস্তুত: \"$topic\" ($mins মিনিট)।", "تم تجهيز جلسة دراسة: \"$topic\" لمدة $mins دقيقة."),
            proposedAction = "Log study session: $topic ($mins min)",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("topic" to topic.take(100), "durationMinutes" to mins.toString(), "mode" to "focus"),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parseStudyNoteAction(clean: String, normalized: String, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("save note", "save study note", "add note", "নোট সেভ", "নোট রাখো", "احفظ ملاحظة", "أضف ملاحظة"))) {
            return null
        }
        val body = extractAfterKeywords(clean, listOf("save study note", "save note", "add note", "নোট সেভ করো", "নোট সেভ", "احفظ ملاحظة", "أضف ملاحظة"))
            .trim()
        if (body.isBlank()) return null
        val title = body.split(" ").take(5).joinToString(" ").take(60)
        return AiActionProposal(
            intent = AiIntent.STUDY_SAVE_NOTE,
            reply = localized(lang, "Prepared study note \"$title\".", "\"$title\" স্টাডি নোট প্রস্তুত।", "تم تجهيز ملاحظة دراسية \"$title\"."),
            proposedAction = "Save study note: $title",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("title" to title, "content" to body),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parseExerciseAction(normalized: String, lang: String): AiActionProposal? {
        val type = when {
            normalized.contains("walk") || normalized.contains("হাঁটা") || normalized.contains("হাঁটলাম") || normalized.contains("مشي") -> "walking"
            normalized.contains("run") || normalized.contains("দৌড়") || normalized.contains("جري") -> "running"
            normalized.contains("gym") || normalized.contains("জিম") || normalized.contains("نادي") -> "gym"
            normalized.contains("cycling") || normalized.contains("bike") || normalized.contains("সাইকেল") || normalized.contains("دراجة") -> "cycling"
            normalized.contains("stretch") || normalized.contains("স্ট্রেচ") || normalized.contains("تمدد") -> "stretching"
            normalized.contains("workout") || normalized.contains("exercise") || normalized.contains("ব্যায়াম") || normalized.contains("تمرين") -> "home_workout"
            else -> return null
        }
        if (!matchesAny(normalized, listOf("log", "did", "went", "for ", "করলাম", "করেছি", "হাঁটলাম", "سجل", "تمرنت", "مشيت"))) return null
        val mins = extractMinutes(normalized) ?: 20
        return AiActionProposal(
            intent = AiIntent.EXERCISE_LOG_SESSION,
            reply = localized(lang, "Prepared $mins min $type exercise log.", "$mins মিনিটের $type ব্যায়াম লগ প্রস্তুত।", "تم تجهيز سجل تمرين ($type) لمدة $mins دقيقة."),
            proposedAction = "Log exercise: $type ($mins min, moderate)",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("type" to type, "durationMinutes" to mins.toString(), "intensity" to "moderate"),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parseMealAction(clean: String, normalized: String, lang: String): AiActionProposal? {
        val slot = when {
            normalized.contains("breakfast") || normalized.contains("নাস্তা") || normalized.contains("فطور") -> "breakfast"
            normalized.contains("lunch") || normalized.contains("দুপুরের খাবার") || normalized.contains("غداء") -> "lunch"
            normalized.contains("dinner") || normalized.contains("রাতের খাবার") || normalized.contains("عشاء") -> "dinner"
            normalized.contains("snack") || normalized.contains("স্ন্যাকস") || normalized.contains("وجبة خفيفة") -> "snack"
            else -> return null
        }
        if (!matchesAny(normalized, listOf("log", "ate", "had", "add", "খেয়েছি", "লগ", "سجل", "أكلت"))) return null
        return AiActionProposal(
            intent = AiIntent.NUTRITION_LOG_MEAL,
            reply = localized(lang, "Prepared $slot meal entry.", "$slot খাবারের এন্ট্রি প্রস্তুত।", "تم تجهيز سجل وجبة ($slot)."),
            proposedAction = "Log $slot: ${clean.take(100)}",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("slot" to slot, "description" to clean.take(120)),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    private fun parseJournalAction(clean: String, normalized: String, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("save journal", "add journal", "journal entry", "জার্নালে লিখো", "জার্নাল সেভ", "احفظ يومية", "أضف يومية"))) {
            return null
        }
        val body = extractAfterKeywords(clean, listOf("save journal entry", "add journal entry", "save journal", "add journal", "journal entry", "احفظ يومية", "أضف يومية")).trim()
        if (body.isBlank()) return null
        val title = body.split(" ").take(5).joinToString(" ").take(60)
        return AiPolicyEngine.enforce(
            AiActionProposal(
                intent = AiIntent.JOURNAL_ADD_ENTRY,
                reply = localized(
                    lang,
                    "Please approve before saving this private journal entry.",
                    "এই ব্যক্তিগত জার্নাল এন্ট্রি সংরক্ষণের আগে অনুমোদন দিন।",
                    "يرجى الموافقة قبل حفظ هذه اليومية الخاصة."
                ),
                proposedAction = "Save private journal entry: $title",
                approvalPolicy = AiApprovalPolicy.CONFIRM,
                payload = mapOf("kind" to "daily", "title" to title, "body" to body),
                source = AiSource.OFFLINE_LOCAL
            )
        )
    }

    private fun parseGoalUpdateAction(clean: String, normalized: String, snapshot: LocalDataSnapshot, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("update goal", "set goal", "goal progress", "লক্ষ্য আপডেট", "تحديث الهدف"))) return null
        val pct = Regex("(\\d{1,3})\\s*%").find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: return null
        val safePct = pct.coerceIn(0, 100)
        val matchedGoal = snapshot.goals.firstOrNull { normalized.contains(it.title.lowercase()) }
        val title = matchedGoal?.title
            ?: extractAfterKeywords(clean, listOf("update goal", "set goal", "goal progress", "লক্ষ্য আপডেট", "تحديث الهدف"))
                .replace(Regex("\\bto\\s+\\d{1,3}%?", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { return null }

        return AiPolicyEngine.enforce(
            AiActionProposal(
                intent = AiIntent.GOAL_UPDATE_PROGRESS,
                reply = localized(
                    lang,
                    "Prepared goal update: \"$title\" → $safePct%. Please confirm.",
                    "লক্ষ্য আপডেট প্রস্তুত: \"$title\" → $safePct%। নিশ্চিত করুন।",
                    "تم تجهيز تحديث الهدف: \"$title\" إلى $safePct%. يرجى التأكيد."
                ),
                proposedAction = "Update goal '$title' progress to $safePct%",
                approvalPolicy = AiApprovalPolicy.CONFIRM,
                payload = mapOf("title" to title, "progressPct" to safePct.toString()),
                source = AiSource.OFFLINE_LOCAL
            )
        )
    }

    private fun parseTaskAction(clean: String, normalized: String, todayIso: String, lang: String): AiActionProposal? {
        if (!matchesAny(normalized, listOf("add task", "create task", "new task", "কাজ যোগ", "নতুন কাজ", "أضف مهمة", "مهمة جديدة"))) {
            return null
        }
        val title = extractAfterKeywords(clean, listOf("add task", "create task", "new task", "কাজ যোগ করো", "কাজ যোগ", "নতুন কাজ", "أضف مهمة", "مهمة جديدة")).trim()
        if (title.isBlank()) return null
        val dateIso = if (normalized.contains("tomorrow") || normalized.contains("আগামীকাল") || normalized.contains("غدا") || normalized.contains("غدًا")) {
            runCatching { LocalDate.parse(todayIso).plusDays(1).toString() }.getOrDefault(todayIso)
        } else todayIso
        return AiActionProposal(
            intent = AiIntent.PLANNER_ADD_TASK,
            reply = localized(lang, "Prepared new task \"$title\" for $dateIso.", "$dateIso তারিখের জন্য \"$title\" কাজ প্রস্তুত।", "تم تجهيز مهمة جديدة \"$title\" بتاريخ $dateIso."),
            proposedAction = "Create task: $title ($dateIso)",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("title" to title, "date" to dateIso, "category" to "Personal", "priority" to "medium", "kind" to "task"),
            source = AiSource.OFFLINE_LOCAL
        )
    }

    // --- Helper Utilities ---

    private fun detectNavigationRoute(normalized: String): String? {
        val isNav = matchesAny(normalized, listOf("open", "go to", "navigate", "খোলো", "যাও", "افتح", "انتقل"))
        if (!isNav) return null
        return when {
            matchesAny(normalized, listOf("planner", "প্ল্যানার", "المخطط")) -> "planner"
            matchesAny(normalized, listOf("study", "স্টাডি", "পড়াশোনা", "الدراسة")) -> "study"
            matchesAny(normalized, listOf("analytics", "progress", "অ্যানালিটিক্স", "التحليلات")) -> "analytics"
            matchesAny(normalized, listOf("settings", "সেটিংস", "الإعدادات")) -> "settings"
            matchesAny(normalized, listOf("life", "health", "finance", "লাইফ", "স্বাস্থ্য", "الحياة", "المالية")) -> "life"
            matchesAny(normalized, listOf("home", "dashboard", "হোম", "ড্যাশবোর্ড", "الرئيسية")) -> "home"
            else -> null
        }
    }

    private fun extractMinutes(normalized: String): Int? {
        Regex("(\\d{1,3})\\s*(?:min|mins|minute|minutes|মিনিট|دقيقة|دقائق)").find(normalized)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it.coerceIn(1, 600) }
        Regex("(\\d{1,2})\\s*(?:hr|hrs|hour|hours|ঘণ্টা|ঘন্টা|ساعة|ساعات)").find(normalized)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return (it * 60).coerceIn(1, 600) }
        return null
    }

    private fun extractTime(normalized: String): String? {
        val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(normalized) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val min = match.groupValues[2].toIntOrNull() ?: 0
        val mer = match.groupValues[3]
        if (mer == "pm" && hour in 1..11) hour += 12
        if (mer == "am" && hour == 12) hour = 0
        if (hour !in 0..23 || min !in 0..59) return null
        return "%02d:%02d".format(hour, min)
    }

    private fun extractAfterKeywords(original: String, prefixes: List<String>): String {
        val lower = original.lowercase()
        for (prefix in prefixes) {
            val idx = lower.indexOf(prefix.lowercase())
            if (idx >= 0) {
                return original.substring(idx + prefix.length).trim(' ', ':', '-', ',', '.')
            }
        }
        return original.trim()
    }

    private fun extractSearchTerm(original: String, stripWords: List<String>): String {
        var result = original
        stripWords.forEach { w ->
            result = result.replace(Regex(Regex.escape(w), RegexOption.IGNORE_CASE), " ")
        }
        return result.replace(Regex("\\s+"), " ").trim(' ', '?', '.', '।', '؟', '"', '\'')
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append((ch - '০' + '0'.code).toChar())
                in '٠'..'٩' -> sb.append((ch - '٠' + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun detectScriptLanguage(text: String): String = when {
        text.any { it in '\u0980'..'\u09FF' } -> "bn"
        text.any { it in '\u0600'..'\u06FF' } -> "ar"
        else -> "en"
    }

    private fun matchesAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    private fun formatAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(value)

    private fun localized(lang: String, en: String, bn: String, ar: String): String = when (lang) {
        "bn" -> bn
        "ar" -> ar
        else -> en
    }

    private fun answerProposal(reply: String): AiActionProposal = AiActionProposal(
        intent = AiIntent.ASSISTANT_ANSWER,
        reply = reply,
        proposedAction = "",
        approvalPolicy = AiApprovalPolicy.LOW_RISK,
        payload = emptyMap(),
        source = AiSource.OFFLINE_LOCAL
    )

    companion object {
        private val DELETE_KEYWORDS = listOf("delete", "remove", "erase", "wipe", "clear all", "মুছে", "ডিলিট", "حذف", "امسح")
        private val DELETE_STRIP_PREFIXES = listOf("delete all", "delete my", "delete", "remove", "wipe", "erase", "মুছে ফেলো", "حذف")
        private val TODAY_KEYWORDS = listOf("today", "আজ", "আজকের", "اليوم")
        private val TASK_KEYWORDS = listOf("task", "tasks", "todo", "schedule", "কাজ", "তালিকা", "مهام", "مهمة", "جدول")
        private val ASSIGNMENT_KEYWORDS = listOf("assignment", "exam", "unfinished", "homework", "অ্যাসাইনমেন্ট", "পরীক্ষা", "অসমাপ্ত", "واجب", "اختبار", "امتحان")
        private val UPCOMING_EVENT_KEYWORDS = listOf("upcoming", "event", "events", "appointment", "আসন্ন", "ইভেন্ট", "অ্যাপয়েন্টমেন্ট", "قادم", "موعد", "فعاليات")
        private val NOTE_SEARCH_KEYWORDS = listOf("study note", "notes about", "my notes", "নোট", "ملاحظات")
        private val STUDY_SUMMARY_KEYWORDS = listOf("study session", "study summary", "summarize my study", "পড়াশোনা", "স্টাডি", "ملخص الدراسة", "جلسات الدراسة")
        private val FINANCE_KEYWORDS = listOf("expense", "expenses", "income", "budget", "finance", "spending", "খরচ", "আয়", "হিসাব", "مصروف", "مصروفات", "دخل", "مالية")
        private val WATER_QUERY_KEYWORDS = listOf("water", "hydration", "পানি", "ماء")
        private val HABIT_KEYWORDS = listOf("habit", "habits", "অভ্যাস", "عادة", "عادات")
        private val GOAL_KEYWORDS = listOf("goal", "goals", "লক্ষ্য", "هدف", "أهداف")
        private val PRAYER_KEYWORDS = listOf("prayer", "salah", "namaz", "নামাজ", "নামায", "সালাত", "صلاة", "الصلاة")
        private val SEARCH_KEYWORDS = listOf("search", "find", "lookup", "খুঁজো", "খুঁজে", "ابحث")
        private val NOTE_QUERY_STRIP = listOf("search", "find", "show", "my", "study", "notes", "note", "about", "for", "খুঁজো", "নোট", "সম্পর্কে", "ابحث", "عن", "ملاحظات")
        private val GENERAL_SEARCH_STRIP = listOf("search", "find", "lookup", "my", "for", "about", "খুঁজো", "খুঁজে", "ابحث", "عن")
    }
}
