import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  LineChart,
  Line,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from "recharts";

import {
  Activity,
  Clock,
  CheckCircle,
  AlertTriangle,
  RefreshCw,
} from "lucide-react";

import "./Analytics.css";

const API_URL = API_BASE_URL;

const COLORS = ["#22c55e", "#ef4444", "#f59e0b", "#a855f7"];

function Analytics() {
  const [apis, setApis] = useState([]);
  const [selectedApi, setSelectedApi] = useState("");
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const fetchApis = async () => {
    try {
      const response = await axios.get(`${API_URL}/monitored`);

      setApis(response.data);

      if (response.data.length > 0) {
        setSelectedApi((previous) =>
          previous || String(response.data[0].id)
        );
      } else {
        setSelectedApi("");
        setHistory([]);
      }
    } catch (err) {
      console.error("Analytics API Error:", err);
      setError("Unable to load monitored APIs.");
    }
  };

  const fetchHistory = async (apiId) => {
    if (!apiId) {
      setHistory([]);
      setLoading(false);
      return;
    }

    try {
      setLoading(true);
      setError("");

      const response = await axios.get(
        `${API_URL}/monitoring/history/${apiId}`
      );

      setHistory(response.data);
    } catch (err) {
      console.error("Analytics History Error:", err);
      setError("Unable to load monitoring analytics.");
      setHistory([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchApis();
  }, []);

  useEffect(() => {
    if (!selectedApi) return;

    fetchHistory(selectedApi);

    const interval = setInterval(() => {
      fetchHistory(selectedApi);
    }, 30000);

    return () => clearInterval(interval);
  }, [selectedApi]);

  const totalChecks = history.length;

  const upCount = history.filter(
    (item) => item.status === "UP"
  ).length;

  const downCount = history.filter(
    (item) => item.status === "DOWN"
  ).length;

  const timeoutCount = history.filter(
    (item) => item.status === "TIMEOUT"
  ).length;

  const errorCount = history.filter(
    (item) => item.status === "ERROR"
  ).length;

  const averageResponseTime =
    totalChecks > 0
      ? history.reduce(
          (total, item) => total + (item.responseTime || 0),
          0
        ) / totalChecks
      : 0;

  const uptimePercentage =
    totalChecks > 0
      ? (upCount / totalChecks) * 100
      : 0;

  const responseTimeData = [...history]
    .reverse()
    .map((item, index) => ({
      name: `Check ${index + 1}`,
      responseTime: item.responseTime || 0,
      status: item.status,
    }));

  const statusData = [
    { name: "UP", value: upCount },
    { name: "DOWN", value: downCount },
    { name: "TIMEOUT", value: timeoutCount },
    { name: "ERROR", value: errorCount },
  ].filter((item) => item.value > 0);

  const refreshAnalytics = () => {
    fetchApis();

    if (selectedApi) {
      fetchHistory(selectedApi);
    }
  };

  // CHART AXIS TEXT STYLING
  const axisTickStyle = {
    fill: "#e5e7eb",
    fontSize: 12,
    fontWeight: 500,
  };

  return (
    <div className="analytics-page">

      <div className="analytics-header">

        <div>
          <h2>API Analytics</h2>
          <p>
            Analyze API performance and monitoring statistics.
          </p>
        </div>

        <button
          className="analytics-refresh"
          onClick={refreshAnalytics}
        >
          <RefreshCw size={17} />
          Refresh
        </button>

      </div>

      <div className="analytics-filter">

        <label>Select API</label>

        <select
          value={selectedApi}
          onChange={(e) => setSelectedApi(e.target.value)}
        >
          {apis.length === 0 ? (
            <option value="">No APIs available</option>
          ) : (
            apis.map((api) => (
              <option key={api.id} value={api.id}>
                {api.name} (API-{api.id})
              </option>
            ))
          )}
        </select>

      </div>

      {error && (
        <div className="analytics-error">
          <AlertTriangle size={18} />
          {error}
        </div>
      )}

      {loading ? (

        <div className="analytics-loading">
          Loading analytics...
        </div>

      ) : history.length === 0 ? (

        <div className="analytics-empty">
          <Activity size={35} />
          <h3>No Analytics Data</h3>
          <p>Run API monitoring checks to generate analytics.</p>
        </div>

      ) : (

        <>

          <section className="analytics-stats">

            <div className="analytics-stat-card">
              <div className="analytics-stat-icon blue">
                <Activity size={22} />
              </div>

              <p>Total Checks</p>
              <h3>{totalChecks}</h3>
            </div>

            <div className="analytics-stat-card">
              <div className="analytics-stat-icon green">
                <CheckCircle size={22} />
              </div>

              <p>Uptime</p>
              <h3>{uptimePercentage.toFixed(2)}%</h3>
            </div>

            <div className="analytics-stat-card">
              <div className="analytics-stat-icon orange">
                <Clock size={22} />
              </div>

              <p>Average Response</p>
              <h3>{averageResponseTime.toFixed(2)} ms</h3>
            </div>

            <div className="analytics-stat-card">
              <div className="analytics-stat-icon red">
                <AlertTriangle size={22} />
              </div>

              <p>Failed Checks</p>
              <h3>{downCount + timeoutCount + errorCount}</h3>
            </div>

          </section>

          <section className="analytics-charts">

            <div className="analytics-chart-card">

              <div className="analytics-chart-heading">
                <h3>Response Time Analysis</h3>
                <p>Response time across monitoring checks</p>
              </div>

              <ResponsiveContainer width="100%" height={300}>

                <LineChart data={responseTimeData}>

                  <CartesianGrid
                    strokeDasharray="3 3"
                    stroke="#273449"
                  />

                  <XAxis
                    dataKey="name"
                    stroke="#9ca3af"
                    tick={axisTickStyle}
                    tickLine={{ stroke: "#9ca3af" }}
                  />

                  <YAxis
                    stroke="#9ca3af"
                    tick={axisTickStyle}
                    tickLine={{ stroke: "#9ca3af" }}
                    label={{
                      value: "Milliseconds",
                      angle: -90,
                      position: "insideLeft",
                      fill: "#9ca3af",
                    }}
                  />

                  <Tooltip
                    contentStyle={{
                      background: "#111827",
                      border: "1px solid #374151",
                      borderRadius: "8px",
                      color: "#fff",
                    }}
                    labelStyle={{ color: "#fff" }}
                    itemStyle={{ color: "#fff" }}
                  />

                  <Line
                    type="monotone"
                    dataKey="responseTime"
                    name="Response Time"
                    stroke="#60a5fa"
                    strokeWidth={2}
                    dot={false}
                    activeDot={{ r: 5 }}
                  />

                </LineChart>

              </ResponsiveContainer>

            </div>

            <div className="analytics-chart-card">

              <div className="analytics-chart-heading">
                <h3>Monitoring Status Distribution</h3>
                <p>Distribution of API monitoring results</p>
              </div>

              <ResponsiveContainer width="100%" height={300}>

                <PieChart>

                  <Pie
                    data={statusData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="45%"
                    outerRadius={95}
                    label
                  >

                    {statusData.map((entry) => (
                      <Cell
                        key={entry.name}
                        fill={COLORS[
                          ["UP", "DOWN", "TIMEOUT", "ERROR"].indexOf(
                            entry.name
                          )
                        ]}
                      />
                    ))}

                  </Pie>

                  <Tooltip
                    contentStyle={{
                      background: "#111827",
                      border: "1px solid #374151",
                      borderRadius: "8px",
                      color: "#fff",
                    }}
                    labelStyle={{ color: "#fff" }}
                    itemStyle={{ color: "#fff" }}
                  />

                  <Legend
                    formatter={(value) => (
                      <span style={{ color: "#e5e7eb" }}>
                        {value}
                      </span>
                    )}
                  />

                </PieChart>

              </ResponsiveContainer>

            </div>

          </section>

          <section className="analytics-chart-card status-chart-card">

            <div className="analytics-chart-heading">
              <h3>Monitoring Results Overview</h3>
              <p>Total checks by status</p>
            </div>

            <ResponsiveContainer width="100%" height={280}>

              <BarChart data={statusData}>

                <CartesianGrid
                  strokeDasharray="3 3"
                  stroke="#273449"
                />

                <XAxis
                  dataKey="name"
                  stroke="#9ca3af"
                  tick={axisTickStyle}
                  tickLine={{ stroke: "#9ca3af" }}
                />

                <YAxis
                  stroke="#9ca3af"
                  tick={axisTickStyle}
                  tickLine={{ stroke: "#9ca3af" }}
                />

                <Tooltip
                  contentStyle={{
                    background: "#111827",
                    border: "1px solid #374151",
                    borderRadius: "8px",
                    color: "#fff",
                  }}
                  labelStyle={{ color: "#fff" }}
                  itemStyle={{ color: "#fff" }}
                />

                <Bar
                  dataKey="value"
                  name="Total Checks"
                  radius={[6, 6, 0, 0]}
                >

                  {statusData.map((entry) => (
                    <Cell
                      key={entry.name}
                      fill={COLORS[
                        ["UP", "DOWN", "TIMEOUT", "ERROR"].indexOf(
                          entry.name
                        )
                      ]}
                    />
                  ))}

                </Bar>

              </BarChart>

            </ResponsiveContainer>

          </section>

        </>

      )}

      <div className="analytics-note">
        Analytics are calculated using the selected API's available
        monitoring history. Uptime represents successful UP checks
        divided by total recorded checks.
      </div>

    </div>
  );
}

export default Analytics;