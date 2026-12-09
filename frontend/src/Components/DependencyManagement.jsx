import "./DependencyManagement.css";
import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  Network,
  Plus,
  RefreshCw,
  Trash2,
  AlertTriangle,
  CheckCircle,
  Link2,
} from "lucide-react";

const API_BASE = API_BASE_URL;

function DependencyManagement() {
  const [applications, setApplications] = useState([]);
  const [apis, setApis] = useState([]);
  const [dependencies, setDependencies] = useState([]);

  const [formData, setFormData] = useState({
    consumerApplicationId: "",
    monitoredApiId: "",
    criticality: "MEDIUM",
    consumedFields: "",
  });

  const [loading, setLoading] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // Automatically remove notifications after 2 seconds
  useEffect(() => {
    if (!success && !error) return;

    const timer = setTimeout(() => {
      setSuccess("");
      setError("");
    }, 2000);

    return () => clearTimeout(timer);
  }, [success, error]);

  useEffect(() => {
    fetchAllData();
  }, []);

  const fetchAllData = async (showLoader = true) => {
    try {
      if (showLoader) {
        setLoading(true);
      }

      setError("");

      const [appResponse, apiResponse, dependencyResponse] =
        await Promise.all([
          axios.get(`${API_BASE}/consumers`),
          axios.get(`${API_BASE}/monitored`),
          axios.get(`${API_BASE}/dependencies`),
        ]);

      setApplications(appResponse.data);
      setApis(apiResponse.data);
      setDependencies(dependencyResponse.data);

      return true;
    } catch (err) {
      console.error("Dependency Data Error:", err);

      setError(
        err.response?.data?.message ||
          "Unable to load dependency mapping data."
      );

      return false;
    } finally {
      if (showLoader) {
        setLoading(false);
      }
    }
  };

  // Refresh handler
  const handleRefresh = async () => {
    if (refreshing || loading) return;

    try {
      setRefreshing(true);
      setSuccess("");
      setError("");

      const result = await fetchAllData(false);

      if (result) {
        setSuccess("Dependencies refreshed successfully.");
      }
    } finally {
      setRefreshing(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    try {
      setSaving(true);
      setError("");
      setSuccess("");

      const fields = formData.consumedFields
        .split(",")
        .map((field) => field.trim())
        .filter(Boolean);

      if (fields.length === 0) {
        setError("Please enter at least one consumed API field.");
        return;
      }

      const payload = {
        consumerApplicationId: Number(formData.consumerApplicationId),
        monitoredApiId: Number(formData.monitoredApiId),
        criticality: formData.criticality,
        consumedFields: JSON.stringify(fields),
      };

      await axios.post(`${API_BASE}/dependencies`, payload);

      setFormData({
        consumerApplicationId: "",
        monitoredApiId: "",
        criticality: "MEDIUM",
        consumedFields: "",
      });

      setSuccess("API dependency registered successfully.");

      await fetchAllData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to register API dependency."
      );
    } finally {
      setSaving(false);
    }
  };

  const deleteDependency = async (id) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this API dependency?"
    );

    if (!confirmed) return;

    try {
      setDeletingId(id);
      setError("");
      setSuccess("");

      await axios.delete(`${API_BASE}/dependencies/${id}`);

      setSuccess("API dependency deleted successfully.");

      await fetchAllData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to delete API dependency."
      );
    } finally {
      setDeletingId(null);
    }
  };

  const getApplicationName = (id) => {
    const app = applications.find(
      (item) => item.id === id
    );

    return app?.applicationName || `APP-${id}`;
  };

  const getApiName = (id) => {
    const api = apis.find(
      (item) => item.id === id
    );

    return api?.name || `API-${id}`;
  };

  return (
    <div className="dependency-management-page">

      {/* Header */}
      <div className="dependency-page-header">
        <div>
          <h1>API Dependency Mapping</h1>
          <p>
            Track which consumer applications depend on monitored APIs.
          </p>
        </div>

        <button
          type="button"
          className="dependency-refresh-btn"
          onClick={handleRefresh}
          disabled={loading || refreshing}
        >
          <RefreshCw
            size={16}
            className={refreshing ? "schema-spin" : ""}
          />
          {refreshing ? "Refreshing..." : "Refresh"}
        </button>
      </div>

      {/* Notifications */}
      {error && (
        <div className="dependency-alert error">
          <AlertTriangle size={18} />
          {error}
        </div>
      )}

      {success && (
        <div className="dependency-alert success">
          <CheckCircle size={18} />
          {success}
        </div>
      )}

      {/* Statistics */}
      <div className="dependency-stats-grid">

        <div className="dependency-stat-card">
          <div className="dependency-stat-icon">
            <Network size={23} />
          </div>

          <div>
            <p>Total Dependencies</p>
            <h2>{dependencies.length}</h2>
          </div>
        </div>

        <div className="dependency-stat-card">
          <div className="dependency-stat-icon registered">
            <Link2 size={23} />
          </div>

          <div>
            <p>Connected Applications</p>
            <h2>
              {new Set(
                dependencies.map((item) => item.consumerApplicationId)
              ).size}
            </h2>
          </div>
        </div>

      </div>

      {/* Registration Form */}
      <div className="dependency-section">

        <div className="dependency-section-heading">
          <div className="dependency-heading-icon">
            <Plus size={21} />
          </div>

          <div>
            <h2>Register API Dependency</h2>
            <p>
              Connect a consumer application with a monitored API.
            </p>
          </div>
        </div>

        <form
          className="dependency-form"
          onSubmit={handleSubmit}
        >

          <div className="dependency-form-grid">

            <div className="dependency-form-group">
              <label>Consumer Application</label>

              <select
                name="consumerApplicationId"
                value={formData.consumerApplicationId}
                onChange={handleChange}
                required
              >
                <option value="">Select Application</option>

                {applications.map((app) => (
                  <option key={app.id} value={app.id}>
                    {app.applicationName}
                  </option>
                ))}
              </select>
            </div>

            <div className="dependency-form-group">
              <label>Monitored API</label>

              <select
                name="monitoredApiId"
                value={formData.monitoredApiId}
                onChange={handleChange}
                required
              >
                <option value="">Select API</option>

                {apis.map((api) => (
                  <option key={api.id} value={api.id}>
                    {api.name} (API-{api.id})
                  </option>
                ))}
              </select>
            </div>

            <div className="dependency-form-group">
              <label>Dependency Criticality</label>

              <select
                name="criticality"
                value={formData.criticality}
                onChange={handleChange}
                required
              >
                <option value="HIGH">HIGH</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="LOW">LOW</option>
              </select>
            </div>

            <div className="dependency-form-group full-width">
              <label>Consumed API Fields</label>

              <textarea
                name="consumedFields"
                placeholder="Example: $.id, $.body"
                value={formData.consumedFields}
                onChange={handleChange}
                rows="3"
                required
              />

              <small>
                Enter exact JSON field paths separated by commas.
                Example: $.id, $.body
              </small>
            </div>

          </div>

          <button
            type="submit"
            className="dependency-submit-btn"
            disabled={
              saving ||
              applications.length === 0 ||
              apis.length === 0
            }
          >
            {saving ? (
              <>
                <RefreshCw size={17} className="schema-spin" />
                Registering...
              </>
            ) : (
              <>
                <Plus size={18} />
                Register Dependency
              </>
            )}
          </button>

        </form>

      </div>

      {/* Dependency List */}
      <div className="dependency-section">

        <div className="dependency-section-heading">

          <div className="dependency-heading-icon">
            <Network size={21} />
          </div>

          <div>
            <h2>Registered Dependencies</h2>
            <p>
              Applications and their monitored API dependencies.
            </p>
          </div>

          <span className="dependency-count">
            {dependencies.length} Dependencies
          </span>

        </div>

        {loading ? (

          <div className="dependency-empty">
            <RefreshCw size={22} className="schema-spin" />
            <p>Loading dependencies...</p>
          </div>

        ) : dependencies.length > 0 ? (

          <div className="dependency-table-container">

            <table className="dependency-table">

              <thead>
                <tr>
                  <th>DEPENDENCY ID</th>
                  <th>CONSUMER APPLICATION</th>
                  <th>MONITORED API</th>
                  <th>CRITICALITY</th>
                  <th>CONSUMED FIELDS</th>
                  <th>ACTION</th>
                </tr>
              </thead>

              <tbody>

                {dependencies.map((dependency) => {

                  let fields = [];

                  try {
                    fields = JSON.parse(dependency.consumedFields);
                  } catch {
                    fields = [];
                  }

                  return (
                    <tr key={dependency.id}>

                      <td>
                        #DEP-{dependency.id}
                      </td>

                      <td>
                        <strong>
                          {getApplicationName(
                            dependency.consumerApplicationId
                          )}
                        </strong>
                      </td>

                      <td>
                        {getApiName(dependency.monitoredApiId)}
                      </td>

                      <td>
                        <span
                          className={`dependency-criticality ${dependency.criticality?.toLowerCase()}`}
                        >
                          {dependency.criticality}
                        </span>
                      </td>

                      <td>
                        <div className="dependency-fields">
                          {fields.map((field, index) => (
                            <span key={index}>{field}</span>
                          ))}
                        </div>
                      </td>

                      <td>
                        <button
                          className="dependency-delete-btn"
                          onClick={() =>
                            deleteDependency(dependency.id)
                          }
                          disabled={deletingId === dependency.id}
                          title="Delete dependency"
                        >
                          {deletingId === dependency.id ? (
                            <RefreshCw
                              size={17}
                              className="schema-spin"
                            />
                          ) : (
                            <Trash2 size={17} />
                          )}
                        </button>
                      </td>

                    </tr>
                  );
                })}

              </tbody>

            </table>

          </div>

        ) : (

          <div className="dependency-empty">
            <Network size={30} />
            <h3>No Dependencies Registered</h3>
            <p>Register your first API dependency above.</p>
          </div>

        )}

      </div>

    </div>
  );
}

export default DependencyManagement;