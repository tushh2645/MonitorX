import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";
import {
  Plus,
  Trash2,
  RefreshCw,
  Globe,
  Play,
  Loader2,
  Edit2,
  Save,
  X,
} from "lucide-react";

import "./ApiManagement.css";

const API_URL = API_BASE_URL;

function ApiManagement() {
  const [apis, setApis] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [checkingId, setCheckingId] = useState(null);
  const [deletingId, setDeletingId] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [updatingId, setUpdatingId] = useState(null);

  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const [formData, setFormData] = useState({
    name: "",
    url: "",
    method: "GET",
  });

  const [editData, setEditData] = useState({
    name: "",
    url: "",
    method: "GET",
  });

  // Fetch APIs from backend
  const fetchApis = async (isRefresh = false) => {
    try {
      setError("");

      if (isRefresh) {
        setRefreshing(true);
      }

      const response = await axios.get(`${API_URL}/monitored`);

      setApis(response.data);

      if (isRefresh) {
        setMessage("API list refreshed successfully!");
      }

    } catch (err) {
      console.error("Fetch APIs Error:", err);

      if (err.response) {
        console.error("Backend Response:", err.response.data);
        console.error("Status Code:", err.response.status);
      }

      setError(
        "Unable to load APIs. Please check backend connection."
      );

    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  // Initial loading
  useEffect(() => {
    fetchApis();
  }, []);

  // Auto-dismiss messages
  useEffect(() => {
    if (!message && !error) return;

    const timer = setTimeout(() => {
      setMessage("");
      setError("");
    }, 2000);

    return () => clearTimeout(timer);
  }, [message, error]);

  // Refresh button
  const handleRefresh = async () => {
    if (refreshing) return;

    setMessage("");
    setError("");

    await fetchApis(true);
  };

  // Handle Add API form input
  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  // Add API
  const handleAddApi = async (e) => {
    e.preventDefault();

    try {
      setSaving(true);
      setError("");
      setMessage("");

      await axios.post(`${API_URL}/monitored`, formData);

      setFormData({
        name: "",
        url: "",
        method: "GET",
      });

      setMessage("API added successfully!");

      await fetchApis();

    } catch (err) {
      console.error("Add API Error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to add API. Please check the entered details."
      );

    } finally {
      setSaving(false);
    }
  };

  // Start editing API
  const handleEditApi = (api) => {
    setEditingId(api.id);

    setEditData({
      name: api.name || "",
      url: api.url || "",
      method: api.method || "GET",
    });

    setMessage("");
    setError("");
  };

  // Handle Edit form input
  const handleEditChange = (e) => {
    setEditData({
      ...editData,
      [e.target.name]: e.target.value,
    });
  };

  // Cancel editing
  const handleCancelEdit = () => {
    setEditingId(null);

    setEditData({
      name: "",
      url: "",
      method: "GET",
    });
  };

  // Update API
  const handleUpdateApi = async (id) => {
    try {
      setUpdatingId(id);
      setError("");
      setMessage("");

      await axios.put(
        `${API_URL}/monitored/${id}`,
        editData
      );

      setEditingId(null);

      setEditData({
        name: "",
        url: "",
        method: "GET",
      });

      setMessage("API updated successfully!");

      await fetchApis();

    } catch (err) {
      console.error("Update API Error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to update API. Please check the entered details."
      );

    } finally {
      setUpdatingId(null);
    }
  };

  // Delete API
  const handleDeleteApi = async (id) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this API?"
    );

    if (!confirmed) return;

    try {
      setDeletingId(id);
      setError("");
      setMessage("");

      await axios.delete(`${API_URL}/monitored/${id}`);

      setMessage("API deleted successfully!");

      await fetchApis();

    } catch (err) {
      console.error("Delete API Error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to delete API."
      );

    } finally {
      setDeletingId(null);
    }
  };

  // Manual API Check
  const handleCheckApi = async (id) => {
    try {
      setCheckingId(id);
      setError("");
      setMessage("");

      const response = await axios.post(
        `${API_URL}/monitoring/check/${id}`
      );

      setMessage(
        `API check completed. Status: ${response.data.status}`
      );

      await fetchApis();

    } catch (err) {
      console.error("Manual Check Error:", err);

      setError(
        err.response?.data?.message ||
        "Unable to check API."
      );

    } finally {
      setCheckingId(null);
    }
  };

  // Status CSS
  const getStatusClass = (status) => {
    if (status === "UP") return "api-status-up";
    if (status === "DOWN") return "api-status-down";
    if (status === "TIMEOUT") return "api-status-timeout";
    if (status === "ERROR") return "api-status-error";

    return "api-status-pending";
  };

  return (
    <div className="api-management">

      {/* Page Header */}
      <div className="api-page-header">

        <div>
          <h2>Monitored APIs</h2>
          <p>
            Register and manage APIs for continuous monitoring.
          </p>
        </div>

        <button
          type="button"
          className="api-refresh-button"
          onClick={handleRefresh}
          disabled={refreshing}
        >
          <RefreshCw
            size={17}
            className={refreshing ? "api-spinner" : ""}
          />

          {refreshing ? "Refreshing..." : "Refresh"}
        </button>

      </div>

      {/* Success Message */}
      {message && (
        <div className="api-message success-message">
          {message}
        </div>
      )}

      {/* Error Message */}
      {error && (
        <div className="api-message error-message">
          {error}
        </div>
      )}

      {/* Add API */}
      <section className="api-form-card">

        <div className="api-card-heading">

          <div className="api-heading-icon">
            <Plus size={21} />
          </div>

          <div>
            <h3>Add New API</h3>
            <p>
              Register an API endpoint to start monitoring.
            </p>
          </div>

        </div>

        <form onSubmit={handleAddApi} className="api-form">

          <div className="api-form-group">
            <label>API Name</label>

            <input
              type="text"
              name="name"
              placeholder="Example: JSONPlaceholder API"
              value={formData.name}
              onChange={handleChange}
              required
            />
          </div>

          <div className="api-form-group">
            <label>API Endpoint URL</label>

            <input
              type="url"
              name="url"
              placeholder="https://example.com/api"
              value={formData.url}
              onChange={handleChange}
              required
            />
          </div>

          <div className="api-form-group">
            <label>HTTP Method</label>

            <select
              name="method"
              value={formData.method}
              onChange={handleChange}
            >
              <option value="GET">GET</option>
              <option value="POST">POST</option>
              <option value="PUT">PUT</option>
              <option value="DELETE">DELETE</option>
              <option value="PATCH">PATCH</option>
            </select>
          </div>

          <button
            type="submit"
            className="api-add-button"
            disabled={saving}
          >
            {saving ? (
              <Loader2 size={18} className="api-spinner" />
            ) : (
              <Plus size={18} />
            )}

            {saving ? "Adding..." : "Add API"}
          </button>

        </form>

      </section>

      {/* Registered APIs */}
      <section className="api-list-card">

        <div className="api-card-heading">

          <div className="api-heading-icon">
            <Globe size={21} />
          </div>

          <div>
            <h3>Registered APIs</h3>
            <p>
              {apis.length} APIs registered in MonitorX
            </p>
          </div>

        </div>

        <div className="api-table-wrapper">

          <table className="api-table">

            <thead>
              <tr>
                <th>API NAME</th>
                <th>ENDPOINT</th>
                <th>METHOD</th>
                <th>STATUS</th>
                <th>ACTIONS</th>
              </tr>
            </thead>

            <tbody>

              {loading ? (
                <tr>
                  <td colSpan="5" className="api-empty-state">
                    Loading APIs...
                  </td>
                </tr>
              ) : apis.length === 0 ? (
                <tr>
                  <td colSpan="5" className="api-empty-state">
                    No APIs registered yet.
                  </td>
                </tr>
              ) : (
                apis.map((api) => (

                  <tr key={api.id}>

                    <td className="api-name-cell">
                      {editingId === api.id ? (
                        <input
                          type="text"
                          name="name"
                          value={editData.name}
                          onChange={handleEditChange}
                          required
                        />
                      ) : (
                        api.name
                      )}
                    </td>

                    <td
                      className="api-url-cell"
                      title={api.url}
                    >
                      {editingId === api.id ? (
                        <input
                          type="url"
                          name="url"
                          value={editData.url}
                          onChange={handleEditChange}
                          required
                        />
                      ) : (
                        api.url
                      )}
                    </td>

                    <td>
                      {editingId === api.id ? (
                        <select
                          name="method"
                          value={editData.method}
                          onChange={handleEditChange}
                        >
                          <option value="GET">GET</option>
                          <option value="POST">POST</option>
                          <option value="PUT">PUT</option>
                          <option value="DELETE">DELETE</option>
                          <option value="PATCH">PATCH</option>
                        </select>
                      ) : (
                        <span className="api-method-badge">
                          {api.method}
                        </span>
                      )}
                    </td>

                    <td>
                      <span
                        className={`api-status-badge ${getStatusClass(
                          api.status
                        )}`}
                      >
                        {api.status}
                      </span>
                    </td>

                    <td>
                      <div className="api-action-buttons">

                        {editingId === api.id ? (

                          <>
                            <button
                              type="button"
                              className="api-check-button"
                              onClick={() => handleUpdateApi(api.id)}
                              disabled={updatingId === api.id}
                              title="Save Changes"
                            >
                              {updatingId === api.id ? (
                                <Loader2
                                  size={16}
                                  className="api-spinner"
                                />
                              ) : (
                                <Save size={16} />
                              )}
                            </button>

                            <button
                              type="button"
                              className="api-delete-button"
                              onClick={handleCancelEdit}
                              disabled={updatingId === api.id}
                              title="Cancel Editing"
                            >
                              <X size={16} />
                            </button>
                          </>

                        ) : (

                          <>
                            <button
                              type="button"
                              className="api-check-button"
                              onClick={() => handleEditApi(api)}
                              disabled={
                                checkingId === api.id ||
                                deletingId === api.id ||
                                updatingId === api.id
                              }
                              title="Edit API"
                            >
                              <Edit2 size={16} />
                            </button>

                            <button
                              type="button"
                              className="api-check-button"
                              onClick={() => handleCheckApi(api.id)}
                              disabled={
                                checkingId === api.id ||
                                deletingId === api.id ||
                                updatingId === api.id
                              }
                              title="Check API"
                            >
                              {checkingId === api.id ? (
                                <Loader2
                                  size={16}
                                  className="api-spinner"
                                />
                              ) : (
                                <Play size={16} />
                              )}
                            </button>

                            <button
                              type="button"
                              className="api-delete-button"
                              onClick={() => handleDeleteApi(api.id)}
                              disabled={
                                deletingId === api.id ||
                                checkingId === api.id ||
                                updatingId === api.id
                              }
                              title="Delete API"
                            >
                              {deletingId === api.id ? (
                                <Loader2
                                  size={16}
                                  className="api-spinner"
                                />
                              ) : (
                                <Trash2 size={16} />
                              )}
                            </button>
                          </>

                        )}

                      </div>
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

export default ApiManagement;