(() => {
    const root = document.getElementById("examRunnerRoot");
    if (!root) return;

    const attemptId = root.dataset.attemptId;
    const totalQuestions = parseInt(root.dataset.totalQuestions || "0", 10);
    let remainingSeconds = parseInt(root.dataset.remainingSeconds || "0", 10);
    const heartbeatIntervalSec = parseInt(root.dataset.heartbeatSec || "15", 10);
    const enforceFullscreen = root.dataset.enforceFullscreen === "true";
    const trackTabSwitch = root.dataset.trackTabSwitch === "true";
    const trackFocusLoss = root.dataset.trackFocusLoss === "true";
    const trackCopyPaste = root.dataset.trackCopyPaste === "true";
    const trackDevTools = root.dataset.trackDevtools === "true";

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    const timerEl = document.getElementById("examTimer");
    const saveStatusEl = document.getElementById("saveStatusBadge");
    const securityBannerEl = document.getElementById("securityWarningBanner");
    const networkBannerEl = document.getElementById("networkStatusBanner");
    const submitForm = document.getElementById("finalSubmitForm");
    const pendingStorageKey = "examsphere_pending_" + attemptId;

    let currentIndex = 0;
    let isSubmitting = false;

    function authHeaders() {
        const headers = { "Content-Type": "application/json" };
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }
        return headers;
    }

    function showQuestion(index) {
        if (index < 0 || index >= totalQuestions) return;
        currentIndex = index;
        document.querySelectorAll(".question-panel").forEach((panel, i) => {
            panel.style.display = i === index ? "block" : "none";
        });
        document.querySelectorAll(".palette-btn").forEach((btn, i) => {
            btn.classList.toggle("active-question", i === index);
        });
        const prevBtn = document.getElementById("prevQuestionBtn");
        const nextBtn = document.getElementById("nextQuestionBtn");
        if (prevBtn) prevBtn.disabled = index === 0;
        if (nextBtn) nextBtn.disabled = index === totalQuestions - 1;
    }

    function collectQuestionPayload(panel) {
        const questionId = Number(panel.dataset.questionId);
        const qType = panel.dataset.questionType;
        const reviewCheck = panel.querySelector(".review-checkbox");
        const markedForReview = reviewCheck ? reviewCheck.checked : false;
        let selectedOptionIds = [];
        let descriptiveText = null;

        if (qType === "DESCRIPTIVE") {
            const textarea = panel.querySelector(".descriptive-input");
            descriptiveText = textarea ? textarea.value : "";
        } else {
            panel.querySelectorAll(".option-input:checked").forEach(input => {
                selectedOptionIds.push(Number(input.value));
            });
        }
        return { questionId, selectedOptionIds, descriptiveText, markedForReview };
    }

    function updatePaletteIndicator(index, payload) {
        const btn = document.querySelector(`.palette-btn[data-index="${index}"]`);
        if (!btn) return;
        const hasAnswer = (payload.selectedOptionIds && payload.selectedOptionIds.length > 0)
            || (payload.descriptiveText && payload.descriptiveText.trim().length > 0);
        btn.classList.toggle("answered", !!hasAnswer);
        btn.classList.toggle("review", !!payload.markedForReview);
    }

    function queueOfflineDraft(payload) {
        try {
            const existing = JSON.parse(localStorage.getItem(pendingStorageKey) || "{}");
            existing[payload.questionId] = payload;
            localStorage.setItem(pendingStorageKey, JSON.stringify(existing));
        } catch (ignored) {}
    }

    async function flushOfflineDrafts() {
        try {
            const existing = JSON.parse(localStorage.getItem(pendingStorageKey) || "{}");
            const entries = Object.values(existing);
            if (entries.length === 0) return;
            for (const payload of entries) {
                const ok = await postAnswer(payload, false);
                if (ok) {
                    delete existing[payload.questionId];
                }
            }
            localStorage.setItem(pendingStorageKey, JSON.stringify(existing));
        } catch (ignored) {}
    }

    async function postAnswer(payload, queueOnFail = true) {
        if (saveStatusEl) saveStatusEl.textContent = "Saving...";
        try {
            const res = await fetch(`/api/student/exam-attempts/${attemptId}/answers`, {
                method: "POST",
                headers: authHeaders(),
                body: JSON.stringify(payload)
            });
            if (!res.ok) {
                if (res.status === 410 && submitForm && !isSubmitting) {
                    isSubmitting = true;
                    submitForm.submit();
                }
                if (queueOnFail) queueOfflineDraft(payload);
                if (saveStatusEl) saveStatusEl.textContent = "Save delayed (buffered)";
                return false;
            }
            if (networkBannerEl) networkBannerEl.style.display = "none";
            if (saveStatusEl) saveStatusEl.textContent = "Saved at " + new Date().toLocaleTimeString();
            return true;
        } catch (err) {
            if (queueOnFail) queueOfflineDraft(payload);
            if (networkBannerEl) {
                networkBannerEl.style.display = "block";
            }
            if (saveStatusEl) saveStatusEl.textContent = "Offline draft buffered";
            return false;
        }
    }

    async function sendSecuritySignal(eventType, details) {
        if (isSubmitting) return;
        try {
            const res = await fetch(`/api/student/exam-attempts/${attemptId}/security-events`, {
                method: "POST",
                headers: authHeaders(),
                body: JSON.stringify({
                    eventType,
                    clientTimestamp: new Date().toISOString(),
                    details: details || ""
                })
            });
            if (!res.ok) return;
            const json = await res.json();
            const data = json.data;
            if (!data) return;

            if (data.warningIssued && securityBannerEl) {
                securityBannerEl.style.display = "block";
                securityBannerEl.textContent = data.message;
            }
            if (data.autoSubmitted && !isSubmitting) {
                isSubmitting = true;
                window.location.href = "/student/exams";
            }
        } catch (ignored) {
            // Network drop during heartbeat/telemetry is handled non-punitively on reconnect.
        }
    }

    // Bind navigation & autosave
    document.querySelectorAll(".palette-btn").forEach(btn => {
        btn.addEventListener("click", () => showQuestion(Number(btn.dataset.index)));
    });
    document.getElementById("prevQuestionBtn")?.addEventListener("click", () => showQuestion(currentIndex - 1));
    document.getElementById("nextQuestionBtn")?.addEventListener("click", () => showQuestion(currentIndex + 1));

    let debounceTimer = null;
    document.querySelectorAll(".question-panel").forEach((panel, idx) => {
        const triggerSave = (immediate) => {
            const payload = collectQuestionPayload(panel);
            updatePaletteIndicator(idx, payload);
            if (immediate) {
                postAnswer(payload);
            } else {
                clearTimeout(debounceTimer);
                debounceTimer = setTimeout(() => postAnswer(payload), 650);
            }
        };

        panel.querySelectorAll(".option-input, .review-checkbox").forEach(el => {
            el.addEventListener("change", () => triggerSave(true));
        });
        panel.querySelectorAll(".descriptive-input").forEach(el => {
            el.addEventListener("input", () => triggerSave(false));
        });
        panel.querySelector(".save-current-btn")?.addEventListener("click", () => triggerSave(true));
    });

    // Server-synced countdown timer
    function renderTimer() {
        if (!timerEl) return;
        const hrs = Math.floor(remainingSeconds / 3600);
        const mins = Math.floor((remainingSeconds % 3600) / 60);
        const secs = remainingSeconds % 60;
        timerEl.textContent = [hrs, mins, secs].map(v => String(v).padStart(2, "0")).join(":");
        if (remainingSeconds <= 120) {
            timerEl.classList.add("timer-urgent");
        }
    }

    renderTimer();
    setInterval(() => {
        if (remainingSeconds > 0) {
            remainingSeconds--;
            renderTimer();
        } else if (!isSubmitting && submitForm) {
            isSubmitting = true;
            submitForm.submit();
        }
    }, 1000);

    // Heartbeat & offline recovery
    setInterval(() => {
        flushOfflineDrafts();
        sendSecuritySignal("HEARTBEAT", "periodic");
    }, Math.max(5, heartbeatIntervalSec) * 1000);

    window.addEventListener("online", () => {
        if (networkBannerEl) networkBannerEl.style.display = "none";
        flushOfflineDrafts();
        sendSecuritySignal("HEARTBEAT_RESTORED", "Browser regained connectivity");
    });

    // Security signal listeners
    if (trackTabSwitch) {
        document.addEventListener("visibilitychange", () => {
            if (document.hidden) {
                sendSecuritySignal("TAB_SWITCH", "Document became hidden");
            }
        });
    }
    if (trackFocusLoss) {
        window.addEventListener("blur", () => {
            sendSecuritySignal("FOCUS_LOSS", "Window lost focus");
        });
    }
    if (enforceFullscreen) {
        document.getElementById("enterFullscreenBtn")?.addEventListener("click", () => {
            document.documentElement.requestFullscreen?.().catch(() => {});
        });
        document.addEventListener("fullscreenchange", () => {
            if (!document.fullscreenElement) {
                sendSecuritySignal("FULLSCREEN_EXIT", "Exited fullscreen mode");
            }
        });
    }
    if (trackCopyPaste) {
        document.addEventListener("copy", () => sendSecuritySignal("COPY_ATTEMPT", "Copy triggered"));
        document.addEventListener("paste", () => sendSecuritySignal("PASTE_ATTEMPT", "Paste triggered"));
    }
    if (trackDevTools) {
        document.addEventListener("keydown", (e) => {
            if (e.key === "F12" || (e.ctrlKey && e.shiftKey && ["I", "J", "C"].includes(e.key.toUpperCase()))) {
                sendSecuritySignal("DEVTOOLS_SIGNAL", "Developer tools shortcut pressed");
            }
        });
    }

    submitForm?.addEventListener("submit", () => {
        isSubmitting = true;
        localStorage.removeItem(pendingStorageKey);
    });

    showQuestion(0);
})();
