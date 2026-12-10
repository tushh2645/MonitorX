import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  Activity,
  Server,
  AlertTriangle,
  ShieldAlert,
  Sparkles,
  RefreshCw,
  Clock,
  Users,
  Network,
  ShieldCheck,
  Bell,
  CheckCircle,
  AlertCircle,
} from "lucide-react";

import "./LiveIntelligencePanel.css";

const API_BASE = API_BASE_URL;

function LiveIntelligencePanel() {
  const [backendStatus, setBackendStatus] = useState("Checking");
  const [databaseStatus, setDatabaseStatus] = useState("Checking");

  const [apis, setApis] = useState([]);
  const [failures, setFailures] = useState([]);
  const [alerts, setAlerts] = useState([]);

  const [breakingChanges, setBreakingChanges] = useState(0);
  const [dependencies, setDependencies] = useState([]);
  const [impacts, setImpacts] = useState([]);

  const [loading, setLoading] = useState(false);

  const fetchLiveData = async () => {
    setLoading(true);

    try {
      // 1. Backend and Database Health
      try {
        const statusResponse = await axios.get(`${API_BASE}/status`);

        setBackendStatus(
          statusResponse.data.backend === "UP" ? "Online" : "Offline"
        );

        setDatabaseStatus(
          statusResponse.data.database === "UP" ? "Reachable" : "Offline"
        );
      } catch (error) {
        console.error("Health Check Error:", error);
        setBackendStatus("Offline");
        setDatabaseStatus("Unknown");
      }

      // 2. Fetch APIs, Failures, Dependencies and Alerts
      const results = await Promise.allSettled([
        axios.get(`${API_BASE}/monitored`),
        axios.get(`${API_BASE}/dashboard/recent-failures`),
        axios.get(`${API_BASE}/dependencies`),
        axios.get(`${API_BASE}/alerts`),
      ]);

      let apiList = [];

      if (results[0].status === "fulfilled") {
        apiList = Array.isArray(results[0].value.data)
          ? results[0].value.data
          : [];

        setApis(apiList);
      } else {
        console.error("Monitored APIs Error:", results[0].reason);
      }

      if (results[1].status === "fulfilled") {
        setFailures(
          Array.isArray(results[1].value.data)
            ? results[1].value.data
            : []
        );
      } else {
        console.error("Recent Failures Error:", results[1].reason);
      }

      if (results[2].status === "fulfilled") {
        setDependencies(
          Array.isArray(results[2].value.data)
            ? results[2].value.data
            : []
        );
      } else {
        console.error("Dependencies Error:", results[2].reason);
      }

      if (results[3].status === "fulfilled") {
        setAlerts(
          Array.isArray(results[3].value.data)
            ? results[3].value.data
            : []
        );
      } else {
        console.error("Actual Alerts Error:", results[3].reason);
      }

      // 3. Latest Schema Changes and Impact Analysis
      const analysisResults = await Promise.allSettled(
        apiList.map(async (api) => {
          const [schemaResponse, impactResponse] =
            await Promise.allSettled([
              axios.get(
                `${API_BASE}/schema/latest-changes/${api.id}`
              ),
              axios.get(`${API_BASE}/impact/api/${api.id}`),
            ]);

          return {
            breakingCount:
              schemaResponse.status === "fulfilled" &&
              Array.isArray(schemaResponse.value.data)
                ? schemaResponse.value.data.filter(
                    (change) => change.breakingChange
                  ).length
                : 0,

            impacts:
              impactResponse.status === "fulfilled" &&
              Array.isArray(impactResponse.value.data)
                ? impactResponse.value.data
                : [],
          };
        })
      );

      const validResults = analysisResults
        .filter((result) => result.status === "fulfilled")
        .map((result) => result.value);

      const totalBreakingChanges = validResults.reduce(
        (total, result) => total + result.breakingCount,
        0
      );

      const allImpacts = validResults.flatMap(
        (result) => result.impacts
      );

      setBreakingChanges(totalBreakingChanges);
      setImpacts(allImpacts);

      console.log("Live Intelligence Data Updated");
    } catch (error) {
      console.error("Live Intelligence Error:", error);
    } finally {
      setLoading(false);
    }
  };

  // 4. Auto Refresh
  useEffect(() => {
    fetchLiveData();

    const interval = setInterval(fetchLiveData, 30000);

    return () => clearInterval(interval);
  }, []);

  // 5. API Activity
  const onlineApis = apis.filter(
    (api) => api.status === "UP"
  ).length;

  const downApis = apis.filter(
    (api) => api.status === "DOWN"
  ).length;

  const issueApis = apis.filter(
    (api) => ["ERROR", "TIMEOUT"].includes(api.status)
  ).length;

  // 6. Consumer Impact
  const impactedRecords = impacts.filter(
    (item) => item.impactStatus === "IMPACTED"
  );

  const impactedApplications = new Set(
    impactedRecords.map((item) => item.consumerApplicationId)
  ).size;

  const highRisk = new Set(
    impactedRecords
      .filter((item) => item.criticality === "HIGH")
      .map((item) => item.consumerApplicationId)
  ).size;

  const mediumRisk = new Set(
    impactedRecords
      .filter((item) => item.criticality === "MEDIUM")
      .map((item) => item.consumerApplicationId)
  ).size;

  const lowRisk = new Set(
    impactedRecords
      .filter((item) => item.criticality === "LOW")
      .map((item) => item.consumerApplicationId)
  ).size;

  // 7. Risk Notification Engine
  const riskNotifications = [];

  if (backendStatus === "Offline") {
    riskNotifications.push({
      id: "backend",
      level: "CRITICAL",
      title: "Backend Server Offline",
      message: "MonitorX backend is not responding.",
    });
  }

  if (databaseStatus === "Offline") {
    riskNotifications.push({
      id: "database",
      level: "CRITICAL",
      title: "Database Connection Failed",
      message: "MySQL database is currently unreachable.",
    });
  }

  if (downApis > 0) {
    riskNotifications.push({
      id: "api-down",
      level: "CRITICAL",
      title: "API Downtime Detected",
      message: `${downApis} monitored API(s) are currently DOWN.`,
    });
  }

  if (highRisk > 0) {
    riskNotifications.push({
      id: "high-impact",
      level: "CRITICAL",
      title: "High-Risk Consumer Impact",
      message: `${highRisk} consumer application(s) have high-risk impacts.`,
    });
  }

  if (breakingChanges > 0) {
    riskNotifications.push({
      id: "breaking",
      level: "HIGH",
      title: "Breaking Schema Changes",
      message: `${breakingChanges} breaking schema change(s) detected. Review affected consumers.`,
    });
  }

  if (issueApis > 0) {
    riskNotifications.push({
      id: "api-issues",
      level: "HIGH",
      title: "API Monitoring Issues",
      message: `${issueApis} monitored API(s) have ERROR or TIMEOUT status.`,
    });
  }

  if (failures.length > 0) {
    riskNotifications.push({
      id: "failures",
      level: "MEDIUM",
      title: "Recent API Failures",
      message: `${failures.length} currently failing API record(s) found.`,
    });
  }

  if (mediumRisk > 0) {
    riskNotifications.push({
      id: "medium-impact",
      level: "MEDIUM",
      title: "Medium-Risk Consumer Impact",
      message: `${mediumRisk} consumer application(s) have medium-risk impacts.`,
    });
  }

  if (riskNotifications.length === 0) {
    riskNotifications.push({
      id: "safe",
      level: "SAFE",
      title: "All Systems Healthy",
      message: "No active risks detected from the latest monitoring data.",
    });
  }

  const criticalCount = riskNotifications.filter(
    (item) => item.level === "CRITICAL"
  ).length;

  const highCount = riskNotifications.filter(
    (item) => item.level === "HIGH"
  ).length;

  const mediumCount = riskNotifications.filter(
    (item) => item.level === "MEDIUM"
  ).length;

  // 8. Actual Alert Counts
  const activeAlerts = alerts.filter(
    (alert) => alert.status === "ACTIVE"
  ).length;

  const acknowledgedAlerts = alerts.filter(
    (alert) => alert.status === "ACKNOWLEDGED"
  ).length;

  const resolvedAlerts = alerts.filter(
    (alert) => alert.status === "RESOLVED"
  ).length;

  const getAlertSeverityClass = (severity) => {
    return `alert-severity-${severity?.toLowerCase() || "low"}`;
  };

  const getAlertStatusClass = (status) => {
    return `alert-status-${status?.toLowerCase() || "active"}`;
  };

  const getAlertTypeLabel = (type) => {
    const labels = {
      API_DOWN: "API DOWN",
      API_TIMEOUT: "API TIMEOUT",
      API_ERROR: "API ERROR",
      API_RECOVERED: "API RECOVERED",
      API_SCHEMA_CHANGE: "SCHEMA CHANGE",
      API_SCHEMA_BREAKING_CHANGE: "SCHEMA BREAKING CHANGE",
    };

    return labels[type] || type?.replaceAll("_", " ") || "SYSTEM ALERT";
  };

  const formatDateTime = (date) => {
    if (!date) return "N/A";

    const value = String(date);

    const timestamp =
      /Z$|[+-]\d{2}:\d{2}$/.test(value)
        ? value
        : `${value}Z`;

    const parsedDate = new Date(timestamp);

    if (Number.isNaN(parsedDate.getTime())) {
      return "Invalid Date";
    }

    return parsedDate.toLocaleString("en-IN", {
      timeZone: "Asia/Kolkata",
      day: "2-digit",
      month: "2-digit",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
    });
  };

  // Reusable section heading
  const SectionHeading = ({ icon: Icon, title, count }) => (
    <div className="live-section-heading">
      <div className="live-section-title">
        <Icon size={16} />
        <h4>{title}</h4>
      </div>

      {count !== undefined && (
        <span className="live-count">{count}</span>
      )}
    </div>
  );

  return (
    <aside className="live-intelligence-panel">

      {/* HEADER */}
      <div className="live-panel-header">
        <div>
          <h3>Live Intelligence</h3>
          <p>Real-time system overview</p>
        </div>

        <button
          className="live-refresh-btn"
          onClick={fetchLiveData}
          title="Refresh data"
          disabled={loading}
        >
          <RefreshCw
            size={16}
            className={loading ? "refresh-spinning" : ""}
          />
        </button>
      </div>

      {/* SYSTEM HEALTH */}
      <section className="live-panel-section">
        <SectionHeading icon={Server} title="System Health" />

        <div className="live-status-card">
          <div className="live-status-row">
            <span>Backend Server</span>

            <span className={`live-status ${backendStatus.toLowerCase()}`}>
              <span className="status-dot" />
              {backendStatus}
            </span>
          </div>

          <div className="live-status-row">
            <span>Database Access</span>

            <span
              className={`live-status ${
                databaseStatus === "Reachable"
                  ? "online"
                  : databaseStatus === "Checking"
                    ? "checking"
                    : "offline"
              }`}
            >
              <span className="status-dot" />
              {databaseStatus}
            </span>
          </div>
        </div>
      </section>

      {/* RISK NOTIFICATIONS */}
      <section className="live-panel-section">
        <SectionHeading
          icon={Bell}
          title="Risk Notifications"
          count={riskNotifications.length}
        />

        <div className="live-risk-summary">
          <div className="live-risk-summary-item">
            <strong className="danger-text">{criticalCount}</strong>
            <span>Critical</span>
          </div>

          <div className="live-risk-summary-item">
            <strong className="warning-text">{highCount}</strong>
            <span>High</span>
          </div>

          <div className="live-risk-summary-item">
            <strong>{mediumCount}</strong>
            <span>Medium</span>
          </div>
        </div>

        <div className="live-risk-notification-list">
          {riskNotifications.map((notification) => (
            <div
              className={`live-risk-notification ${notification.level.toLowerCase()}`}
              key={notification.id}
            >
              <div className="risk-notification-icon">
                {notification.level === "SAFE" ? (
                  <CheckCircle size={17} />
                ) : (
                  <AlertTriangle size={17} />
                )}
              </div>

              <div className="risk-notification-content">
                <div className="risk-notification-heading">
                  <strong>{notification.title}</strong>
                  <span>{notification.level}</span>
                </div>

                <p>{notification.message}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* API ACTIVITY */}
      <section className="live-panel-section">
        <SectionHeading icon={Activity} title="API Activity" />

        <div className="live-mini-stats">
          <div className="live-mini-card">
            <span>Total APIs</span>
            <strong>{apis.length}</strong>
          </div>

          <div className="live-mini-card">
            <span>Online</span>
            <strong className="success-text">{onlineApis}</strong>
          </div>

          <div className="live-mini-card">
            <span>Down</span>
            <strong className="danger-text">{downApis}</strong>
          </div>

          <div className="live-mini-card">
            <span>Issues</span>
            <strong className="warning-text">{issueApis}</strong>
          </div>
        </div>
      </section>

      {/* RECENT ALERTS */}
      <section className="live-panel-section">
        <SectionHeading
          icon={Bell}
          title="Recent Alerts"
          count={alerts.length}
        />

        <div className="live-alert-summary">
          <div className="live-alert-summary-item">
            <span>Active</span>
            <strong>{activeAlerts}</strong>
          </div>

          <div className="live-alert-summary-item">
            <span>Acknowledged</span>
            <strong>{acknowledgedAlerts}</strong>
          </div>

          <div className="live-alert-summary-item">
            <span>Resolved</span>
            <strong>{resolvedAlerts}</strong>
          </div>
        </div>

        <div className="live-alert-list">
          {alerts.length > 0 ? (
            alerts
              .slice()
              .sort(
                (a, b) =>
                  new Date(b.createdAt || 0) -
                  new Date(a.createdAt || 0)
              )
              .slice(0, 4)
              .map((alert, index) => (
                <div
                  className="live-alert-item"
                  key={alert.id || index}
                >
                  <div className="live-alert-icon-wrapper">
                    <AlertCircle
                      size={17}
                      className="live-alert-icon"
                    />
                  </div>

                  <div className="live-alert-content">
                    <div className="live-alert-heading">
                      <strong>
                        {getAlertTypeLabel(alert.alertType)}
                      </strong>

                      <span
                        className={`live-alert-severity ${getAlertSeverityClass(alert.severity)}`}
                      >
                        {alert.severity || "LOW"}
                      </span>
                    </div>

                    <p className="live-alert-message">
                      {alert.message}
                    </p>

                    <div className="live-alert-meta">
                      <span>
                        API #{alert.monitoredApiId ?? "N/A"}
                      </span>

                      <span
                        className={`live-alert-status ${getAlertStatusClass(alert.status)}`}
                      >
                        {alert.status || "ACTIVE"}
                      </span>
                    </div>

                    <div className="live-alert-date">
                      <Clock size={11} />
                      <small>{formatDateTime(alert.createdAt)}</small>
                    </div>
                  </div>
                </div>
              ))
          ) : (
            <div className="live-empty">
              <CheckCircle size={16} />
              <span>No system alerts found.</span>
            </div>
          )}
        </div>
      </section>

      {/* CONSUMER IMPACT */}
      <section className="live-panel-section">
        <SectionHeading icon={Network} title="Consumer Impact" />

        <div className="live-consumer-card">
          <div className="live-consumer-main">
            <div className="live-consumer-icon">
              <Users size={20} />
            </div>

            <div className="live-consumer-main-info">
              <span>Impacted Applications</span>
              <strong>{impactedApplications}</strong>
            </div>
          </div>

          <div className="live-consumer-row">
            <span>Total Dependencies</span>
            <strong>{dependencies.length}</strong>
          </div>

          <div className="live-consumer-risk">
            <div className="live-consumer-risk-row">
              <span className="risk-indicator high" />
              <span>HIGH Risk</span>
              <strong>{highRisk}</strong>
            </div>

            <div className="live-consumer-risk-row">
              <span className="risk-indicator medium" />
              <span>MEDIUM Risk</span>
              <strong>{mediumRisk}</strong>
            </div>

            <div className="live-consumer-risk-row">
              <span className="risk-indicator low" />
              <span>LOW Risk</span>
              <strong>{lowRisk}</strong>
            </div>
          </div>

          <div className="live-consumer-footer">
            <ShieldCheck size={14} />
            <span>Based on registered impact analysis</span>
          </div>
        </div>
      </section>

      {/* AI INSIGHTS */}
      <section className="live-panel-section">
        <SectionHeading icon={Sparkles} title="AI Insights" />

        <div className="live-ai-card">
          <Sparkles size={20} />

          <div>
            <strong>Schema Intelligence</strong>

            <p>
              {breakingChanges > 0
                ? `${breakingChanges} breaking schema changes detected. Review consumer impact.`
                : "No breaking schema changes detected."}
            </p>
          </div>
        </div>
      </section>

      {/* QUICK RISK OVERVIEW */}
      <section className="live-panel-section">
        <SectionHeading
          icon={ShieldAlert}
          title="Quick Risk Overview"
        />

        <div className="live-risk-card">
          <div className="live-risk-row">
            <span>Breaking Changes</span>

            <strong
              className={
                breakingChanges > 0 ? "danger-text" : "success-text"
              }
            >
              {breakingChanges}
            </strong>
          </div>

          <div className="live-risk-row">
            <span>Recent Failures</span>

            <strong
              className={
                failures.length > 0 ? "danger-text" : "success-text"
              }
            >
              {failures.length}
            </strong>
          </div>
        </div>
      </section>

      {/* FOOTER */}
      <div className="live-panel-footer">
        <Clock size={13} />
        <span>Auto refresh · 30 seconds</span>
      </div>
    </aside>
  );
}

export default LiveIntelligencePanel;