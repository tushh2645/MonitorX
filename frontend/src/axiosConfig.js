import axios from "axios";

// Centralized API Base URL
export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

// Automatically attach JWT token to API requests
axios.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem("monitorx_token");

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },

  (error) => Promise.reject(error)
);

// Handle expired or invalid JWT
axios.interceptors.response.use(
  (response) => response,

  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem("monitorx_token");
      localStorage.removeItem("monitorx_user");

      window.dispatchEvent(
        new Event("monitorx:unauthorized")
      );
    }

    return Promise.reject(error);
  }
);

export default axios;