import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  AlertTriangle,
  RefreshCw,
  Clock,
  XCircle,
  Activity,
  AlertCircle,
  Bell,
  CheckCircle,
  ShieldAlert,
  Check,
  CircleCheck,
  Trash2,
} from "lucide-react";

import "./Incidents.css";

const API_URL = `${API_BASE_URL}/dashboard`;
const ALERT_API = `${API_BASE_URL}/alerts`;

// UTC to IST Date and Time Formatter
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
    second: "2-digit",
    hour12: true,
  });
};

function Incidents() {
  const [incidents, setIncidents] = useState([]);
  const [alerts, setAlerts] = useState([]);

  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [error, setError] = useState("");
  const [alertError, setAlertError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  const [activeTab, setActiveTab] = useState("ALL");
  const [processingId, setProcessingId] = useState(null);
  const [deletingId, setDeletingId] = useState(null);

  // Auto-dismiss messages
  useEffect(() => {
    if (!successMessage && !error && !alertError) return;

    const timer = setTimeout(() => {
      setSuccessMessage("");
      setError("");
      setAlertError("");
    }, 3000);

    return () => clearTimeout(timer);
  }, [successMessage, error, alertError]);

  // Fetch incidents and alerts
  const fetchIncidents = async () => {
    let incidentsSuccess = false;
    let alertsSuccess = false;

    setError("");
    setAlertError("");

    try {
      const results = await Promise.allSettled([
        axios.get(`${API_URL}/recent-failures`),
        axios.get(ALERT_API),
      ]);

      const [incidentResult, alertResult] = results;

      if (incidentResult.status === "fulfilled") {
        setIncidents(incidentResult.value.data || []);
        incidentsSuccess = true;
      } else {
        console.error("Fetch Incidents Error:", incidentResult.reason);
        setError("Unable to load incident history.");
      }

      if (alertResult.status === "fulfilled") {
        setAlerts(alertResult.value.data || []);
        alertsSuccess = true;
      } else {
        console.error("Fetch Alerts Error:", alertResult.reason);
        setAlertError("Unable to load system alerts.");
      }

      return incidentsSuccess && alertsSuccess;

    } catch (err) {
      console.error("Fetch Incidents Error:", err);
      setError("Unable to load incident history.");
      setAlertError("Unable to load system alerts.");
      return false;

    } finally {
      setLoading(false);
    }
  };

  // Manual refresh
  const handleRefresh = async () => {
    if (refreshing) return;

    setRefreshing(true);
    setSuccessMessage("");

    try {
      const success = await fetchIncidents();

      if (success) {
        setSuccessMessage("Incidents and alerts refreshed successfully.");
      }
    } finally {
      setRefreshing(false);
    }
  };

  // Initial fetch and automatic refresh
  useEffect(() => {
    fetchIncidents();

    const interval = setInterval(() => {
      fetchIncidents();
    }, 30000);

    return () => clearInterval(interval);
  }, []);

  // Acknowledge alert
  const handleAcknowledge = async (id) => {
    try {
      setProcessingId(id);
      setError("");
      setAlertError("");
      setSuccessMessage("");

      await axios.patch(`${ALERT_API}/${id}/acknowledge`);

      const success = await fetchIncidents();

      if (success) {
        setSuccessMessage("Alert acknowledged successfully.");
      }

    } catch (err) {
      console.error("Acknowledge Alert Error:", err);
      setAlertError("Unable to acknowledge alert.");

    } finally {
      setProcessingId(null);
    }
  };

  // Resolve alert
  const handleResolve = async (id) => {
    try {
      setProcessingId(id);
      setError("");
      setAlertError("");
      setSuccessMessage("");

      await axios.patch(`${ALERT_API}/${id}/resolve`);

      const success = await fetchIncidents();

      if (success) {
        setSuccessMessage("Alert resolved successfully.");
      }

    } catch (err) {
      console.error("Resolve Alert Error:", err);
      setAlertError("Unable to resolve alert.");

    } finally {
      setProcessingId(null);
    }
  };

  // Delete alert
  const handleDelete = async (id) => {
    const confirmed = window.confirm(
      `Are you sure you want to permanently delete Alert #${id}? This action cannot be undone.`
    );

    if (!confirmed) return;

    try {
      setDeletingId(id);
      setError("");
      setAlertError("");
      setSuccessMessage("");

      await axios.delete(`${ALERT_API}/${id}`);

      // Remove deleted alert immediately from UI
      setAlerts((previousAlerts) =>
        previousAlerts.filter((alert) => alert.id !== id)
      );

      setSuccessMessage(`Alert #${id} deleted successfully.`);

    } catch (err) {
      console.error("Delete Alert Error:", err);
      setAlertError(
        err.response?.status === 404
          ? "Alert not found or you do not have permission to delete it."
          : "Unable to delete alert. Please try again."
      );

    } finally {
      setDeletingId(null);
    }
  };

  // Incident severity
  const getSeverity = (status) => {
    if (status === "DOWN") return "Critical";
    if (status === "TIMEOUT") return "Warning";
    return "Error";
  };

  const getStatusClass = (status) => {
    if (status === "DOWN") return "incident-down";
    if (status === "TIMEOUT") return "incident-timeout";
    return "incident-error";
  };

  // Alert severity class
  const getAlertSeverityClass = (severity) => {
    return `alert-severity-${severity?.toLowerCase() || "low"}`;
  };

  // Alert status class
  const getAlertStatusClass = (status) => {
    return `alert-status-${status?.toLowerCase() || "active"}`;
  };

  // Alert type label
  const getAlertTypeLabel = (type) => {
    const labels = {
      API_DOWN: "API DOWN",
      API_TIMEOUT: "API TIMEOUT",
      API_ERROR: "API ERROR",
      API_RECOVERED: "API RECOVERED",
      API_CONSUMER_IMPACT: "CONSUMER IMPACT",
      SCHEMA_CHANGE: "SCHEMA CHANGE",
      API_SCHEMA_CHANGE: "SCHEMA CHANGE",
      API_SCHEMA_BREAKING_CHANGE: "SCHEMA BREAKING CHANGE",
    };

    return labels[type] || type?.replaceAll("_", " ");
  };

  // Incident counts
  const downCount = incidents.filter(
    (item) => item.status === "DOWN"
  ).length;

  const timeoutCount = incidents.filter(
    (item) => item.status === "TIMEOUT"
  ).length;

  const errorCount = incidents.filter(
    (item) => item.status === "ERROR"
  ).length;

  // Alert counts
  const activeCount = alerts.filter(
    (alert) => alert.status === "ACTIVE"
  ).length;

  const acknowledgedCount = alerts.filter(
    (alert) => alert.status === "ACKNOWLEDGED"
  ).length;

  const resolvedCount = alerts.filter(
    (alert) => alert.status === "RESOLVED"
  ).length;

  const criticalCount = alerts.filter(
    (alert) => alert.severity === "CRITICAL"
  ).length;

  const highCount = alerts.filter(
    (alert) => alert.severity === "HIGH"
  ).length;

  const mediumCount = alerts.filter(
    (alert) => alert.severity === "MEDIUM"
  ).length;

  const lowCount = alerts.filter(
    (alert) => alert.severity === "LOW"
  ).length;

  // Filter alerts
  const filteredAlerts = alerts.filter((alert) => {
    if (activeTab === "ACTIVE") {
      return alert.status === "ACTIVE";
    }

    if (activeTab === "ACKNOWLEDGED") {
      return alert.status === "ACKNOWLEDGED";
    }

    if (activeTab === "RESOLVED") {
      return alert.status === "RESOLVED";
    }

    return true;
  });

  return (
    <div className="incidents-page">

      {/* PAGE HEADER */}

      <div className="incidents-header">

        <div>
          <h2>Incident & Alert Management</h2>

          <p>
            Monitor system alerts, manage incidents and track API recovery.
          </p>
        </div>

        <button
          className="incident-refresh-button"
          onClick={handleRefresh}
          disabled={loading || refreshing}
        >
          <RefreshCw
            size={17}
            className={refreshing ? "refresh-spinning" : ""}
          />

          {refreshing ? "Refreshing..." : "Refresh"}
        </button>

      </div>

      {/* SUCCESS MESSAGE */}

      {successMessage && (
        <div className="incident-success-message">
          <CheckCircle size={18} />
          {successMessage}
        </div>
      )}

      {/* INCIDENT ERROR */}

      {error && (
        <div className="incident-error-message">
          <AlertTriangle size={18} />
          {error}
        </div>
      )}

      {/* SMART ALERT MANAGEMENT */}

      <section className="smart-alert-section">

        <div className="smart-alert-header">

          <div>
            <h3>
              <Bell size={21} />
              Smart Alert Management
            </h3>

            <p>
              Automatically generated alerts from the MonitorX monitoring engine.
            </p>
          </div>

          <span className="smart-alert-total">
            {alerts.length} Total Alerts
          </span>

        </div>

        {alertError && (
          <div className="incident-error-message">
            <AlertTriangle size={18} />
            {alertError}
          </div>
        )}

        {/* ALERT SUMMARY */}

        <div className="smart-alert-summary">

          <div className="smart-alert-card active-alert-card">
            <Bell size={21} />
            <div>
              <p>Active Alerts</p>
              <h3>{activeCount}</h3>
            </div>
          </div>

          <div className="smart-alert-card acknowledged-alert-card">
            <Check size={21} />
            <div>
              <p>Acknowledged</p>
              <h3>{acknowledgedCount}</h3>
            </div>
          </div>

          <div className="smart-alert-card resolved-alert-card">
            <CircleCheck size={21} />
            <div>
              <p>Resolved</p>
              <h3>{resolvedCount}</h3>
            </div>
          </div>

          <div className="smart-alert-card critical-alert-card">
            <ShieldAlert size={21} />
            <div>
              <p>Critical Alerts</p>
              <h3>{criticalCount}</h3>
            </div>
          </div>

        </div>

        {/* SEVERITY BREAKDOWN */}

        <div className="alert-severity-breakdown">

          <div>
            <span className="severity-dot critical-dot"></span>
            Critical: <strong>{criticalCount}</strong>
          </div>

          <div>
            <span className="severity-dot high-dot"></span>
            High: <strong>{highCount}</strong>
          </div>

          <div>
            <span className="severity-dot medium-dot"></span>
            Medium: <strong>{mediumCount}</strong>
          </div>

          <div>
            <span className="severity-dot low-dot"></span>
            Low: <strong>{lowCount}</strong>
          </div>

        </div>

        {/* ALERT FILTER TABS */}

        <div className="alert-filter-tabs">

          <button
            className={activeTab === "ALL" ? "active" : ""}
            onClick={() => setActiveTab("ALL")}
          >
            All Alerts ({alerts.length})
          </button>

          <button
            className={activeTab === "ACTIVE" ? "active" : ""}
            onClick={() => setActiveTab("ACTIVE")}
          >
            Active ({activeCount})
          </button>

          <button
            className={activeTab === "ACKNOWLEDGED" ? "active" : ""}
            onClick={() => setActiveTab("ACKNOWLEDGED")}
          >
            Acknowledged ({acknowledgedCount})
          </button>

          <button
            className={activeTab === "RESOLVED" ? "active" : ""}
            onClick={() => setActiveTab("RESOLVED")}
          >
            Resolved ({resolvedCount})
          </button>

        </div>

        {/* ALERT LIST */}

        {loading ? (

          <div className="incident-empty-state">
            Loading system alerts...
          </div>

        ) : filteredAlerts.length === 0 ? (

          <div className="incident-empty-state">
            <CheckCircle size={35} />

            <h3>No Alerts Found</h3>

            <p>
              There are no alerts available in this category.
            </p>
          </div>

        ) : (

          <div className="smart-alert-list">

            {filteredAlerts.map((alert) => (

              <div
                className="smart-alert-item"
                key={alert.id}
              >

                <div className="smart-alert-item-icon">
                  <AlertTriangle size={23} />
                </div>

                <div className="smart-alert-item-content">

                  <div className="smart-alert-item-heading">

                    <h4>
                      {getAlertTypeLabel(alert.alertType)}
                    </h4>

                    <span
                      className={`alert-severity-badge ${getAlertSeverityClass(alert.severity)}`}
                    >
                      {alert.severity}
                    </span>

                    <span
                      className={`alert-status-badge ${getAlertStatusClass(alert.status)}`}
                    >
                      {alert.status}
                    </span>

                  </div>

                  <p className="smart-alert-message">
                    {alert.message}
                  </p>

                  <div className="smart-alert-metadata">

                    <span>
                      API-{alert.monitoredApiId}
                    </span>

                    <span>
                      <Clock size={14} />
                      {formatDateTime(alert.createdAt)}
                    </span>

                    <span>
                      Alert #{alert.id}
                    </span>

                  </div>

                </div>

                {/* ACTION BUTTONS */}

                <div className="smart-alert-actions">

                  {alert.status === "ACTIVE" && (

                    <button
                      className="alert-acknowledge-button"
                      onClick={() => handleAcknowledge(alert.id)}
                      disabled={
                        processingId === alert.id ||
                        deletingId === alert.id
                      }
                    >
                      <Check size={15} />

                      {processingId === alert.id
                        ? "Processing..."
                        : "Acknowledge"}
                    </button>

                  )}

                  {alert.status !== "RESOLVED" && (

                    <button
                      className="alert-resolve-button"
                      onClick={() => handleResolve(alert.id)}
                      disabled={
                        processingId === alert.id ||
                        deletingId === alert.id
                      }
                    >
                      <CheckCircle size={15} />

                      {processingId === alert.id
                        ? "Processing..."
                        : "Resolve"}
                    </button>

                  )}

                  <button
                    className="alert-delete-button"
                    onClick={() => handleDelete(alert.id)}
                    disabled={
                      processingId === alert.id ||
                      deletingId === alert.id
                    }
                    title="Delete alert"
                  >
                    <Trash2 size={15} />

                    {deletingId === alert.id
                      ? "Deleting..."
                      : "Delete"}
                  </button>

                </div>

              </div>

            ))}

          </div>

        )}

      </section>

      {/* EXISTING INCIDENT SUMMARY */}

      <section className="incident-summary">

        <div className="incident-summary-card">

          <div className="incident-summary-icon critical-icon">
            <XCircle size={22} />
          </div>

          <div>
            <p>Down Events</p>
            <h3>{downCount}</h3>
          </div>

        </div>

        <div className="incident-summary-card">

          <div className="incident-summary-icon timeout-icon">
            <Clock size={22} />
          </div>

          <div>
            <p>Timeout Events</p>
            <h3>{timeoutCount}</h3>
          </div>

        </div>

        <div className="incident-summary-card">

          <div className="incident-summary-icon error-icon">
            <AlertCircle size={22} />
          </div>

          <div>
            <p>Error Events</p>
            <h3>{errorCount}</h3>
          </div>

        </div>

        <div className="incident-summary-card">

          <div className="incident-summary-icon total-icon">
            <Activity size={22} />
          </div>

          <div>
            <p>Recent Incidents</p>
            <h3>{incidents.length}</h3>
          </div>

        </div>

      </section>

      {/* EXISTING INCIDENT HISTORY */}

      <section className="incident-list-card">

        <div className="incident-list-heading">

          <div>
            <h3>
              <AlertTriangle size={19} />
              Recent Incidents
            </h3>

            <p>
              Latest recorded DOWN, TIMEOUT and ERROR events.
            </p>
          </div>

          <span className="incident-count-badge">
            {incidents.length} Records
          </span>

        </div>

        {loading ? (

          <div className="incident-empty-state">
            Loading incidents...
          </div>

        ) : incidents.length === 0 ? (

          <div className="incident-empty-state">
            <Activity size={35} />

            <h3>No Recent Incidents</h3>

            <p>
              All monitored APIs are currently healthy.
            </p>
          </div>

        ) : (

          <div className="incident-table-wrapper">

            <table className="incident-table">

              <thead>
                <tr>
                  <th>INCIDENT ID</th>
                  <th>API ID</th>
                  <th>EVENT TYPE</th>
                  <th>SEVERITY</th>
                  <th>RESPONSE CODE</th>
                  <th>RESPONSE TIME</th>
                  <th>OCCURRED AT</th>
                </tr>
              </thead>

              <tbody>

                {incidents.map((incident) => (

                  <tr key={incident.id}>

                    <td>#{incident.id}</td>

                    <td>API-{incident.monitoredApiId}</td>

                    <td>
                      <span
                        className={`incident-status ${getStatusClass(incident.status)}`}
                      >
                        {incident.status}
                      </span>
                    </td>

                    <td>
                      <span className="incident-severity">
                        {getSeverity(incident.status)}
                      </span>
                    </td>

                    <td>
                      {incident.responseCode ?? "N/A"}
                    </td>

                    <td>
                      {incident.responseTime} ms
                    </td>

                    <td>
                      {formatDateTime(incident.checkedAt)}
                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        )}

      </section>

      <div className="incident-note">

        <AlertCircle size={17} />

        <p>
          Alert records are stored in the database.
          Incident history displays the latest 10 monitoring failure records.
          Alert status can be managed independently.
        </p>

      </div>

    </div>
  );
}

export default Incidents;