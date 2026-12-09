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
  XCircle,
  Clock,
  Users,
  Network,
  ShieldCheck,
  Bell,
  CheckCircle,
} from "lucide-react";

import "./LiveIntelligencePanel.css";

const API_BASE = API_BASE_URL;

function LiveIntelligencePanel() {
  const [backendStatus, setBackendStatus] = useState("Checking");
  const [databaseStatus, setDatabaseStatus] = useState("Checking");

  const [apis, setApis] = useState([]);
  const [failures, setFailures] = useState([]);
  const [breakingChanges, setBreakingChanges] = useState(0);
  const [dependencies, setDependencies] = useState([]);
  const [impacts, setImpacts] = useState([]);
  const [loading, setLoading] = useState(false);

  const fetchLiveData = async () => {
    setLoading(true);

    try {
      // 1. Backend and Database Health Check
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

      // 2. Fetch APIs, Failures and Dependencies
      const results = await Promise.allSettled([
        axios.get(`${API_BASE}/monitored`),
        axios.get(`${API_BASE}/dashboard/recent-failures`),
        axios.get(`${API_BASE}/dependencies`),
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

      // 3. Fetch Schema Changes and Impact Analysis
      const analysisResults = await Promise.allSettled(
        apiList.map(async (api) => {
          const [schemaResponse, impactResponse] =
            await Promise.allSettled([
              axios.get(`${API_BASE}/schema/changes/${api.id}`),
              axios.get(`${API_BASE}/impact/api/${api.id}`),
            ]);

          return {
            breakingCount:
              schemaResponse.status === "fulfilled" &&
              Array.isArray(schemaResponse.value.data)
                ? schemaResponse.value.data.filter(
                    change => change.breakingChange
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
        .filter(result => result.status === "fulfilled")
        .map(result => result.value);

      const totalBreakingChanges = validResults.reduce(
        (total, result) => total + result.breakingCount,
        0
      );

      const allImpacts = validResults.flatMap(
        result => result.impacts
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

  useEffect(() => {
    fetchLiveData();

    const interval = setInterval(fetchLiveData, 30000);

    return () => clearInterval(interval);
  }, []);

  const onlineApis = apis.filter(
    api => api.status === "UP"
  ).length;

  const downApis = apis.filter(
    api => api.status === "DOWN"
  ).length;

  // Consumer Impact Calculations
  const impactedRecords = impacts.filter(
    item => item.impactStatus === "IMPACTED"
  );

  const impactedApplications = new Set(
    impactedRecords.map(item => item.consumerApplicationId)
  ).size;

  const highRisk = new Set(
    impactedRecords
      .filter(item => item.criticality === "HIGH")
      .map(item => item.consumerApplicationId)
  ).size;

  const mediumRisk = new Set(
    impactedRecords
      .filter(item => item.criticality === "MEDIUM")
      .map(item => item.consumerApplicationId)
  ).size;

  const lowRisk = new Set(
    impactedRecords
      .filter(item => item.criticality === "LOW")
      .map(item => item.consumerApplicationId)
  ).size;

  // 4. Risk Notification Engine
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

  if (failures.length > 0) {
    riskNotifications.push({
      id: "failures",
      level: "MEDIUM",
      title: "Recent API Failures",
      message: `${failures.length} recent failure record(s) found in monitoring history.`,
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
    item => item.level === "CRITICAL"
  ).length;

  const highCount = riskNotifications.filter(
    item => item.level === "HIGH"
  ).length;

  const mediumCount = riskNotifications.filter(
    item => item.level === "MEDIUM"
  ).length;

  return (
    <aside className="live-intelligence-panel">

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

      {/* System Health */}
      <section className="live-panel-section">
        <h4>
          <Server size={16} />
          System Health
        </h4>

        <div className="live-status-card">
          <div className="live-status-row">
            <span>Backend Server</span>

            <span className={`live-status ${backendStatus.toLowerCase()}`}>
              <span className="status-dot"></span>
              {backendStatus}
            </span>
          </div>

          <div className="live-status-row">
            <span>Database Access</span>

            <span className={`live-status ${
              databaseStatus === "Reachable" ? "online" : "offline"
            }`}>
              <span className="status-dot"></span>
              {databaseStatus}
            </span>
          </div>
        </div>
      </section>

      {/* Risk Notifications */}
      <section className="live-panel-section">
        <h4>
          <Bell size={16} />
          Risk Notifications
          <span className="live-count">{riskNotifications.length}</span>
        </h4>

        <div className="live-risk-summary">
          <div>
            <strong className="danger-text">{criticalCount}</strong>
            <span>Critical</span>
          </div>

          <div>
            <strong className="warning-text">{highCount}</strong>
            <span>High</span>
          </div>

          <div>
            <strong>{mediumCount}</strong>
            <span>Medium</span>
          </div>
        </div>

        <div className="live-risk-notification-list">
          {riskNotifications.map(notification => (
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

      {/* API Activity */}
      <section className="live-panel-section">
        <h4>
          <Activity size={16} />
          API Activity
        </h4>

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
        </div>
      </section>

      {/* Recent Alerts */}
      <section className="live-panel-section">
        <h4>
          <AlertTriangle size={16} />
          Recent Alerts
          <span className="live-count">{failures.length}</span>
        </h4>

        <div className="live-alert-list">
          {failures.length > 0 ? (
            failures.slice(0, 4).map((failure, index) => (
              <div className="live-alert-item" key={failure.id || index}>
                <XCircle size={17} />

                <div>
                  <strong>API #{failure.monitoredApiId}</strong>
                  <p>
                    {failure.status} · HTTP {failure.responseCode ?? "N/A"}
                  </p>
                </div>
              </div>
            ))
          ) : (
            <p className="live-empty">
              No recent failures detected.
            </p>
          )}
        </div>
      </section>

      {/* Consumer Impact */}
      <section className="live-panel-section">
        <h4>
          <Network size={16} />
          Consumer Impact
        </h4>

        <div className="live-consumer-card">
          <div className="live-consumer-main">
            <div className="live-consumer-icon">
              <Users size={20} />
            </div>

            <div>
              <span>Impacted Applications</span>
              <strong>{impactedApplications}</strong>
            </div>
          </div>

          <div className="live-consumer-row">
            <span>Total Dependencies</span>
            <strong>{dependencies.length}</strong>
          </div>

          <div className="live-consumer-risk">
            <div>
              <span className="risk-indicator high"></span>
              HIGH Risk
              <strong>{highRisk}</strong>
            </div>

            <div>
              <span className="risk-indicator medium"></span>
              MEDIUM Risk
              <strong>{mediumRisk}</strong>
            </div>

            <div>
              <span className="risk-indicator low"></span>
              LOW Risk
              <strong>{lowRisk}</strong>
            </div>
          </div>

          <div className="live-consumer-footer">
            <ShieldCheck size={14} />
            Based on registered impact analysis
          </div>
        </div>
      </section>

      {/* AI Insights */}
      <section className="live-panel-section">
        <h4>
          <Sparkles size={16} />
          AI Insights
        </h4>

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

      {/* Risk Overview */}
      <section className="live-panel-section">
        <h4>
          <ShieldAlert size={16} />
          Quick Risk Overview
        </h4>

        <div className="live-risk-card">
          <div className="live-risk-row">
            <span>Breaking Changes</span>
            <strong className={breakingChanges > 0 ? "danger-text" : "success-text"}>
              {breakingChanges}
            </strong>
          </div>

          <div className="live-risk-row">
            <span>Recent Failures</span>
            <strong className={failures.length > 0 ? "danger-text" : "success-text"}>
              {failures.length}
            </strong>
          </div>
        </div>
      </section>

      <div className="live-panel-footer">
        <Clock size={13} />
        Auto refresh · 30 seconds
      </div>

    </aside>
  );
}

export default LiveIntelligencePanel;