import { useEffect, useState, useCallback } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from "recharts";

import {
  Activity,
  TrendingUp,
  TrendingDown,
  Clock,
  RefreshCw,
  CheckCircle,
} from "lucide-react";

import "./ScoreTrend.css";

const API_BASE = API_BASE_URL;

function ScoreTrend({ apiId = null, apiName = null }) {

  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  const isIndividual = apiId !== null && apiId !== undefined;

  const fetchScoreHistory = useCallback(async (isManualRefresh = false) => {

    if (isManualRefresh) {
      setRefreshing(true);
    }

    try {
      setError("");
      setSuccessMessage("");

      const endpoint = isIndividual
        ? `${API_BASE}/scores/history/${apiId}`
        : `${API_BASE}/scores/history`;

      const response = await axios.get(endpoint);

      const records = Array.isArray(response.data)
        ? response.data
        : [];

      const formattedData = records
        .slice()
        .reverse()
        .map((item) => ({
          ...item,
          time: new Date(item.capturedAt).toLocaleTimeString(
            "en-IN",
            {
              hour: "2-digit",
              minute: "2-digit",
            }
          ),
        }));

      setHistory(formattedData);

      if (isManualRefresh) {
        setSuccessMessage("Score history refreshed successfully.");
      }

      return true;

    } catch (err) {

      console.error("Score History Error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to load score history. Please try again."
      );

      setHistory([]);

      return false;

    } finally {

      setLoading(false);
      setRefreshing(false);

    }

  }, [apiId, isIndividual]);

  // INITIAL LOAD + AUTOMATIC REFRESH
  useEffect(() => {

    let isMounted = true;

    setLoading(true);
    setHistory([]);
    setError("");
    setSuccessMessage("");

    const loadHistory = async () => {
      if (isMounted) {
        await fetchScoreHistory(false);
      }
    };

    loadHistory();

    const interval = setInterval(() => {
      if (isMounted) {
        fetchScoreHistory(false);
      }
    }, 30000);

    return () => {
      isMounted = false;
      clearInterval(interval);
    };

  }, [fetchScoreHistory]);

  // SUCCESS MESSAGE AUTO DISMISS
  useEffect(() => {

    if (!successMessage) return;

    const timer = setTimeout(() => {
      setSuccessMessage("");
    }, 2000);

    return () => clearTimeout(timer);

  }, [successMessage]);

  // MANUAL REFRESH
  const handleRefresh = async () => {

    if (refreshing) return;

    await fetchScoreHistory(true);

  };

  const latestRecord = history.length
    ? history[history.length - 1]
    : null;

  const previousRecord = history.length > 1
    ? history[history.length - 2]
    : null;

  const healthChange = latestRecord && previousRecord
    ? latestRecord.healthScore - previousRecord.healthScore
    : 0;

  const riskChange = latestRecord && previousRecord
    ? latestRecord.riskScore - previousRecord.riskScore
    : 0;

  if (loading) {
    return (
      <div className="score-trend-loading">
        <Activity size={24} />
        <p>Loading score history...</p>
      </div>
    );
  }

  return (

    <div className="score-trend-container">

      {/* HEADER */}

      <div className="score-trend-header">

        <div>
          <h2>
            {isIndividual
              ? `${apiName || `API-${apiId}`} Score Trend`
              : "Score Trend Analytics"}
          </h2>

          <p>
            {isIndividual
              ? "Historical health and risk scores for the selected API."
              : "Track historical system health and platform risk scores."}
          </p>
        </div>

        <button
          className={`score-trend-refresh ${refreshing ? "refreshing" : ""}`}
          onClick={handleRefresh}
          disabled={refreshing}
        >
          <RefreshCw
            size={17}
            className={refreshing ? "refresh-spin" : ""}
          />

          {refreshing ? "Refreshing..." : "Refresh"}
        </button>

      </div>

      {/* SUCCESS MESSAGE */}

      {successMessage && (
        <div className="score-trend-success">
          <CheckCircle size={17} />
          {successMessage}
        </div>
      )}

      {/* ERROR MESSAGE */}

      {error && (
        <div className="score-trend-error">
          {error}
        </div>
      )}

      {!error && history.length === 0 ? (

        <div className="score-trend-empty">

          <Clock size={35} />

          <h3>No Score History Available</h3>

          <p>
            Score records will appear here after monitoring data is saved.
          </p>

        </div>

      ) : (

        !error && (

          <>

            {/* SUMMARY CARDS */}

            <div className="score-trend-summary">

              {/* HEALTH */}

              <div className="trend-summary-card health-summary">

                <div className="trend-summary-icon">
                  <Activity size={22} />
                </div>

                <p>Latest Health Score</p>

                <h2>
                  {latestRecord?.healthScore ?? "--"}
                  <span>/100</span>
                </h2>

                <div className="trend-change">

                  {healthChange >= 0
                    ? <TrendingUp size={16} />
                    : <TrendingDown size={16} />}

                  <span>
                    {healthChange > 0 ? "+" : ""}
                    {healthChange} from previous
                  </span>

                </div>

              </div>

              {/* RISK */}

              <div className="trend-summary-card risk-summary">

                <div className="trend-summary-icon">
                  <TrendingUp size={22} />
                </div>

                <p>Latest Risk Score</p>

                <h2>
                  {latestRecord?.riskScore ?? "--"}
                  <span>/100</span>
                </h2>

                <div className="trend-change">

                  {riskChange <= 0
                    ? <TrendingDown size={16} />
                    : <TrendingUp size={16} />}

                  <span>
                    {riskChange > 0 ? "+" : ""}
                    {riskChange} from previous
                  </span>

                </div>

              </div>

              {/* RECORDS */}

              <div className="trend-summary-card records-summary">

                <div className="trend-summary-icon">
                  <Clock size={22} />
                </div>

                <p>Total History Records</p>

                <h2>{history.length}</h2>

                <div className="trend-change">
                  <span>Latest 20 records</span>
                </div>

              </div>

            </div>

            {/* HEALTH CHART */}

            <section className="trend-chart-card">

              <div className="trend-chart-heading">

                <div>
                  <h3>
                    {isIndividual
                      ? "API Health Trend"
                      : "System Health Trend"}
                  </h3>

                  <p>
                    Historical health performance
                  </p>
                </div>

                <span className="health-chart-label">
                  Health Score
                </span>

              </div>

              <ResponsiveContainer width="100%" height={320}>

                <LineChart
                  data={history}
                  margin={{
                    top: 15,
                    right: 25,
                    left: 0,
                    bottom: 5,
                  }}
                >

                  <CartesianGrid
                    strokeDasharray="3 3"
                    stroke="#273449"
                  />

                  <XAxis
                    dataKey="time"
                    stroke="#94a3b8"
                    tick={{ fontSize: 12 }}
                  />

                  <YAxis
                    domain={[0, 100]}
                    stroke="#94a3b8"
                    tick={{ fontSize: 12 }}
                  />

                  <Tooltip
                    contentStyle={{
                      backgroundColor: "#111827",
                      border: "1px solid #334155",
                      borderRadius: "8px",
                      color: "#ffffff",
                    }}
                  />

                  <Legend />

                  <Line
                    type="monotone"
                    dataKey="healthScore"
                    name="Health Score"
                    stroke="#22c55e"
                    strokeWidth={3}
                    dot={{ r: 4 }}
                    activeDot={{ r: 7 }}
                  />

                </LineChart>

              </ResponsiveContainer>

            </section>

            {/* RISK CHART */}

            <section className="trend-chart-card">

              <div className="trend-chart-heading">

                <div>
                  <h3>
                    {isIndividual
                      ? "API Risk Trend"
                      : "Platform Risk Trend"}
                  </h3>

                  <p>
                    Historical risk assessment
                  </p>
                </div>

                <span className="risk-chart-label">
                  Risk Score
                </span>

              </div>

              <ResponsiveContainer width="100%" height={320}>

                <LineChart
                  data={history}
                  margin={{
                    top: 15,
                    right: 25,
                    left: 0,
                    bottom: 5,
                  }}
                >

                  <CartesianGrid
                    strokeDasharray="3 3"
                    stroke="#273449"
                  />

                  <XAxis
                    dataKey="time"
                    stroke="#94a3b8"
                    tick={{ fontSize: 12 }}
                  />

                  <YAxis
                    domain={[0, 100]}
                    stroke="#94a3b8"
                    tick={{ fontSize: 12 }}
                  />

                  <Tooltip
                    contentStyle={{
                      backgroundColor: "#111827",
                      border: "1px solid #334155",
                      borderRadius: "8px",
                      color: "#ffffff",
                    }}
                  />

                  <Legend />

                  <Line
                    type="monotone"
                    dataKey="riskScore"
                    name="Risk Score"
                    stroke="#ef4444"
                    strokeWidth={3}
                    dot={{ r: 4 }}
                    activeDot={{ r: 7 }}
                  />

                </LineChart>

              </ResponsiveContainer>

            </section>

          </>

        )

      )}

    </div>

  );
}

export default ScoreTrend;