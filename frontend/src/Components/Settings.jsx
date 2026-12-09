import { Settings, RefreshCw, Server, RotateCcw } from "lucide-react";
import "./Settings.css";
import { API_BASE_URL } from "../axiosConfig";

function SettingsPage({
  autoRefresh,
  setAutoRefresh,
  refreshInterval,
  setRefreshInterval,
  onRefresh,
}) {
  const resetSettings = () => {
    setAutoRefresh(true);
    setRefreshInterval(30);
  };

  return (
    <div className="settings-page">
      <div className="settings-intro">
        <Settings size={25} />
        <div>
          <h2>Application Settings</h2>
          <p>Manage your MonitorX preferences.</p>
        </div>
      </div>

      <section className="settings-card">
        <h3>Monitoring Preferences</h3>

        <div className="settings-option">
          <div>
            <strong>Automatic Refresh</strong>
            <p>Automatically update dashboard data.</p>
          </div>

          <input
            type="checkbox"
            checked={autoRefresh}
            onChange={(e) => setAutoRefresh(e.target.checked)}
          />
        </div>

        <div className="settings-option">
          <div>
            <strong>Refresh Interval</strong>
            <p>Select dashboard refresh frequency.</p>
          </div>

          <select
            value={refreshInterval}
            onChange={(e) => setRefreshInterval(Number(e.target.value))}
            disabled={!autoRefresh}
          >
            <option value={15}>15 Seconds</option>
            <option value={30}>30 Seconds</option>
            <option value={60}>60 Seconds</option>
          </select>
        </div>
      </section>

      <section className="settings-card">
        <Server size={20} />
        <h3>System Configuration</h3>

        <div className="settings-option">
          <span>Application</span>
          <strong>MonitorX v1.0.0</strong>
        </div>

        <div className="settings-option">
  <span>Backend</span>
  <strong>{new URL(API_BASE_URL).host}</strong>
</div>
      </section>

      <section className="settings-card">
        <h3>Reset Preferences</h3>
        <button onClick={resetSettings}>
          <RotateCcw size={16} /> Reset Settings
        </button>
      </section>

      <button onClick={onRefresh}>
        <RefreshCw size={17} /> Refresh Dashboard Now
      </button>
    </div>
  );
}

export default SettingsPage;