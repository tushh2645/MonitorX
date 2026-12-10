import axios, { API_BASE_URL } from "./axiosConfig";
import { useEffect, useRef, useState } from "react";

import {
  Activity,
  Server,
  CheckCircle,
  XCircle,
  Clock,
  AlertTriangle,
  RefreshCw,
  LayoutDashboard,
  Globe,
  Settings,
  Zap,
  ArrowUpRight,
  BarChart3,
  BrainCircuit,
  Users,
  Network,
  ShieldCheck,
  ShieldAlert,
  Code,
  Menu,
  X,
} from "lucide-react";

import ApiTester from "./Components/ApiTester";
import ApiManagement from "./Components/ApiManagement";
import MonitoringHistory from "./Components/MonitoringHistory";
import Incidents from "./Components/Incidents";
import Analytics from "./Components/Analytics";
import SchemaImpact from "./Components/SchemaImpact";
import ConsumerManagement from "./Components/ConsumerManagement";
import DependencyManagement from "./Components/DependencyManagement";
import LiveIntelligencePanel from "./Components/LiveIntelligencePanel";
import ScoreTrend from "./Components/ScoreTrend";
import SettingsPage from "./Components/Settings";

import "./App.css";

const API_URL = `${API_BASE_URL}/dashboard`;
const API_BASE = API_BASE_URL;

// IST DATE AND TIME FORMATTER
const formatDateTime = (date) => {
  if (!date) return "N/A";

  const value = String(date);

  // Backend timestamp without timezone is treated as UTC.
  // Existing timezone information is preserved.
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

function getRiskLevel(score) {
  if (score >= 75) return "CRITICAL";
  if (score >= 50) return "HIGH";
  if (score >= 25) return "MEDIUM";
  return "LOW";
}

function getHealthLevel(score) {
  if (score >= 90) return "Excellent";
  if (score >= 75) return "Good";
  if (score >= 50) return "Fair";
  return "Poor";
}

function App() {
  const [stats, setStats] = useState(null);
  const [failures, setFailures] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [activePage, setActivePage] = useState("Dashboard");

  // DASHBOARD MODE
  const [dashboardMode, setDashboardMode] = useState("overall");
  const [apiList, setApiList] = useState([]);
  const [selectedApiId, setSelectedApiId] = useState("");

  // MOBILE NAVIGATION
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  // HEALTH AND RISK SCORES
  const [healthScore, setHealthScore] = useState(null);
  const [riskScore, setRiskScore] = useState(null);
  const [scoreLoading, setScoreLoading] = useState(true);
  const [scoreBreakdown, setScoreBreakdown] = useState(null);

  // SCORE HISTORY DUPLICATE PREVENTION
  const lastSavedScores = useRef({});
  const savingScores = useRef(new Set());

  // SETTINGS PREFERENCES
  const [autoRefresh, setAutoRefresh] = useState(
    () => localStorage.getItem("monitorx_auto_refresh") !== "false"
  );

  const [refreshInterval, setRefreshInterval] = useState(
    () => Number(localStorage.getItem("monitorx_refresh_interval")) || 30
  );

  // SAVE SCORE ONLY WHEN IT CHANGES
  const saveScoreIfChanged = async (
    key,
    url,
    healthScoreValue,
    riskScoreValue
  ) => {
    const previous = lastSavedScores.current[key];

    if (
      previous &&
      previous.healthScore === healthScoreValue &&
      previous.riskScore === riskScoreValue
    ) {
      console.log(`Score unchanged. History skipped: ${key}`);
      return;
    }

    if (savingScores.current.has(key)) {
      console.log(`Score save already in progress: ${key}`);
      return;
    }

    const scoreData = {
      healthScore: healthScoreValue,
      riskScore: riskScoreValue,
    };

    savingScores.current.add(key);

    try {
      await axios.post(url, scoreData);

      lastSavedScores.current[key] = scoreData;

      console.log(`Score History Saved: ${key}`, scoreData);
    } catch (historyError) {
      console.error(
        `Score History Save Error: ${key}`,
        historyError.response?.data || historyError.message
      );
    } finally {
      savingScores.current.delete(key);
    }
  };

  // FETCH MONITORED API LIST
  const fetchApiList = async () => {
    try {
      const response = await axios.get(`${API_BASE}/monitored`);

      const apis = Array.isArray(response.data)
        ? response.data
        : [];

      setApiList(apis);

      if (apis.length > 0) {
        setSelectedApiId((currentId) => {
          const exists = apis.some(
            (api) => String(api.id) === String(currentId)
          );

          return exists ? currentId : String(apis[0].id);
        });
      } else {
        setSelectedApiId("");
      }

      console.log("Monitored API List Updated:", apis);
    } catch (err) {
      console.error("API List Error:", err);
      setApiList([]);
    }
  };

  // FETCH DASHBOARD DATA
  const fetchDashboardData = async () => {
    try {
      setError("");

      if (dashboardMode === "individual") {
        if (!selectedApiId) {
          setStats(null);
          setFailures([]);
          setLoading(false);
          return;
        }

        const [statsResponse, failuresResponse] = await Promise.all([
          axios.get(`${API_URL}/stats/${selectedApiId}`),
          axios.get(`${API_URL}/recent-failures/${selectedApiId}`),
        ]);

        setStats(statsResponse.data);
        setFailures(failuresResponse.data);
      } else {
        const [statsResponse, failuresResponse] = await Promise.all([
          axios.get(`${API_URL}/stats`),
          axios.get(`${API_URL}/recent-failures`),
        ]);

        setStats(statsResponse.data);
        setFailures(failuresResponse.data);
      }
    } catch (err) {
      console.error("Dashboard Error:", err);
      setError("Unable to connect to MonitorX Backend.");
    } finally {
      setLoading(false);
    }
  };

  // INDIVIDUAL API HEALTH AND RISK CALCULATION
  const fetchIndividualRiskScores = async () => {
    if (!selectedApiId) {
      setHealthScore(null);
      setRiskScore(null);
      setScoreBreakdown(null);
      setScoreLoading(false);
      return;
    }

    setScoreLoading(true);

    try {
      const selectedApi = apiList.find(
        (api) => String(api.id) === String(selectedApiId)
      );

      if (!selectedApi) {
        throw new Error("Selected API not found.");
      }

      const [
        statusResult,
        schemaResult,
        impactResult,
        failuresResult,
      ] = await Promise.allSettled([
        axios.get(`${API_BASE}/status`),
        axios.get(`${API_BASE}/schema/changes/${selectedApiId}`),
        axios.get(`${API_BASE}/impact/api/${selectedApiId}`),
        axios.get(`${API_URL}/recent-failures/${selectedApiId}`),
      ]);

      const backendOnline =
        statusResult.status === "fulfilled" &&
        statusResult.value.data.backend === "UP";

      const databaseOnline =
        statusResult.status === "fulfilled" &&
        statusResult.value.data.database === "UP";

      const backendContribution = backendOnline ? 15 : 0;
      const databaseContribution = databaseOnline ? 15 : 0;

      const apiOnline = selectedApi.status === "UP";
      const apiAvailabilityContribution = apiOnline ? 70 : 0;

      const calculatedHealth = Math.round(
        backendContribution +
        databaseContribution +
        apiAvailabilityContribution
      );

      setHealthScore(calculatedHealth);

      const changes =
        schemaResult.status === "fulfilled" &&
        Array.isArray(schemaResult.value.data)
          ? schemaResult.value.data
          : [];

      const breakingChanges = changes.filter(
        (change) => change.breakingChange
      ).length;

      const impacts =
        impactResult.status === "fulfilled" &&
        Array.isArray(impactResult.value.data)
          ? impactResult.value.data
          : [];

      const impactedApplications = new Set(
        impacts
          .filter((item) => item.impactStatus === "IMPACTED")
          .map((item) => item.consumerApplicationId)
      ).size;

      const highRiskApplications = new Set(
        impacts
          .filter(
            (item) =>
              item.impactStatus === "IMPACTED" &&
              item.criticality === "HIGH"
          )
          .map((item) => item.consumerApplicationId)
      ).size;

      const isDown = [
        "DOWN",
        "TIMEOUT",
        "ERROR",
      ].includes(selectedApi.status);

      const downApiRisk = isDown ? 35 : 0;

      const recentFailures =
        failuresResult.status === "fulfilled" &&
        Array.isArray(failuresResult.value.data)
          ? failuresResult.value.data
          : [];

      const failureCount = recentFailures.filter(
        (failure) =>
          ["DOWN", "TIMEOUT", "ERROR"].includes(failure.status)
      ).length;

      const failureRisk = Math.min(failureCount * 2, 20);

      const schemaRisk = Math.min(breakingChanges * 5, 20);

      const consumerRisk = Math.min(
        highRiskApplications * 15 +
        Math.max(
          0,
          impactedApplications - highRiskApplications
        ) * 5,
        25
      );

      const calculatedRisk = Math.min(
        100,
        Math.round(
          downApiRisk +
          failureRisk +
          schemaRisk +
          consumerRisk
        )
      );

      setRiskScore(calculatedRisk);

      await saveScoreIfChanged(
        `api-${selectedApiId}`,
        `${API_BASE}/scores/save/${selectedApiId}`,
        calculatedHealth,
        calculatedRisk
      );

      setScoreBreakdown({
        health: [
          {
            label: "Backend Health",
            value: backendContribution,
            max: 15,
          },
          {
            label: "Database Health",
            value: databaseContribution,
            max: 15,
          },
          {
            label: "API Availability",
            value: apiAvailabilityContribution,
            max: 70,
          },
        ],

        risk: [
          {
            label: "API Downtime Risk",
            value: downApiRisk,
            max: 35,
          },
          {
            label: "Historical Failure Risk",
            value: failureRisk,
            max: 20,
          },
          {
            label: "Breaking Changes Risk",
            value: schemaRisk,
            max: 20,
          },
          {
            label: "Consumer Impact Risk",
            value: consumerRisk,
            max: 25,
          },
        ],
      });
    } catch (err) {
      console.error("Individual Risk Calculation Error:", err);

      setHealthScore(null);
      setRiskScore(null);
      setScoreBreakdown(null);
    } finally {
      setScoreLoading(false);
    }
  };

  // OVERALL SYSTEM HEALTH AND RISK SCORE CALCULATION
  const fetchRiskScores = async () => {
    if (dashboardMode === "individual") {
      await fetchIndividualRiskScores();
      return;
    }

    setScoreLoading(true);

    try {
      const [statusResult, apiResult] = await Promise.allSettled([
        axios.get(`${API_BASE}/status`),
        axios.get(`${API_BASE}/monitored`),
      ]);

      const backendOnline =
        statusResult.status === "fulfilled" &&
        statusResult.value.data.backend === "UP";

      const databaseOnline =
        statusResult.status === "fulfilled" &&
        statusResult.value.data.database === "UP";

      const monitoredApis =
        apiResult.status === "fulfilled" &&
        Array.isArray(apiResult.value.data)
          ? apiResult.value.data
          : [];

      const totalApis = monitoredApis.length;

      const onlineApis = monitoredApis.filter(
        (api) => api.status === "UP"
      ).length;

      const downApis = monitoredApis.filter(
        (api) =>
          ["DOWN", "TIMEOUT", "ERROR"].includes(api.status)
      ).length;

      const backendContribution = backendOnline ? 15 : 0;
      const databaseContribution = databaseOnline ? 15 : 0;

      const apiAvailability =
        totalApis > 0
          ? (onlineApis / totalApis) * 70
          : 0;

      const apiAvailabilityContribution = Math.round(apiAvailability);

      const calculatedHealth = Math.round(
        backendContribution +
        databaseContribution +
        apiAvailability
      );

      setHealthScore(calculatedHealth);

      const analysisResults = await Promise.allSettled(
        monitoredApis.map(async (api) => {
          const [schemaResult, impactResult] = await Promise.allSettled([
            axios.get(`${API_BASE}/schema/changes/${api.id}`),
            axios.get(`${API_BASE}/impact/api/${api.id}`),
          ]);

          const changes =
            schemaResult.status === "fulfilled" &&
            Array.isArray(schemaResult.value.data)
              ? schemaResult.value.data
              : [];

          const impacts =
            impactResult.status === "fulfilled" &&
            Array.isArray(impactResult.value.data)
              ? impactResult.value.data
              : [];

          return {
            breakingChanges: changes.filter(
              (change) => change.breakingChange
            ).length,

            impactedApplications: [
              ...new Set(
                impacts
                  .filter((item) => item.impactStatus === "IMPACTED")
                  .map((item) => item.consumerApplicationId)
              ),
            ],

            highRiskApplications: [
              ...new Set(
                impacts
                  .filter(
                    (item) =>
                      item.impactStatus === "IMPACTED" &&
                      item.criticality === "HIGH"
                  )
                  .map((item) => item.consumerApplicationId)
              ),
            ],
          };
        })
      );

      const validAnalysis = analysisResults
        .filter((result) => result.status === "fulfilled")
        .map((result) => result.value);

      const breakingChanges = validAnalysis.reduce(
        (total, item) => total + item.breakingChanges,
        0
      );

      const impactedApplications = new Set(
        validAnalysis.flatMap((item) => item.impactedApplications)
      ).size;

      const highRiskApplications = new Set(
        validAnalysis.flatMap((item) => item.highRiskApplications)
      ).size;

      const downApiRisk =
        totalApis > 0
          ? (downApis / totalApis) * 35
          : 0;

      const failureCount = stats
        ? (stats.timeoutCount || 0) + (stats.errorCount || 0)
        : 0;

      const failureRisk = Math.min(failureCount * 2, 20);
      const schemaRisk = Math.min(breakingChanges * 5, 20);

      const consumerRisk = Math.min(
        highRiskApplications * 15 +
        Math.max(
          0,
          impactedApplications - highRiskApplications
        ) * 5,
        25
      );

      const calculatedRisk = Math.min(
        100,
        Math.round(
          downApiRisk +
          failureRisk +
          schemaRisk +
          consumerRisk
        )
      );

      setRiskScore(calculatedRisk);

      await saveScoreIfChanged(
        "overall",
        `${API_BASE}/scores/save`,
        calculatedHealth,
        calculatedRisk
      );

      setScoreBreakdown({
        health: [
          {
            label: "Backend Health",
            value: backendContribution,
            max: 15,
          },
          {
            label: "Database Health",
            value: databaseContribution,
            max: 15,
          },
          {
            label: "API Availability",
            value: apiAvailabilityContribution,
            max: 70,
          },
        ],

        risk: [
          {
            label: "API Downtime Risk",
            value: Math.round(downApiRisk),
            max: 35,
          },
          {
            label: "Historical Failure Risk",
            value: Math.round(failureRisk),
            max: 20,
          },
          {
            label: "Breaking Changes Risk",
            value: Math.round(schemaRisk),
            max: 20,
          },
          {
            label: "Consumer Impact Risk",
            value: Math.round(consumerRisk),
            max: 25,
          },
        ],
      });
    } catch (err) {
      console.error("Risk Score Calculation Error:", err);

      setHealthScore(null);
      setRiskScore(null);
      setScoreBreakdown(null);
    } finally {
      setScoreLoading(false);
    }
  };

  // INITIAL API LIST LOAD
  useEffect(() => {
    fetchApiList();
  }, []);

  // REFRESH API LIST WHEN OPENING INDIVIDUAL DASHBOARD
  useEffect(() => {
    if (
      activePage === "Dashboard" &&
      dashboardMode === "individual"
    ) {
      fetchApiList();
    }
  }, [activePage, dashboardMode]);

  // INITIAL LOAD AND AUTO REFRESH SETTINGS
  useEffect(() => {
    localStorage.setItem(
      "monitorx_auto_refresh",
      String(autoRefresh)
    );

    localStorage.setItem(
      "monitorx_refresh_interval",
      String(refreshInterval)
    );

    if (dashboardMode === "individual" && !selectedApiId) {
      return;
    }

    fetchDashboardData();
    fetchRiskScores();

    if (!autoRefresh) {
      return;
    }

    const interval = setInterval(() => {
      fetchDashboardData();
      fetchRiskScores();
    }, refreshInterval * 1000);

    return () => clearInterval(interval);
  }, [
    autoRefresh,
    refreshInterval,
    dashboardMode,
    selectedApiId,
    apiList,
  ]);

  // DASHBOARD CARDS
  const cards = [
    {
      title:
        dashboardMode === "individual"
          ? "Selected API"
          : "Total APIs",
      value: stats?.totalApis ?? 0,
      icon: Server,
      color: "blue",
    },
    {
      title:
        dashboardMode === "individual"
          ? "API Status UP"
          : "Active APIs",
      value: stats?.activeApis ?? 0,
      icon: CheckCircle,
      color: "green",
    },
    {
      title:
        dashboardMode === "individual"
          ? "API Status DOWN"
          : "Down APIs",
      value: stats?.downApis ?? 0,
      icon: XCircle,
      color: "red",
    },
    {
      title: "Timeouts",
      value: stats?.timeoutCount ?? 0,
      icon: Clock,
      color: "orange",
    },
    {
      title: "Errors",
      value: stats?.errorCount ?? 0,
      icon: AlertTriangle,
      color: "purple",
    },
    {
      title: "Total Checks",
      value: stats?.totalChecks ?? 0,
      icon: Activity,
      color: "cyan",
    },
  ];

  const getStatusClass = (status) => {
    if (status === "UP") return "status-up";
    if (status === "DOWN") return "status-down";
    if (status === "TIMEOUT") return "status-timeout";
    return "status-error";
  };

  const selectedApi = apiList.find(
    (api) => String(api.id) === String(selectedApiId)
  );

  return (
    <div className="app-container">

      {/* MOBILE SIDEBAR OVERLAY */}
      {mobileMenuOpen && (
        <div
          className="mobile-sidebar-overlay"
          onClick={() => setMobileMenuOpen(false)}
        />
      )}

      {/* LEFT SIDEBAR */}
      <aside className={`sidebar ${mobileMenuOpen ? "mobile-open" : ""}`}>

        <div className="brand">
          <div className="brand-icon">
            <Activity size={25} />
          </div>

          <div>
            <h2>Monitor<span>X</span></h2>
            <p>API INTELLIGENCE</p>
          </div>
        </div>

        <div
          className="nav-section"
          onClick={() => setMobileMenuOpen(false)}
        >
          <p className="nav-heading">MENU</p>

          <div
            className={`nav-item ${activePage === "Dashboard" ? "active" : ""}`}
            onClick={() => setActivePage("Dashboard")}
          >
            <LayoutDashboard size={19} />
            <span>Dashboard</span>
          </div>

          <div
            className={`nav-item ${activePage === "Monitored APIs" ? "active" : ""}`}
            onClick={() => setActivePage("Monitored APIs")}
          >
            <Globe size={19} />
            <span>Monitored APIs</span>
          </div>

          <div
            className={`nav-item ${activePage === "API Tester" ? "active" : ""}`}
            onClick={() => setActivePage("API Tester")}
          >
            <Code size={19} />
            <span>API Tester</span>
          </div>

          <div
            className={`nav-item ${activePage === "Monitoring History" ? "active" : ""}`}
            onClick={() => setActivePage("Monitoring History")}
          >
            <Activity size={19} />
            <span>Monitoring History</span>
          </div>

          <div
            className={`nav-item ${activePage === "Analytics" ? "active" : ""}`}
            onClick={() => setActivePage("Analytics")}
          >
            <BarChart3 size={19} />
            <span>Analytics</span>
          </div>

          <div
            className={`nav-item ${activePage === "Incidents" ? "active" : ""}`}
            onClick={() => setActivePage("Incidents")}
          >
            <AlertTriangle size={19} />
            <span>Incidents</span>
          </div>

          <div
            className={`nav-item ${activePage === "Consumer Applications" ? "active" : ""}`}
            onClick={() => setActivePage("Consumer Applications")}
          >
            <Users size={19} />
            <span>Consumer Applications</span>
          </div>

          <div
            className={`nav-item ${activePage === "API Dependencies" ? "active" : ""}`}
            onClick={() => setActivePage("API Dependencies")}
          >
            <Network size={19} />
            <span>API Dependencies</span>
          </div>

          <div
            className={`nav-item ${activePage === "AI Impact Analysis" ? "active" : ""}`}
            onClick={() => setActivePage("AI Impact Analysis")}
          >
            <BrainCircuit size={19} />
            <span>AI Impact Analysis</span>
          </div>

          <div
            className={`nav-item ${activePage === "Settings" ? "active" : ""}`}
            onClick={() => setActivePage("Settings")}
          >
            <Settings size={19} />
            <span>Settings</span>
          </div>

        </div>

        <div className="sidebar-bottom">

          <div className="system-status">
            <span className="live-dot"></span>

            <div>
              <strong>System Online</strong>
              <p>All services operational</p>
            </div>
          </div>

          <p className="version">MonitorX v1.0.0</p>

        </div>

      </aside>

      {/* MAIN CONTENT */}
      <main className="main-content">

        <header className="topbar">

          <button
            className="mobile-menu-button"
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            aria-label="Toggle navigation menu"
          >
            {mobileMenuOpen ? <X size={22} /> : <Menu size={22} />}
          </button>

          <div>
            <p className="breadcrumb">Workspace / {activePage}</p>

            <h1>
              {activePage === "Dashboard"
                ? dashboardMode === "individual"
                  ? "Individual API Dashboard"
                  : "Dashboard Overview"
                : activePage === "Monitored APIs"
                  ? "API Management"
                  : activePage}
            </h1>
          </div>

          <div className="topbar-right">

            <div className="live-indicator">
              <span className="live-dot"></span>
              LIVE MONITORING
            </div>

            {activePage === "Dashboard" && (
              <button
                className="refresh-button"
                onClick={() => {
                  fetchApiList();
                  fetchDashboardData();
                  fetchRiskScores();
                }}
                title="Refresh Dashboard"
              >
                <RefreshCw size={18} />
              </button>
            )}

          </div>

        </header>

        {activePage === "Dashboard" ? (

          <>

            {/* WELCOME SECTION */}
            <section className="welcome-section">

              <div>
                <h2>Monitor. Detect. Predict. Prevent.</h2>

                <p>
                  Real-time API monitoring and intelligent performance insights.
                </p>
              </div>

              <div className="welcome-icon">
                <Zap size={34} />
              </div>

            </section>

            {/* DASHBOARD MODE SELECTOR */}
            <section className="dashboard-mode-section">

              <div className="dashboard-mode-buttons">

                <button
                  className={`dashboard-mode-btn ${
                    dashboardMode === "overall" ? "active" : ""
                  }`}
                  onClick={() => {
                    setDashboardMode("overall");
                    setLoading(true);
                    setScoreLoading(true);
                  }}
                >
                  <LayoutDashboard size={18} />
                  Overall Dashboard
                </button>

                <button
                  className={`dashboard-mode-btn ${
                    dashboardMode === "individual" ? "active" : ""
                  }`}
                  onClick={() => {
                    setDashboardMode("individual");
                    setLoading(true);
                    setScoreLoading(true);
                  }}
                >
                  <Activity size={18} />
                  Individual API
                </button>

              </div>

              {dashboardMode === "individual" && (

                <div className="api-selector">

                  <label htmlFor="dashboard-api-select">
                    Select Monitored API
                  </label>

                  <select
                    id="dashboard-api-select"
                    value={selectedApiId}
                    onChange={(e) => {
                      setSelectedApiId(e.target.value);
                      setLoading(true);
                      setScoreLoading(true);
                    }}
                  >

                    {apiList.length === 0 ? (
                      <option value="">
                        No APIs Available
                      </option>
                    ) : (

                      apiList.map((api) => (
                        <option key={api.id} value={api.id}>
                          API-{api.id} - {api.name}
                        </option>
                      ))

                    )}

                  </select>

                </div>

              )}

            </section>

            {error && (
              <div className="error-banner">
                <AlertTriangle size={18} />
                {error}
              </div>
            )}

            {/* NO API MESSAGE */}
            {dashboardMode === "individual" && !selectedApiId ? (

              <div className="error-banner">
                <AlertTriangle size={18} />
                No monitored APIs available. Please add an API first.
              </div>

            ) : (

              <>

                {/* HEALTH AND RISK SCORES */}
                <section className="score-cards">

                  {/* HEALTH SCORE */}
                  <div className="score-card health-score-card">

                    <div className="score-card-header">

                      <div>
                        <span>
                          {dashboardMode === "individual"
                            ? "API Health Score"
                            : "System Health Score"}
                        </span>

                        <p>
                          {dashboardMode === "individual"
                            ? "Selected API health"
                            : "Overall platform health"}
                        </p>
                      </div>

                      <div className="score-icon health-icon">
                        <ShieldCheck size={22} />
                      </div>

                    </div>

                    <div className="score-value-row">

                      <h2>
                        {scoreLoading || healthScore === null
                          ? "--"
                          : healthScore}
                      </h2>

                      <span>/ 100</span>

                    </div>

                    <div className="score-progress">

                      <div
                        className={`score-progress-fill ${
                          healthScore >= 75
                            ? "healthy"
                            : healthScore >= 50
                              ? "moderate"
                              : "critical"
                        }`}
                        style={{
                          width: `${healthScore ?? 0}%`,
                        }}
                      ></div>

                    </div>

                    <div className="score-card-footer">

                      <strong>
                        {scoreLoading
                          ? "Calculating..."
                          : healthScore === null
                            ? "Unavailable"
                            : getHealthLevel(healthScore)}
                      </strong>

                      <span>Higher is better</span>

                    </div>

                  </div>

                  {/* RISK SCORE */}
                  <div className="score-card risk-score-card">

                    <div className="score-card-header">

                      <div>
                        <span>
                          {dashboardMode === "individual"
                            ? "API Risk Score"
                            : "Overall Risk Score"}
                        </span>

                        <p>
                          {dashboardMode === "individual"
                            ? "Selected API risk assessment"
                            : "Platform risk assessment"}
                        </p>
                      </div>

                      <div className="score-icon risk-icon">
                        <ShieldAlert size={22} />
                      </div>

                    </div>

                    <div className="score-value-row">

                      <h2>
                        {scoreLoading || riskScore === null
                          ? "--"
                          : riskScore}
                      </h2>

                      <span>/ 100</span>

                    </div>

                    <div className="score-progress">

                      <div
                        className={`score-progress-fill ${
                          riskScore >= 75
                            ? "critical"
                            : riskScore >= 50
                              ? "high"
                              : riskScore >= 25
                                ? "moderate"
                                : "healthy"
                        }`}
                        style={{
                          width: `${riskScore ?? 0}%`,
                        }}
                      ></div>

                    </div>

                    <div className="score-card-footer">

                      <strong>
                        {scoreLoading
                          ? "Calculating..."
                          : riskScore === null
                            ? "Unavailable"
                            : getRiskLevel(riskScore)}
                      </strong>

                      <span>Lower is better</span>

                    </div>

                  </div>

                </section>

                {/* SCORE BREAKDOWN */}
                {scoreBreakdown && (

                  <section className="score-breakdown-section">

                    <div className="section-heading">
                      <h2>Score Breakdown</h2>

                      <p>
                        Understand what contributes to your scores.
                      </p>
                    </div>

                    <div className="breakdown-grid">

                      {/* HEALTH BREAKDOWN */}
                      <div className="breakdown-card health-breakdown">

                        <div className="breakdown-header">

                          <div className="breakdown-heading-icon">
                            <ShieldCheck size={20} />
                          </div>

                          <div>
                            <h3>
                              {dashboardMode === "individual"
                                ? "API Health Breakdown"
                                : "System Health Breakdown"}
                            </h3>

                            <p>
                              Positive contributions to health
                            </p>
                          </div>

                        </div>

                        {scoreBreakdown.health.map((item) => (

                          <div
                            className="breakdown-item"
                            key={item.label}
                          >

                            <div className="breakdown-item-info">

                              <span>{item.label}</span>

                              <strong>
                                {item.value} / {item.max}
                              </strong>

                            </div>

                            <div className="breakdown-progress">

                              <div
                                className="breakdown-progress-fill health-fill"
                                style={{
                                  width: `${(item.value / item.max) * 100}%`,
                                }}
                              ></div>

                            </div>

                          </div>

                        ))}

                        <div className="breakdown-total">
                          <span>Total Health Score</span>
                          <strong>
                            {healthScore ?? "--"} / 100
                          </strong>
                        </div>

                      </div>

                      {/* RISK BREAKDOWN */}
                      <div className="breakdown-card risk-breakdown">

                        <div className="breakdown-header">

                          <div className="breakdown-heading-icon risk-heading-icon">
                            <ShieldAlert size={20} />
                          </div>

                          <div>
                            <h3>
                              {dashboardMode === "individual"
                                ? "API Risk Breakdown"
                                : "Overall Risk Breakdown"}
                            </h3>

                            <p>
                              Factors increasing risk
                            </p>
                          </div>

                        </div>

                        {scoreBreakdown.risk.map((item) => (

                          <div
                            className="breakdown-item"
                            key={item.label}
                          >

                            <div className="breakdown-item-info">

                              <span>{item.label}</span>

                              <strong>
                                +{item.value} / {item.max}
                              </strong>

                            </div>

                            <div className="breakdown-progress">

                              <div
                                className="breakdown-progress-fill risk-fill"
                                style={{
                                  width: `${(item.value / item.max) * 100}%`,
                                }}
                              ></div>

                            </div>

                          </div>

                        ))}

                        <div className="breakdown-total">
                          <span>Total Risk Score</span>
                          <strong>
                            {riskScore ?? "--"} / 100
                          </strong>
                        </div>

                      </div>

                    </div>

                  </section>

                )}

                {/* SCORE TREND ANALYTICS */}
                <ScoreTrend
                  apiId={
                    dashboardMode === "individual"
                      ? selectedApiId || null
                      : null
                  }
                  apiName={
                    dashboardMode === "individual"
                      ? selectedApi?.name
                      : null
                  }
                />

                {/* SYSTEM OVERVIEW */}
                <section className="section-heading">

                  <div>
                    <h2>
                      {dashboardMode === "individual"
                        ? "API Overview"
                        : "System Overview"}
                    </h2>

                    <p>
                      {dashboardMode === "individual"
                        ? "Selected API monitoring metrics"
                        : "Live platform performance metrics"}
                    </p>
                  </div>

                </section>

                <section className="stats-grid">

                  {cards.map((card) => {

                    const Icon = card.icon;

                    return (
                      <div
                        className="stat-card"
                        key={card.title}
                      >

                        <div className="stat-top">

                          <div className={`stat-icon ${card.color}`}>
                            <Icon size={21} />
                          </div>

                          <ArrowUpRight
                            size={17}
                            className="card-arrow"
                          />

                        </div>

                        <p className="stat-title">
                          {card.title}
                        </p>

                        <h2>
                          {loading
                            ? "..."
                            : card.value.toLocaleString()}
                        </h2>

                      </div>
                    );

                  })}

                </section>

                {/* PERFORMANCE OVERVIEW */}
                <section className="performance-card">

                  <div className="card-header">

                    <div>
                      <h2>Performance Overview</h2>

                      <p>
                        {dashboardMode === "individual"
                          ? "Selected API response time"
                          : "Average API response time"}
                      </p>
                    </div>

                    <div className="metric-badge">
                      <Activity size={15} />
                      Average Latency
                    </div>

                  </div>

                  <div className="performance-value">

                    <h1>
                      {loading
                        ? "..."
                        : `${(stats?.averageResponseTime ?? 0).toFixed(2)} ms`}
                    </h1>

                    <p>Average Response Time</p>

                  </div>

                  <div className="performance-footer">

                    <span>
                      {dashboardMode === "individual"
                        ? `Calculated from API-${selectedApiId} monitoring checks`
                        : "Calculated from all monitoring checks"}
                    </span>

                    <span>
                      Auto refresh:{" "}
                      {autoRefresh
                        ? `${refreshInterval} sec`
                        : "OFF"}
                    </span>

                  </div>

                </section>

                {/* RECENT API FAILURES */}
                <section className="failures-card">

                  <div className="card-header">

                    <div>
                      <h2>
                        {dashboardMode === "individual"
                          ? "Selected API Failures"
                          : "Recent API Failures"}
                      </h2>

                      <p>
                        Latest DOWN, TIMEOUT and ERROR events
                      </p>
                    </div>

                    <span className="failure-count">
                      {failures.length} Records
                    </span>

                  </div>

                  <div className="table-wrapper">

                    <table>

                      <thead>
                        <tr>
                          <th>CHECK ID</th>
                          <th>API ID</th>
                          <th>STATUS</th>
                          <th>RESPONSE CODE</th>
                          <th>RESPONSE TIME</th>
                          <th>CHECKED AT</th>
                        </tr>
                      </thead>

                      <tbody>

                        {failures.length === 0 ? (

                          <tr>
                            <td colSpan="6" className="empty-state">
                              No recent failures found.
                            </td>
                          </tr>

                        ) : (

                          failures.map((failure) => (

                            <tr key={failure.id}>

                              <td>#{failure.id}</td>

                              <td>
                                API-{failure.monitoredApiId}
                              </td>

                              <td>
                                <span
                                  className={`status-badge ${getStatusClass(failure.status)}`}
                                >
                                  {failure.status}
                                </span>
                              </td>

                              <td>
                                {failure.responseCode ?? "N/A"}
                              </td>

                              <td>
                                {failure.responseTime} ms
                              </td>

                              <td>
                                {formatDateTime(failure.checkedAt)}
                              </td>

                            </tr>

                          ))

                        )}

                      </tbody>

                    </table>

                  </div>

                </section>

              </>

            )}

          </>

        ) : activePage === "API Tester" ? (

          <ApiTester />

        ) : activePage === "Monitored APIs" ? (

          <ApiManagement />

        ) : activePage === "Monitoring History" ? (

          <MonitoringHistory />

        ) : activePage === "Incidents" ? (

          <Incidents />

        ) : activePage === "Analytics" ? (

          <Analytics />

        ) : activePage === "AI Impact Analysis" ? (

          <SchemaImpact />

        ) : activePage === "Consumer Applications" ? (

          <ConsumerManagement />

        ) : activePage === "API Dependencies" ? (

          <DependencyManagement />

        ) : activePage === "Settings" ? (

          <SettingsPage
            autoRefresh={autoRefresh}
            setAutoRefresh={setAutoRefresh}
            refreshInterval={refreshInterval}
            setRefreshInterval={setRefreshInterval}
            onRefresh={() => {
              fetchApiList();
              fetchDashboardData();
              fetchRiskScores();
            }}
          />

        ) : null}

        <footer className="footer">
          <p>
            © 2026 MonitorX. Intelligent API Monitoring Platform.
          </p>

          <p>MonitorX Engineering Team</p>
        </footer>

      </main>

      {/* RIGHT SIDEBAR */}
      <LiveIntelligencePanel />

    </div>
  );
}

export default App;