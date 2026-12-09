import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";
import {
  History,
  RefreshCw,
  Clock,
  Activity,
} from "lucide-react";

import "./MonitoringHistory.css";

const API_URL = API_BASE_URL;

function MonitoringHistory() {
  const [apis, setApis] = useState([]);
  const [selectedApi, setSelectedApi] = useState("");
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    fetchApis();
  }, []);

  useEffect(() => {
    if (selectedApi) {
      fetchHistory(selectedApi);
    }
  }, [selectedApi]);

  const fetchApis = async () => {
    try {
      setError("");

      const response = await axios.get(`${API_URL}/monitored`);

      setApis(response.data);

      if (response.data.length > 0) {
        setSelectedApi(String(response.data[0].id));
      } else {
        setHistory([]);
      }
    } catch (err) {
      console.error("Fetch APIs Error:", err);
      setError("Unable to load registered APIs.");
    }
  };

  const fetchHistory = async (apiId) => {
    try {
      setLoading(true);
      setError("");

      const response = await axios.get(
        `${API_URL}/monitoring/history/${apiId}`
      );

      setHistory(response.data);
    } catch (err) {
      console.error("Fetch History Error:", err);
      setError("Unable to load monitoring history.");
      setHistory([]);
    } finally {
      setLoading(false);
    }
  };

  const getStatusClass = (status) => {
    if (status === "UP") return "history-status-up";
    if (status === "DOWN") return "history-status-down";
    if (status === "TIMEOUT") return "history-status-timeout";
    return "history-status-error";
  };

  const selectedApiName = apis.find(
    (api) => String(api.id) === selectedApi
  )?.name;

  return (
    <div className="history-page">

      <div className="history-page-header">
        <div>
          <h2>Monitoring History</h2>
          <p>Track previous API checks and performance results.</p>
        </div>

        <button
          className="history-refresh-button"
          onClick={() => {
            if (selectedApi) {
              fetchHistory(selectedApi);
            } else {
              fetchApis();
            }
          }}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="history-error">
          {error}
        </div>
      )}

      <section className="history-filter-card">

        <div className="history-filter-icon">
          <History size={22} />
        </div>

        <div className="history-filter-content">
          <label>Select API</label>

          <select
            value={selectedApi}
            onChange={(e) => setSelectedApi(e.target.value)}
          >
            <option value="">Select an API</option>

            {apis.map((api) => (
              <option key={api.id} value={api.id}>
                {api.name} (API-{api.id})
              </option>
            ))}
          </select>
        </div>

      </section>

      <section className="history-summary">

        <div className="history-summary-card">
          <div className="history-summary-icon">
            <Activity size={21} />
          </div>

          <div>
            <p>Selected API</p>
            <h3>{selectedApiName || "None"}</h3>
          </div>
        </div>

        <div className="history-summary-card">
          <div className="history-summary-icon">
            <History size={21} />
          </div>

          <div>
            <p>Total Records</p>
            <h3>{history.length}</h3>
          </div>
        </div>

        <div className="history-summary-card">
          <div className="history-summary-icon">
            <Clock size={21} />
          </div>

          <div>
            <p>Latest Check</p>
            <h3>
              {history.length > 0
                ? new Date(
                    history[history.length - 1].checkedAt
                  ).toLocaleTimeString()
                : "N/A"}
            </h3>
          </div>
        </div>

      </section>

      <section className="history-table-card">

        <div className="history-card-heading">
          <div>
            <h3>Monitoring Records</h3>
            <p>
              Historical monitoring results for the selected API.
            </p>
          </div>

          <span className="history-record-count">
            {history.length} Records
          </span>
        </div>

        <div className="history-table-wrapper">

          <table className="history-table">

            <thead>
              <tr>
                <th>CHECK ID</th>
                <th>STATUS</th>
                <th>RESPONSE CODE</th>
                <th>RESPONSE TIME</th>
                <th>CHECKED AT</th>
              </tr>
            </thead>

            <tbody>

              {loading ? (
                <tr>
                  <td colSpan="5" className="history-empty">
                    Loading monitoring history...
                  </td>
                </tr>
              ) : !selectedApi ? (
                <tr>
                  <td colSpan="5" className="history-empty">
                    No registered APIs found.
                  </td>
                </tr>
              ) : history.length === 0 ? (
                <tr>
                  <td colSpan="5" className="history-empty">
                    No monitoring records found.
                  </td>
                </tr>
              ) : (
                [...history].reverse().map((record) => (
                  <tr key={record.id}>

                    <td>#{record.id}</td>

                    <td>
                      <span
                        className={`history-status-badge ${getStatusClass(record.status)}`}
                      >
                        {record.status}
                      </span>
                    </td>

                    <td>
                      {record.responseCode ?? "N/A"}
                    </td>

                    <td>
                      {record.responseTime} ms
                    </td>

                    <td>
                      {new Date(record.checkedAt).toLocaleString()}
                    </td>

                  </tr>
                ))
              )}

            </tbody>

          </table>

        </div>

      </section>

    </div>
  );
}

export default MonitoringHistory;