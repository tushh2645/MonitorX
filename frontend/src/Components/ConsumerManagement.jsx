import "./ConsumerManagement.css";
import { useEffect, useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

import {
  Users,
  Plus,
  RefreshCw,
  Trash2,
  Mail,
  Building2,
  FileText,
  CheckCircle,
  AlertTriangle,
} from "lucide-react";

const API_BASE = API_BASE_URL;

function ConsumerManagement() {
  const [applications, setApplications] = useState([]);

  const [formData, setFormData] = useState({
    applicationName: "",
    ownerTeam: "",
    contactEmail: "",
    description: "",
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
    fetchApplications();
  }, []);

  const fetchApplications = async (showLoader = true) => {
    try {
      if (showLoader) {
        setLoading(true);
      }

      setError("");

      const response = await axios.get(`${API_BASE}/consumers`);

      setApplications(response.data);

      return true;
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to load consumer applications."
      );

      return false;
    } finally {
      if (showLoader) {
        setLoading(false);
      }
    }
  };

  const handleRefresh = async () => {
    try {
      setRefreshing(true);
      setSuccess("");
      setError("");

      const result = await fetchApplications(false);

      if (result) {
        setSuccess("Consumer applications refreshed successfully.");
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

      await axios.post(`${API_BASE}/consumers`, formData);

      setFormData({
        applicationName: "",
        ownerTeam: "",
        contactEmail: "",
        description: "",
      });

      setSuccess("Consumer application registered successfully.");

      await fetchApplications();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to register consumer application."
      );
    } finally {
      setSaving(false);
    }
  };

  const deleteApplication = async (id) => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this consumer application?"
    );

    if (!confirmed) return;

    try {
      setDeletingId(id);
      setError("");
      setSuccess("");

      await axios.delete(`${API_BASE}/consumers/${id}`);

      setSuccess("Consumer application deleted successfully.");

      await fetchApplications();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to delete consumer application."
      );
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="consumer-management-page">

      {/* Header */}
      <div className="consumer-page-header">
        <div>
          <h1>Consumer Applications</h1>

          <p>
            Register and manage applications that depend on monitored APIs.
          </p>
        </div>

        <button
          type="button"
          className="consumer-refresh-btn"
          onClick={handleRefresh}
          disabled={refreshing}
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
        <div className="consumer-alert error">
          <AlertTriangle size={18} />
          {error}
        </div>
      )}

      {success && (
        <div className="consumer-alert success">
          <CheckCircle size={18} />
          {success}
        </div>
      )}

      {/* Statistics */}
      <div className="consumer-stats-grid">

        <div className="consumer-stat-card">
          <div className="consumer-stat-icon">
            <Users size={23} />
          </div>

          <div>
            <p>Total Applications</p>
            <h2>{applications.length}</h2>
          </div>
        </div>

        <div className="consumer-stat-card">
          <div className="consumer-stat-icon registered">
            <CheckCircle size={23} />
          </div>

          <div>
            <p>Registered Applications</p>
            <h2>{applications.length}</h2>
          </div>
        </div>

      </div>

      {/* Registration Form */}
      <div className="consumer-section">

        <div className="consumer-section-heading">
          <div className="consumer-heading-icon">
            <Plus size={21} />
          </div>

          <div>
            <h2>Register New Application</h2>
            <p>Add an application that consumes monitored APIs.</p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="consumer-form">

          <div className="consumer-form-grid">

            <div className="consumer-form-group">
              <label>Application Name</label>

              <input
                type="text"
                name="applicationName"
                placeholder="e.g. E-Commerce Application"
                value={formData.applicationName}
                onChange={handleChange}
                required
              />
            </div>

            <div className="consumer-form-group">
              <label>Owner Team</label>

              <input
                type="text"
                name="ownerTeam"
                placeholder="e.g. Backend Development Team"
                value={formData.ownerTeam}
                onChange={handleChange}
                required
              />
            </div>

            <div className="consumer-form-group">
              <label>Contact Email</label>

              <input
                type="email"
                name="contactEmail"
                placeholder="team@example.com"
                value={formData.contactEmail}
                onChange={handleChange}
                required
              />
            </div>

            <div className="consumer-form-group full-width">
              <label>Description</label>

              <textarea
                name="description"
                placeholder="Describe how this application uses monitored APIs..."
                value={formData.description}
                onChange={handleChange}
                rows="4"
                required
              />
            </div>

          </div>

          <button
            type="submit"
            className="consumer-submit-btn"
            disabled={saving}
          >
            {saving ? (
              <>
                <RefreshCw size={17} className="schema-spin" />
                Registering...
              </>
            ) : (
              <>
                <Plus size={18} />
                Register Application
              </>
            )}
          </button>

        </form>

      </div>

      {/* Applications List */}
      <div className="consumer-section">

        <div className="consumer-section-heading">
          <div className="consumer-heading-icon">
            <Building2 size={21} />
          </div>

          <div>
            <h2>Registered Applications</h2>
            <p>Manage applications registered in MonitorX.</p>
          </div>

          <span className="consumer-count">
            {applications.length} Applications
          </span>
        </div>

        {loading ? (

          <div className="consumer-empty">
            <RefreshCw size={22} className="schema-spin" />
            <p>Loading applications...</p>
          </div>

        ) : applications.length > 0 ? (

          <div className="consumer-table-container">

            <table className="consumer-table">

              <thead>
                <tr>
                  <th>Application</th>
                  <th>Owner Team</th>
                  <th>Contact Email</th>
                  <th>Description</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>

                {applications.map((app) => (

                  <tr key={app.id}>

                    <td>
                      <div className="consumer-app-name">
                        <div className="consumer-app-icon">
                          <Building2 size={18} />
                        </div>

                        <div>
                          <strong>{app.applicationName}</strong>
                          <span>APP-{app.id}</span>
                        </div>
                      </div>
                    </td>

                    <td>
                      <span className="consumer-team">
                        {app.ownerTeam}
                      </span>
                    </td>

                    <td>
                      <div className="consumer-email">
                        <Mail size={15} />
                        {app.contactEmail}
                      </div>
                    </td>

                    <td>
                      <div className="consumer-description">
                        <FileText size={15} />
                        {app.description || "No description"}
                      </div>
                    </td>

                    <td>
                      <button
                        className="consumer-delete-btn"
                        onClick={() => deleteApplication(app.id)}
                        disabled={deletingId === app.id}
                        title="Delete application"
                      >
                        {deletingId === app.id ? (
                          <RefreshCw size={17} className="schema-spin" />
                        ) : (
                          <Trash2 size={17} />
                        )}
                      </button>
                    </td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        ) : (

          <div className="consumer-empty">
            <Users size={30} />
            <h3>No Applications Registered</h3>
            <p>Register your first consumer application above.</p>
          </div>

        )}

      </div>

    </div>
  );
}

export default ConsumerManagement;