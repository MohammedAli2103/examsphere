package com.examsphere.modules.examsecurity.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "security_policies")
public class SecurityPolicy extends AuditableEntity {

    @Column(name = "policy_name", nullable = false, unique = true, length = 120)
    private String policyName;

    @Column(name = "warning_threshold", nullable = false)
    private int warningThreshold = 3;

    @Column(name = "auto_submit_threshold", nullable = false)
    private int autoSubmitThreshold = 8;

    @Column(name = "enforce_fullscreen", nullable = false)
    private boolean enforceFullscreen = true;

    @Column(name = "track_tab_switch", nullable = false)
    private boolean trackTabSwitch = true;

    @Column(name = "track_focus_loss", nullable = false)
    private boolean trackFocusLoss = true;

    @Column(name = "track_copy_paste", nullable = false)
    private boolean trackCopyPaste = true;

    @Column(name = "track_devtools_signals", nullable = false)
    private boolean trackDevToolsSignals = true;

    @Column(name = "detect_rapid_answering", nullable = false)
    private boolean detectRapidAnswering = true;

    @Column(name = "min_answer_interval_ms", nullable = false)
    private long minAnswerIntervalMs = 1200L;

    @Column(name = "heartbeat_interval_sec", nullable = false)
    private int heartbeatIntervalSec = 15;

    @Column(name = "ip_change_alert", nullable = false)
    private boolean ipChangeAlert = true;

    @Column(name = "institutional_default", nullable = false)
    private boolean institutionalDefault = false;

    protected SecurityPolicy() {
    }

    public SecurityPolicy(String policyName,
                          int warningThreshold,
                          int autoSubmitThreshold,
                          boolean enforceFullscreen,
                          boolean trackTabSwitch,
                          boolean trackFocusLoss,
                          boolean trackCopyPaste,
                          boolean trackDevToolsSignals,
                          boolean detectRapidAnswering,
                          long minAnswerIntervalMs,
                          int heartbeatIntervalSec,
                          boolean ipChangeAlert,
                          boolean institutionalDefault) {
        this.policyName = policyName.trim();
        this.warningThreshold = warningThreshold;
        this.autoSubmitThreshold = autoSubmitThreshold;
        this.enforceFullscreen = enforceFullscreen;
        this.trackTabSwitch = trackTabSwitch;
        this.trackFocusLoss = trackFocusLoss;
        this.trackCopyPaste = trackCopyPaste;
        this.trackDevToolsSignals = trackDevToolsSignals;
        this.detectRapidAnswering = detectRapidAnswering;
        this.minAnswerIntervalMs = minAnswerIntervalMs;
        this.heartbeatIntervalSec = heartbeatIntervalSec;
        this.ipChangeAlert = ipChangeAlert;
        this.institutionalDefault = institutionalDefault;
    }

    public String getPolicyName() { return policyName; }
    public int getWarningThreshold() { return warningThreshold; }
    public int getAutoSubmitThreshold() { return autoSubmitThreshold; }
    public boolean isEnforceFullscreen() { return enforceFullscreen; }
    public boolean isTrackTabSwitch() { return trackTabSwitch; }
    public boolean isTrackFocusLoss() { return trackFocusLoss; }
    public boolean isTrackCopyPaste() { return trackCopyPaste; }
    public boolean isTrackDevToolsSignals() { return trackDevToolsSignals; }
    public boolean isDetectRapidAnswering() { return detectRapidAnswering; }
    public long getMinAnswerIntervalMs() { return minAnswerIntervalMs; }
    public int getHeartbeatIntervalSec() { return heartbeatIntervalSec; }
    public boolean isIpChangeAlert() { return ipChangeAlert; }
    public boolean isInstitutionalDefault() { return institutionalDefault; }
    public void setInstitutionalDefault(boolean institutionalDefault) { this.institutionalDefault = institutionalDefault; }
}
