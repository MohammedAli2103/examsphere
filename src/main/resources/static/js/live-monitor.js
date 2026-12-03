(() => {
    const tableBody = document.getElementById("liveAttemptsBody");
    if (!tableBody) return;

    const examId = tableBody.dataset.examId;

    async function refreshLiveRows() {
        try {
            const res = await fetch(`/faculty/monitoring/${examId}/poll`, {
                headers: { "Accept": "application/json" }
            });
            if (!res.ok) return;
            const json = await res.json();
            const rows = json.data || [];
            if (rows.length === 0) {
                tableBody.innerHTML = '<tr><td colspan="7" class="empty-state">No student attempts yet.</td></tr>';
                return;
            }
            tableBody.innerHTML = rows.map(r => {
                const mins = Math.floor(r.remainingSeconds / 60);
                const secs = r.remainingSeconds % 60;
                const badgeClass = r.status === "IN_PROGRESS" ? "badge-primary"
                    : (r.status === "TERMINATED_BY_POLICY" ? "badge-danger" : "badge-success");
                return `<tr>
                    <td class="mono">${escapeHtml(r.rollNumber)}</td>
                    <td>${escapeHtml(r.studentName)}</td>
                    <td><span class="badge ${badgeClass}">${escapeHtml(r.status)}</span></td>
                    <td class="mono">${mins}m ${secs}s</td>
                    <td class="mono">${r.violationScore}</td>
                    <td>${r.warningCount}</td>
                    <td class="mono">${escapeHtml(r.lastKnownIp || "-")}</td>
                </tr>`;
            }).join("");
        } catch (ignored) {}
    }

    function escapeHtml(text) {
        return String(text ?? "").replace(/[&<>"']/g, ch => ({
            "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
        }[ch]));
    }

    setInterval(refreshLiveRows, 8000);
})();
